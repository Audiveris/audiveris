//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                     D y n a m i c s W o r d                                    //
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
package org.audiveris.omr.text;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Enum <code>DynamicsWord</code> handles the words that describe a gradual change in dynamics,
 * such as "cresc.", "decrescendo" or "dim.".
 * <p>
 * Such a word can be printed as syllables spread along the staff, as in "cre - scen - do".
 *
 * @author Hervé Bitteur
 */
public enum DynamicsWord
{
    CRESCENDO("cresc|crescendo"),
    DIMINUENDO("decr|decresc|decrescendo|dim|dimin|diminuendo");

    /** Maximum number of letters in a dynamics word. */
    public static final int MAX_LENGTH = "decrescendo".length();

    /** A dynamics sign, as read by OCR. */
    private static final Pattern SIGN = Pattern.compile("m?[fp]+|[sr]f+z?");

    /** Letters in several pieces, with the punctuation that ends them, then perhaps dashes. */
    private static final Pattern SYLLABLES = Pattern.compile(
            "\\p{L}+(?:[^\\p{L}\\p{N}]+\\p{L}+)+([^\\p{L}\\p{N}]*?)[-_\u2013\u2014\\s]*");

    /** Words often found right before or after a dynamics word. */
    private static final Pattern MODIFIERS = Pattern.compile(
            "(?:(?:(?:un )?poco|a|accel|al|assai|dolce|e|ed|espr|espress|espressivo|legato|ma"
                    + "|molto|non|pi[uù]|rall|rit|ritard|sempre|string|stringendo|subito) )*");

    /** Pattern for the word, in lower case and without punctuation. */
    private final Pattern pattern;

    DynamicsWord (String regex)
    {
        pattern = Pattern.compile(regex);
    }

    //~ Static Methods -----------------------------------------------------------------------------

    //--------------//
    // areModifiers //
    //--------------//
    /**
     * Report whether the provided words can go with a dynamics word, as in "poco a poco cresc.".
     *
     * @param words the words to check
     * @return true if all of them can
     */
    public static boolean areModifiers (List<TextWord> words)
    {
        final StringBuilder sb = new StringBuilder();

        for (TextWord word : words) {
            final String letters = lettersOf(word.getValue());

            if (!letters.isEmpty()) {
                sb.append(letters).append(' ');
            }
        }

        return MODIFIERS.matcher(sb).matches();
    }

    //----//
    // in //
    //----//
    /**
     * Report the dynamics word, if any, contained in the provided text.
     *
     * @param text any text, such as "poco a poco cresc." or "sempre di - mi - nu - en - do"
     * @return the dynamics word, or null if there is none or if they contradict one another
     */
    public static DynamicsWord in (String text)
    {
        final StringBuilder all = new StringBuilder();
        final StringBuilder syllables = new StringBuilder();
        DynamicsWord found = null;

        for (String item : text.split("\\s+")) {
            final String letters = lettersOf(item);

            if (letters.equals("non") || letters.equals("senza")) {
                return null;
            }

            if (!isModifier(item) && !isSign(item)) {
                all.append(letters);
            }

            final DynamicsWord word = of(letters);

            if (word != null) {
                if ((found != null) && (found != word)) {
                    return null;
                }

                found = word;
            } else if (!isModifier(item) && !isSign(item)) {
                syllables.append(letters);
            }
        }

        // A syllable may look like a word, as in "de - cresc - en - do"
        final DynamicsWord whole = of(all.toString());

        if (whole != null) {
            return whole;
        }

        final DynamicsWord joined = of(syllables.toString());

        if (found == null) {
            return joined;
        }

        return ((joined == null) || (joined == found)) ? found : null;
    }

    //--------//
    // isPart //
    //--------//
    /**
     * Report whether the provided word belongs to a text that holds a dynamics word, such as the
     * "cre" of "p cre - scen - do".
     * A dynamics sign such as "p" does not, so that it can still be recognized as a symbol.
     *
     * @param word the word to check
     * @param text the whole text the word is part of
     * @return true if so
     */
    public static boolean isPart (String word,
                                  String text)
    {
        return !isSign(word) && (in(text) != null);
    }

    //------------//
    // isModifier //
    //------------//
    /**
     * Report whether the provided word can go with a dynamics word, like "poco" or "molto".
     *
     * @param value the word to check
     * @return true if so
     */
    public static boolean isModifier (String value)
    {
        return MODIFIERS.matcher(lettersOf(value) + " ").matches();
    }

    //--------//
    // isSign //
    //--------//
    /**
     * Report whether the provided word is a dynamics sign such as "mf", read as text by OCR.
     *
     * @param value the word to check
     * @return true if so
     */
    public static boolean isSign (String value)
    {
        return SIGN.matcher(lettersOf(value)).matches();
    }

    //---------------//
    // joinSyllables //
    //---------------//
    /**
     * Join the syllables of the dynamics word, if any, contained in the provided text.
     * <p>
     * The dashes between the syllables are replaced by one after the word, unless other words
     * follow it.
     *
     * @param text any text, such as "poco cre - scen - do"
     * @return the same text with the word in one piece, such as "poco crescendo -", or null if
     *         there are no such syllables
     */
    public static String joinSyllables (String text)
    {
        final String[] items = text.trim().split("\\s+");

        for (int first = 0; first < items.length; first++) {
            for (int last = items.length - 1; last >= first; last--) {
                final String run = String.join(" ", Arrays.copyOfRange(items, first, last + 1));
                final Matcher matcher = SYLLABLES.matcher(run);

                if (matcher.matches() && (of(run) != null)) {
                    final String word = normalize(run);
                    final String start = Character.isUpperCase(run.charAt(0))
                            ? word.substring(0, 1).toUpperCase(Locale.ROOT) + word.substring(1)
                            : word;
                    items[first] = start + matcher.group(1)
                            + ((last == (items.length - 1)) ? " -" : "");
                    Arrays.fill(items, first + 1, last + 1, "");

                    return String.join(" ", items).replaceAll(" +", " ").trim();
                }
            }
        }

        return null;
    }

    //-----------//
    // lettersOf //
    //-----------//
    /**
     * Report just the letters of the provided text, in lower case.
     *
     * @param text the text to filter
     * @return the letters found, perhaps an empty string
     */
    public static String lettersOf (String text)
    {
        return text.replaceAll("[^\\p{L}]", "").toLowerCase(Locale.ROOT);
    }

    //-----------//
    // normalize //
    //-----------//
    private static String normalize (String text)
    {
        // OCR often reads the "scen" syllable as "seen", and an "i" as an "l"
        return lettersOf(text).replace("seen", "scen").replace('l', 'i');
    }

    //----//
    // of //
    //----//
    /**
     * Report the dynamics word, if any, made by the letters of the provided text.
     *
     * @param text a word such as "cresc." or a sequence of syllables such as "cre - scen - do"
     * @return the dynamics word or null
     */
    public static DynamicsWord of (String text)
    {
        final String letters = normalize(text);

        for (DynamicsWord word : values()) {
            if (word.pattern.matcher(letters).matches()) {
                return word;
            }
        }

        return null;
    }
}
