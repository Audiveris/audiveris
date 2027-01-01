//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                        T e m p o W o r d s                                         //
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

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Class <code>TempoWords</code> gathers the usual tempo words, with their playback tempo.
 */
public abstract class TempoWords
{
    //~ Static fields/initializers -----------------------------------------------------------------

    /**
     * Number of quarters per minute for each word (or pair of words) that names a tempo.
     * <p>
     * The values of the 13 usual Italian words are those of the MuseScore palette, the other ones
     * are mere estimates in the same order. Words are written here without accents.
     */
    private static final Map<String, Integer> TEMPOS = Map.ofEntries(
            Map.entry("larghissimo", 24),
            Map.entry("grave", 35),
            Map.entry("lentissimo", 40),
            Map.entry("largo", 50),
            Map.entry("lento", 52),
            Map.entry("larghetto", 63),
            Map.entry("adagio", 71),
            Map.entry("adagietto", 74),
            Map.entry("andante", 92),
            Map.entry("andantino", 94),
            Map.entry("andante moderato", 103),
            Map.entry("moderato", 114),
            Map.entry("allegretto", 116),
            Map.entry("allegro moderato", 128),
            Map.entry("allegro", 144),
            Map.entry("allegro vivace", 156),
            Map.entry("vivace", 172),
            Map.entry("vivo", 172),
            Map.entry("vivacissimo", 176),
            Map.entry("allegrissimo", 178),
            Map.entry("presto", 187),
            Map.entry("prestissimo", 200),
            // French
            Map.entry("lent", 52),
            Map.entry("modere", 114),
            Map.entry("vif", 144),
            Map.entry("vite", 144),
            Map.entry("vivement", 144),
            // German
            Map.entry("langsam", 52),
            Map.entry("massig", 114),
            Map.entry("lebhaft", 144),
            Map.entry("rasch", 144),
            Map.entry("schnell", 144));

    /**
     * Number of quarters per minute for each word of mood, which gives a tempo only when it is
     * the heading of a score that has no tempo word. All values are mere estimates.
     */
    private static final Map<String, Integer> MOODS = Map.ofEntries(
            Map.entry("lamentabile", 60),
            Map.entry("lamentoso", 60),
            Map.entry("largamente", 60),
            Map.entry("calmato", 72),
            Map.entry("ruhig", 72),
            Map.entry("sostenuto", 76),
            Map.entry("cantabile", 80),
            Map.entry("grandioso", 80),
            Map.entry("pesante", 80),
            Map.entry("tranquillo", 80),
            Map.entry("maestoso", 88),
            Map.entry("amabile", 92),
            Map.entry("comodo", 100),
            Map.entry("grazioso", 100),
            Map.entry("con moto", 108),
            Map.entry("alla marcia", 112),
            Map.entry("risoluto", 112),
            Map.entry("bewegt", 114),
            Map.entry("anime", 120),
            Map.entry("animato", 120),
            Map.entry("appassionato", 120),
            Map.entry("capriccioso", 120),
            Map.entry("energico", 120),
            Map.entry("giocoso", 120),
            Map.entry("mosso", 120),
            Map.entry("scherzando", 126),
            Map.entry("agitato", 132),
            Map.entry("brillante", 132),
            Map.entry("spiritoso", 132),
            Map.entry("con brio", 144),
            Map.entry("con fuoco", 144));

    /** Words of a gradual change, after which a word gives no tempo. */
    private static final Pattern GRADUAL = Pattern.compile(
            "rit(ard(ando)?|en(uto)?)?|rall(entando)?|acc(el(erando)?)?|allarg(ando)?|string(endo)?");

    /** Words that reverse or compare what follows them. */
    private static final Pattern COMPARISON = Pattern.compile("piu|meno|plus|moins|non|nicht|pas");

    /** Words which get faster with "più" and slower with "meno". */
    private static final Pattern FAST = Pattern.compile("mosso|allegro|vivo|vivace|presto");

    /** Words which get slower with "più" and faster with "meno". */
    private static final Pattern SLOW = Pattern.compile("lento|largo|adagio");

    /** Tempo ratio of "più mosso". */
    private static final double FASTER = 1.15;

    /** Tempo ratio of "meno mosso". */
    private static final double SLOWER = 0.85;

    /** A return to the current tempo: "a tempo", but not "a tempo di Menuetto". */
    private static final Pattern A_TEMPO = Pattern.compile("\\ba tempo\\b(?! di\\b)");

    /** A return to the first tempo: "Tempo I", "Tempo primo", "Tempo 1º". */
    private static final Pattern FIRST_TEMPO = Pattern.compile(
            "tempo\\s+(primo|[i1][º°]?)(?![\\p{L}\\p{N}]).*",
            Pattern.CASE_INSENSITIVE);

    //~ Constructors -------------------------------------------------------------------------------

    /** Not meant to be instantiated. */
    private TempoWords ()
    {
    }

    //~ Static Methods -----------------------------------------------------------------------------

    //--------------//
    // isFirstTempo //
    //--------------//
    /**
     * Report whether a text asks to return to the first tempo, such as "Tempo I".
     *
     * @param text the provided text
     * @return true if so
     */
    public static boolean isFirstTempo (String text)
    {
        return FIRST_TEMPO.matcher(text.strip()).matches();
    }

    //----------//
    // getTempo //
    //----------//
    /**
     * Report the usual tempo of a text with a tempo word, such as "Allegro con brio".
     * <p>
     * A known pair of words, such as "Allegro moderato", wins, and else the first tempo word.
     *
     * @param text the provided text
     * @return the number of quarters per minute, or null if there is no such tempo word
     */
    public static Integer getTempo (String text)
    {
        return lookUp(words(text), TEMPOS);
    }

    //--------------//
    // getMoodTempo //
    //--------------//
    /**
     * Report the tempo suggested by a heading of mood, such as "Tranquillo".
     * <p>
     * Only a capitalized text qualifies. The caller has to check that it heads the score.
     *
     * @param text the provided text
     * @return the number of quarters per minute, or null
     */
    public static Integer getMoodTempo (String text)
    {
        final String stripped = text.strip();

        if (stripped.isEmpty() || !Character.isUpperCase(stripped.codePointAt(0))) {
            return null;
        }

        return lookUp(words(text), MOODS);
    }

    //---------------//
    // getTempoRatio //
    //---------------//
    /**
     * Report the change asked by a text such as "meno mosso" or "Più lento".
     *
     * @param text the provided text
     * @return the ratio to apply to the current tempo, or null
     */
    public static Double getTempoRatio (String text)
    {
        final List<String> words = words(text);

        for (int i = 0; i < (words.size() - 1); i++) {
            final boolean more = words.get(i).equals("piu");

            if (!more && !words.get(i).equals("meno")) {
                continue;
            }

            if (words.subList(0, i).contains("sempre") || isGradual(words.subList(0, i))) {
                return null;
            }

            final String next = words.get(i + 1);

            if (FAST.matcher(next).matches()) {
                return more ? FASTER : SLOWER;
            }

            if (SLOW.matcher(next).matches()) {
                return more ? SLOWER : FASTER;
            }
        }

        return null;
    }

    //----------//
    // isATempo //
    //----------//
    /**
     * Report whether a text asks to return to the current tempo, that is "a tempo".
     *
     * @param text the provided text
     * @return true if so
     */
    public static boolean isATempo (String text)
    {
        return A_TEMPO.matcher(String.join(" ", words(text))).find();
    }

    //-----------//
    // isGradual //
    //-----------//
    private static boolean isGradual (List<String> words)
    {
        return words.stream().anyMatch(w -> GRADUAL.matcher(w).matches())
                || String.join(" ", words).contains("poco a poco");
    }

    //--------//
    // lookUp //
    //--------//
    /** Report the value of the first known pair of words, or else of the first known word. */
    private static Integer lookUp (List<String> words,
                                   Map<String, Integer> values)
    {
        for (int length = 2; length > 0; length--) {
            for (int i = 0; (i + length) <= words.size(); i++) {
                final Integer value = values.get(String.join(" ", words.subList(i, i + length)));

                if (value == null) {
                    continue;
                }

                final List<String> before = words.subList(0, i);

                if (((i > 0) && COMPARISON.matcher(words.get(i - 1)).matches())
                        || isGradual(before)) {
                    return null;
                }

                return value;
            }
        }

        return null;
    }

    //-------//
    // words //
    //-------//
    /** Report the words of a text, in lower case and without accents. */
    private static List<String> words (String text)
    {
        final String plain = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT).replace("ß", "ss").strip();

        return List.of(plain.split("\\P{L}+")).stream().filter(w -> !w.isEmpty()).toList();
    }
}
