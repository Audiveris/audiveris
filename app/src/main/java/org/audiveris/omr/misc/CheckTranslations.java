//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                C h e c k T r a n s l a t i o n s                               //
//                                                                                                //
//------------------------------------------------------------------------------------------------//
// <editor-fold defaultstate="collapsed" desc="hdr">
//
//  Copyright © Audiveris 2026. All rights reserved.
//
//  This program is free software: you can redistribute it and/or modify it under the terms of the
//  GNU Affero General Public License as published by the Free Software Foundation, either version
//  3 of the License, or (at your option) any later version.
//
//  This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
//  without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
//  See the GNU Affero General Public License for more details.
//
//  You should have received a copy of the GNU Affero General Public License along with this
//  program.  If not, see <http://www.gnu.org/licenses/>.
//------------------------------------------------------------------------------------------------//
// </editor-fold>
package org.audiveris.omr.misc;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Class <code>CheckTranslations</code> is a developer utility that reports on the translations
 * of the ".properties" resource files.
 * <p>
 * For each base (English) file and each locale found next to it, the report gives:
 * <ul>
 * <li>the translation coverage, counting only the keys that need a translation
 * (icons, shortcuts, URLs and pure <code>${...}</code> references are left aside),
 * <li>the missing keys, and the keys that no longer exist in the base file,
 * <li>the <b>errors</b>, which break or lose information at runtime:
 * invalid MessageFormat patterns, MessageFormat arguments (<code>{0}</code>...) or String.format
 * specifiers (<code>%s</code>...) that differ from the English value, a byte order mark,
 * invalid UTF-8, a translated file without base file,
 * <li>the <b>warnings</b>, which are suspicious but may be legitimate:
 * different <code>${...}</code> references or HTML tags, several mnemonic markers,
 * duplicated keys, obsolete keys, mistyped arguments such as <code>{0]</code>.
 * Swing dialog texts (keys starting with "OptionPane." or "FileChooser.") exist only in
 * translated files, so they are not reported as obsolete.
 * </ul>
 * It only reads files, it never modifies them.
 * By default it always exits with status 0, so that it can never break a build.
 * <p>
 * It depends only on the JDK, so it can also be run directly from its source file:
 * <pre>
 * java app/src/main/java/org/audiveris/omr/misc/CheckTranslations.java [options] [folder]
 * </pre>
 * Options:
 * <dl>
 * <dt>--locales=zh,zh_TW</dt>
 * <dd>Check only these locales (default: all locales found)</dd>
 * <dt>--details</dt>
 * <dd>List each missing key, and each value identical to English</dd>
 * <dt>--markdown=report.md</dt>
 * <dd>Also write the report as a Markdown file, for example to paste it into an issue</dd>
 * <dt>--strict</dt>
 * <dd>Exit with status 1 if any error is found</dd>
 * </dl>
 * The default folder is <code>src/main/java/org/audiveris/omr</code>,
 * looked for in the current directory and in its <code>app</code> sub-directory.
 *
 * @author Lucas0623z
 */
public class CheckTranslations
{
    //~ Static fields/initializers -----------------------------------------------------------------

    private static final String DEFAULT_FOLDER = "src/main/java/org/audiveris/omr";

    /** Keys whose value is not meant to be translated: icons, shortcuts, application ids. */
    private static final Pattern NON_TRANSLATABLE_KEY = Pattern.compile(
            "(^|\\.)\\w*[Ii]cons?(\\.|$)" //
                    + "|(^|\\.)accelerator$" //
                    + "|^Application\\.(id|name|version|vendorId|homepage|projectpage"
                    + "|lookAndFeel)$");

    /**
     * Keys of Swing dialog texts (OptionPane, FileChooser), found only in translated files:
     * UIUtil.adjustDefaultTexts() pushes them into the UIManager, English uses the JDK texts.
     */
    private static final Pattern SWING_KEY = Pattern.compile("^(OptionPane|FileChooser)\\.");

    /** A value made only of a ${...} reference. */
    private static final Pattern REFERENCE_ONLY = Pattern.compile("\\$\\{[^}]+\\}");

    /** A value made only of a URL or an absolute path. */
    private static final Pattern URL_OR_PATH = Pattern.compile("(\\w+://|/)\\S*");

    /** Any letter, in any script. */
    private static final Pattern LETTER = Pattern.compile("\\p{L}");

    /** A MessageFormat argument, such as {0} or {1,number,integer}. */
    private static final Pattern ARGUMENT = Pattern.compile("\\{(\\d+)(,[^{}]*)?\\}");

    /** The start of something that MessageFormat will parse as an argument. */
    private static final Pattern ARGUMENT_START = Pattern.compile("\\{\\s*\\d");

    /** A mistyped argument, such as {0] or [0}. */
    private static final Pattern MISTYPED_ARGUMENT = Pattern.compile("\\{\\d+\\]|\\[\\d+\\}");

    /** A String.format specifier, such as %s, %d or %1$s. */
    private static final Pattern SPECIFIER = Pattern.compile(
            "%(\\d+\\$)?[-#+0,(]*\\d*(\\.\\d+)?[a-zA-Z%]");

    /** A ${...} reference to another resource. */
    private static final Pattern REFERENCE = Pattern.compile("\\$\\{[^}]+\\}");

    /** An HTML tag, opening or closing. Group 1 is the tag name, with its leading '/' if any. */
    private static final Pattern TAG = Pattern.compile("<(/?[a-zA-Z][a-zA-Z0-9]*)[^<>]*>");

    /** An HTML entity, such as &amp;amp; or &amp;#x266F;. */
    private static final Pattern ENTITY = Pattern.compile("&(#x?[0-9A-Fa-f]+|[a-zA-Z]+);");

    /** A mnemonic marker, once entities and the quoted '&amp;' have been removed. */
    private static final Pattern MNEMONIC = Pattern.compile("&(?=\\S)");

    /** File name of a translated file: radix, language, optional country or script. */
    private static final Pattern LOCALE_SUFFIX = Pattern.compile(
            "^(.+?)_([a-z]{2,3})(_([A-Z]{2}|[A-Z][a-z]{3}))?$");

    private static final Set<String> LANGUAGES = Set.of(Locale.getISOLanguages());

    //~ Enumerations -------------------------------------------------------------------------------

    private enum Severity
    {
        ERROR,
        WARNING;
    }

    //~ Instance fields ----------------------------------------------------------------------------

    /** Root folder of the scan. */
    private final Path root;

    /** Locales to check, empty for all. */
    private final Set<String> wantedLocales;

    /** Base files, by radix (path relative to root, without ".properties"). */
    private final Map<String, PropertiesFile> bases = new TreeMap<>();

    /** Translated files, by locale then by radix. */
    private final Map<String, Map<String, PropertiesFile>> translations = new TreeMap<>();

    /** Errors and warnings found. */
    private final List<Finding> findings = new ArrayList<>();

    /** Statistics, by locale. */
    private final Map<String, Stats> stats = new TreeMap<>();

    /** Missing keys, by locale then by radix. */
    private final Map<String, Map<String, List<String>>> missing = new TreeMap<>();

    /** Values identical to the English value, by locale then by radix. */
    private final Map<String, Map<String, List<String>>> identical = new TreeMap<>();

    /** Number of base keys that need a translation. */
    private int translatableCount;

    /** Number of base keys that do not need a translation. */
    private int otherCount;

    //~ Constructors -------------------------------------------------------------------------------

    private CheckTranslations (Path root,
                               Set<String> wantedLocales)
    {
        this.root = root;
        this.wantedLocales = wantedLocales;
    }

    //~ Methods ------------------------------------------------------------------------------------

    //-------//
    // check //
    //-------//
    private void check ()
    {
        // Base files
        for (PropertiesFile base : bases.values()) {
            checkFile(base, "en");

            for (Map.Entry<String, String> entry : base.values.entrySet()) {
                final String key = entry.getKey();
                final String value = entry.getValue();

                if (isTranslatable(key, value)) {
                    translatableCount++;
                } else {
                    otherCount++;
                }

                checkMessageFormat(base, "en", key, value);

                if (MISTYPED_ARGUMENT.matcher(value).find()) {
                    add(Severity.WARNING, "en", base, key, "mistyped argument: " + value);
                }
            }
        }

        // Translated files
        for (Map.Entry<String, Map<String, PropertiesFile>> locEntry : translations.entrySet()) {
            final String locale = locEntry.getKey();
            final Map<String, PropertiesFile> files = locEntry.getValue();
            final Stats st = stats.computeIfAbsent(locale, l -> new Stats());

            for (PropertiesFile file : files.values()) {
                checkFile(file, locale);

                if (!bases.containsKey(file.radix)) {
                    add(
                            Severity.ERROR,
                            locale,
                            file,
                            null,
                            "no base file " + file.radix + ".properties: this file is never used");
                }
            }

            for (PropertiesFile base : bases.values()) {
                final PropertiesFile file = files.get(base.radix);

                if (file != null) {
                    st.files++;
                }

                for (Map.Entry<String, String> entry : base.values.entrySet()) {
                    final String key = entry.getKey();
                    final String english = entry.getValue();

                    if (!isTranslatable(key, english)) {
                        continue;
                    }

                    final String value = (file != null) ? file.values.get(key) : null;

                    if (value == null || value.isBlank()) {
                        st.missing++;
                        missing.computeIfAbsent(locale, l -> new TreeMap<>()).computeIfAbsent(
                                base.radix,
                                r -> new ArrayList<>()).add(key);
                    } else {
                        st.translated++;

                        if (value.equals(english)) {
                            st.identical++;
                            identical.computeIfAbsent(locale, l -> new TreeMap<>())
                                    .computeIfAbsent(base.radix, r -> new ArrayList<>()).add(key);
                        }
                    }
                }

                if (file == null) {
                    continue;
                }

                for (Map.Entry<String, String> entry : file.values.entrySet()) {
                    final String key = entry.getKey();
                    final String value = entry.getValue();
                    final String english = base.values.get(key);

                    if (english == null) {
                        if (SWING_KEY.matcher(key).find()) {
                            continue;
                        }

                        st.obsolete++;
                        add(Severity.WARNING, locale, file, key, "key not in the base file");
                    } else {
                        checkValue(file, locale, key, english, value);
                    }
                }
            }
        }

        for (Finding finding : findings) {
            if (!finding.locale.equals("en")) {
                final Stats st = stats.get(finding.locale);

                if (finding.severity == Severity.ERROR) {
                    st.errors++;
                } else {
                    st.warnings++;
                }
            }
        }
    }

    //-----------//
    // checkFile //
    //-----------//
    private void checkFile (PropertiesFile file,
                            String locale)
    {
        if (file.readError != null) {
            add(Severity.ERROR, locale, file, null, file.readError);
        }

        if (file.bom) {
            final String first = file.values.isEmpty() ? "" : file.values.keySet().iterator()
                    .next();
            add(
                    Severity.ERROR,
                    locale,
                    file,
                    null,
                    "starts with a byte order mark (BOM): Java will not find its first key "
                            + first);
        }

        for (String key : file.duplicates) {
            add(Severity.WARNING, locale, file, key, "duplicated key, only the last value is used");
        }
    }

    //--------------------//
    // checkMessageFormat //
    //--------------------//
    /**
     * Check that the value can be parsed as a MessageFormat pattern, after the same
     * apostrophe protection as done by ResourceUtil.format().
     */
    private void checkMessageFormat (PropertiesFile file,
                                     String locale,
                                     String key,
                                     String value)
    {
        if (!ARGUMENT_START.matcher(value).find()) {
            return;
        }

        try {
            new MessageFormat(value.replace("'", "''"));
        } catch (IllegalArgumentException ex) {
            add(
                    Severity.ERROR,
                    locale,
                    file,
                    key,
                    "invalid MessageFormat pattern (" + ex.getMessage() + "): " + value);
        }
    }

    //------------//
    // checkValue //
    //------------//
    private void checkValue (PropertiesFile file,
                             String locale,
                             String key,
                             String english,
                             String value)
    {
        checkMessageFormat(file, locale, key, value);

        // MessageFormat arguments, compared as sets (the sentence order may change)
        final Set<String> enArgs = arguments(english);
        final Set<String> args = arguments(value);

        if (!enArgs.equals(args)) {
            final Set<String> lost = new TreeSet<>(enArgs);
            lost.removeAll(args);
            final Set<String> extra = new TreeSet<>(args);
            extra.removeAll(enArgs);
            final StringBuilder sb = new StringBuilder("arguments differ from English:");

            if (!lost.isEmpty()) {
                sb.append(" lost ").append(braces(lost));
            }

            if (!extra.isEmpty()) {
                sb.append(" unknown ").append(braces(extra));
            }

            add(Severity.ERROR, locale, file, key, sb.toString());
        }

        // String.format specifiers, compared in order
        final List<String> enSpecs = all(SPECIFIER, english, 0);
        final List<String> specs = all(SPECIFIER, value, 0);

        if (!enSpecs.equals(specs)) {
            add(
                    Severity.ERROR,
                    locale,
                    file,
                    key,
                    "format specifiers differ from English: " + enSpecs + " vs " + specs);
        }

        // ${...} references, compared as sorted lists
        final List<String> enRefs = sorted(all(REFERENCE, english, 0));
        final List<String> refs = sorted(all(REFERENCE, value, 0));

        if (!enRefs.equals(refs)) {
            add(
                    Severity.WARNING,
                    locale,
                    file,
                    key,
                    "references differ from English: " + enRefs + " vs " + refs);
        }

        // HTML tags, compared as sorted lists (Swing renders HTML only for "<html>" texts)
        final List<String> enTags = sorted(lower(all(TAG, english, 1)));
        final List<String> tags = sorted(lower(all(TAG, value, 1)));

        if (enTags.contains("html") && !enTags.equals(tags)) {
            add(
                    Severity.WARNING,
                    locale,
                    file,
                    key,
                    "HTML tags differ from English: " + enTags + " vs " + tags);
        }

        // Mnemonic markers, in menu and button texts
        if (key.endsWith("text") || key.endsWith("Text")) {
            final int marks = mnemonics(value);

            if (marks > 1) {
                add(Severity.WARNING, locale, file, key, marks + " mnemonic markers '&': " + value);
            }
        }
    }

    //-----//
    // add //
    //-----//
    private void add (Severity severity,
                      String locale,
                      PropertiesFile file,
                      String key,
                      String message)
    {
        findings.add(new Finding(severity, locale, file.relativePath, key, message));
    }

    //------//
    // scan //
    //------//
    private void scan ()
        throws IOException
    {
        final List<Path> paths;

        try (Stream<Path> stream = Files.walk(root)) {
            paths = stream.filter(p -> p.getFileName().toString().endsWith(".properties")) //
                    .filter(p -> !isSkipped(root.relativize(p))) //
                    .sorted().collect(Collectors.toList());
        }

        for (Path path : paths) {
            final String rel = root.relativize(path).toString().replace('\\', '/');
            final String name = rel.substring(0, rel.length() - ".properties".length());
            final int slash = name.lastIndexOf('/');
            final String dir = name.substring(0, slash + 1);
            final Matcher m = LOCALE_SUFFIX.matcher(name.substring(slash + 1));

            if (m.matches() && LANGUAGES.contains(m.group(2))) {
                final String locale = m.group(2) + (m.group(3) != null ? m.group(3) : "");

                if (wantedLocales.isEmpty() || wantedLocales.contains(locale)) {
                    final PropertiesFile file = read(path, rel, dir + m.group(1));
                    translations.computeIfAbsent(locale, l -> new TreeMap<>()).put(
                            file.radix,
                            file);
                }
            } else {
                final PropertiesFile file = read(path, rel, name);
                bases.put(file.radix, file);
            }
        }

        for (String locale : wantedLocales) {
            translations.computeIfAbsent(locale, l -> new TreeMap<>());
        }
    }

    //--------//
    // report //
    //--------//
    private String report (boolean markdown,
                           boolean details)
    {
        final StringWriter sw = new StringWriter();
        final PrintWriter out = new PrintWriter(sw);
        final String h2 = markdown ? "## " : "";
        final String bullet = markdown ? "- " : "    ";

        out.println((markdown ? "# " : "") + "Translation check of " + root);
        out.println();
        out.println(
                bases.size() + " base files, " + translatableCount + " keys to translate ("
                        + otherCount + " other keys: icons, shortcuts, URLs, references)");
        out.println();

        // Summary table
        final String[] header = { "Locale", "Files", "Translated", "%", "Missing", "Same as EN",
                "Obsolete", "Errors", "Warnings" };
        final List<String[]> rows = new ArrayList<>();
        rows.add(header);

        for (Map.Entry<String, Stats> entry : stats.entrySet()) {
            final Stats st = entry.getValue();
            final double pct = translatableCount == 0 ? 0 : (100.0 * st.translated)
                    / translatableCount;
            rows.add(
                    new String[] { entry.getKey(), st.files + "/" + bases.size(),
                            st.translated + "/" + translatableCount, String.format(
                                    Locale.ROOT,
                                    "%.1f",
                                    pct), String.valueOf(st.missing), String.valueOf(st.identical),
                            String.valueOf(st.obsolete), String.valueOf(st.errors), String.valueOf(
                                    st.warnings) });
        }

        printTable(out, rows, markdown);
        out.println();

        // Errors and warnings
        for (Severity severity : Severity.values()) {
            final List<Finding> list = findings.stream().filter(f -> f.severity == severity)
                    .collect(Collectors.toList());
            out.println(h2 + (severity == Severity.ERROR ? "Errors" : "Warnings") + " ("
                    + list.size() + ")");
            out.println();

            String lastFile = null;

            for (Finding f : list) {
                if (!f.file.equals(lastFile)) {
                    if (markdown && lastFile != null) {
                        out.println(); // Keep the next file out of the previous list
                    }

                    out.println((markdown ? "**" : "") + "[" + f.locale + "] " + f.file
                            + (markdown ? "**" : ""));
                    lastFile = f.file;
                }

                final String text = (f.key != null ? f.key + ": " : "") + f.message;
                out.println(bullet + (markdown ? "`" + text.replace("`", "'") + "`" : text));
            }

            if (!list.isEmpty()) {
                out.println();
            }
        }

        // Missing keys
        out.println(h2 + "Missing translations");
        out.println();

        for (String locale : stats.keySet()) {
            final Map<String, List<String>> byFile = missing.getOrDefault(locale, Map.of());

            if (byFile.isEmpty()) {
                continue;
            }

            out.println((markdown ? "**" : "") + "[" + locale + "] " + stats.get(locale).missing
                    + " missing" + (markdown ? "**" : ""));

            for (Map.Entry<String, List<String>> entry : byFile.entrySet()) {
                final List<String> keys = entry.getValue();
                final boolean noFile = !translations.get(locale).containsKey(entry.getKey());
                out.println(bullet + entry.getKey() + ": " + keys.size()
                        + (noFile ? " (no file)" : "") + (details ? " " + keys : ""));
            }

            out.println();
        }

        if (details) {
            out.println(h2 + "Values identical to English");
            out.println();

            for (Map.Entry<String, Map<String, List<String>>> locEntry : identical.entrySet()) {
                for (Map.Entry<String, List<String>> entry : locEntry.getValue().entrySet()) {
                    out.println(bullet + "[" + locEntry.getKey() + "] " + entry.getKey() + ": "
                            + entry.getValue());
                }
            }

            out.println();
        }

        out.flush();

        return sw.toString();
    }

    //------------//
    // errorCount //
    //------------//
    private long errorCount ()
    {
        return findings.stream().filter(f -> f.severity == Severity.ERROR).count();
    }

    //~ Static Methods -----------------------------------------------------------------------------

    private static List<String> all (Pattern pattern,
                                     String value,
                                     int group)
    {
        final List<String> list = new ArrayList<>();
        final Matcher m = pattern.matcher(value);

        while (m.find()) {
            list.add(m.group(group));
        }

        return list;
    }

    private static Set<String> arguments (String value)
    {
        return new TreeSet<>(all(ARGUMENT, value, 1));
    }

    private static String braces (Set<String> indices)
    {
        return indices.stream().map(i -> "{" + i + "}").collect(Collectors.joining(" "));
    }

    /**
     * Tell whether the base key/value needs a translation.
     */
    private static boolean isTranslatable (String key,
                                           String value)
    {
        final String v = value.trim();

        return !v.isEmpty() //
                && !NON_TRANSLATABLE_KEY.matcher(key).find()
                && !REFERENCE_ONLY.matcher(v).matches()
                && !URL_OR_PATH.matcher(v).matches()
                && LETTER.matcher(v).find();
    }

    /**
     * Skip build output and hidden folders, as AlignValues does.
     */
    private static boolean isSkipped (Path relative)
    {
        for (Path part : relative) {
            final String name = part.toString();

            if (name.equals("build") || name.startsWith(".")) {
                return true;
            }
        }

        return false;
    }

    private static List<String> lower (List<String> list)
    {
        return list.stream().map(s -> s.toLowerCase(Locale.ROOT)).collect(Collectors.toList());
    }

    private static int mnemonics (String value)
    {
        final String stripped = ENTITY.matcher(value.replace("'&'", "")).replaceAll("");

        return all(MNEMONIC, stripped, 0).size();
    }

    private static void printTable (PrintWriter out,
                                    List<String[]> rows,
                                    boolean markdown)
    {
        final int[] widths = new int[rows.get(0).length];

        for (String[] row : rows) {
            for (int i = 0; i < row.length; i++) {
                widths[i] = Math.max(widths[i], row[i].length());
            }
        }

        for (int r = 0; r < rows.size(); r++) {
            final String[] row = rows.get(r);
            final StringBuilder sb = new StringBuilder(markdown ? "|" : "");

            for (int i = 0; i < row.length; i++) {
                final String cell = (i == 0) ? pad(row[i], widths[i], false)
                        : pad(row[i], widths[i], true);
                sb.append(markdown ? " " + cell + " |" : (i == 0 ? "" : "  ") + cell);
            }

            out.println(sb);

            if (markdown && r == 0) {
                final StringBuilder sep = new StringBuilder("|");

                for (int i = 0; i < row.length; i++) {
                    sep.append(i == 0 ? " :--- |" : " ---: |");
                }

                out.println(sep);
            }
        }
    }

    private static String pad (String s,
                               int width,
                               boolean right)
    {
        final String spaces = " ".repeat(Math.max(0, width - s.length()));

        return right ? spaces + s : s + spaces;
    }

    /**
     * Read a .properties file the way Java does (UTF-8), while recording the key order,
     * the duplicated keys, a byte order mark and invalid UTF-8.
     */
    private static PropertiesFile read (Path path,
                                        String relativePath,
                                        String radix)
    {
        final PropertiesFile file = new PropertiesFile(relativePath, radix);

        try {
            final byte[] bytes = Files.readAllBytes(path);
            int offset = 0;

            if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF && (bytes[1] & 0xFF) == 0xBB
                    && (bytes[2] & 0xFF) == 0xBF) {
                file.bom = true;
                offset = 3;
            }

            final String text = StandardCharsets.UTF_8.newDecoder() //
                    .onMalformedInput(CodingErrorAction.REPORT) //
                    .onUnmappableCharacter(CodingErrorAction.REPORT) //
                    .decode(ByteBuffer.wrap(bytes, offset, bytes.length - offset)).toString();

            final Properties properties = new Properties()
            {
                @Override
                public synchronized Object put (Object key,
                                                Object value)
                {
                    final String k = (String) key;

                    if (file.values.containsKey(k)) {
                        file.duplicates.add(k);
                    }

                    file.values.put(k, (String) value);

                    return super.put(key, value);
                }
            };

            properties.load(new StringReader(text));
        } catch (CharacterCodingException ex) {
            file.readError = "not valid UTF-8";
        } catch (IOException | IllegalArgumentException ex) {
            file.readError = "cannot be read: " + ex.getMessage();
        }

        return file;
    }

    private static List<String> sorted (List<String> list)
    {
        final List<String> copy = new ArrayList<>(list);
        Collections.sort(copy);

        return copy;
    }

    //------//
    // main //
    //------//
    /**
     * Run the check and print the report.
     *
     * @param args options and optional folder, see the class documentation
     * @throws IOException if the folder cannot be scanned or the Markdown file written
     */
    public static void main (String[] args)
        throws IOException
    {
        Path folder = null;
        final Set<String> locales = new TreeSet<>();
        boolean details = false;
        boolean strict = false;
        Path markdown = null;

        for (String arg : args) {
            if (arg.startsWith("--locales=")) {
                locales.addAll(Arrays.asList(arg.substring(10).split("\\s*,\\s*")));
                locales.remove("");
            } else if (arg.equals("--details")) {
                details = true;
            } else if (arg.equals("--strict")) {
                strict = true;
            } else if (arg.startsWith("--markdown=")) {
                markdown = Paths.get(arg.substring(11));
            } else if (arg.startsWith("--")) {
                System.err.println("Unknown option " + arg + ", see CheckTranslations javadoc");
                System.exit(2);
            } else {
                folder = Paths.get(arg);
            }
        }

        if (folder == null) {
            folder = Paths.get(DEFAULT_FOLDER);

            if (!Files.isDirectory(folder)) {
                folder = Paths.get("app").resolve(DEFAULT_FOLDER);
            }
        }

        if (!Files.isDirectory(folder)) {
            System.err.println("No folder " + folder);
            System.exit(2);
        }

        final CheckTranslations checker = new CheckTranslations(folder.normalize(), locales);
        checker.scan();
        checker.check();
        final PrintStream out = new PrintStream(
                new FileOutputStream(FileDescriptor.out),
                true,
                StandardCharsets.UTF_8);
        out.print(checker.report(false, details));

        if (markdown != null) {
            Files.writeString(markdown, checker.report(true, details), StandardCharsets.UTF_8);
            out.println("Markdown report written to " + markdown);
        }

        if (strict && checker.errorCount() > 0) {
            System.exit(1);
        }
    }

    //~ Inner Classes ------------------------------------------------------------------------------

    //---------//
    // Finding //
    //---------//
    private static class Finding
    {
        final Severity severity;

        final String locale;

        final String file;

        final String key;

        final String message;

        Finding (Severity severity,
                 String locale,
                 String file,
                 String key,
                 String message)
        {
            this.severity = severity;
            this.locale = locale;
            this.file = file;
            this.key = key;
            this.message = message;
        }
    }

    //----------------//
    // PropertiesFile //
    //----------------//
    private static class PropertiesFile
    {
        /** Path relative to the root folder. */
        final String relativePath;

        /** Relative path without locale suffix and extension. */
        final String radix;

        /** Values, in file order. */
        final Map<String, String> values = new LinkedHashMap<>();

        /** Keys defined more than once. */
        final List<String> duplicates = new ArrayList<>();

        /** File starts with a byte order mark. */
        boolean bom;

        /** Problem met while reading the file, if any. */
        String readError;

        PropertiesFile (String relativePath,
                        String radix)
        {
            this.relativePath = relativePath;
            this.radix = radix;
        }
    }

    //-------//
    // Stats //
    //-------//
    private static class Stats
    {
        int files;

        int translated;

        int missing;

        int identical;

        int obsolete;

        int errors;

        int warnings;
    }
}
