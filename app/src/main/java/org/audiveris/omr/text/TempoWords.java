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

import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Class <code>TempoWords</code> gathers the usual tempo words, with their playback tempo.
 */
public abstract class TempoWords
{
    //~ Static fields/initializers -----------------------------------------------------------------

    /** Number of quarters per minute for each tempo word, as in MuseScore palette. */
    private static final Map<String, Integer> TEMPOS = Map.ofEntries(
            Map.entry("grave", 35),
            Map.entry("largo", 50),
            Map.entry("lento", 52),
            Map.entry("larghetto", 63),
            Map.entry("adagio", 71),
            Map.entry("andante", 92),
            Map.entry("andantino", 94),
            Map.entry("moderato", 114),
            Map.entry("allegretto", 116),
            Map.entry("allegro", 144),
            Map.entry("vivace", 172),
            Map.entry("presto", 187),
            Map.entry("prestissimo", 200));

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
     * Report the usual tempo of a text that starts with a tempo word, such as "Allegro con brio".
     * <p>
     * The tempo word may also follow "molto", or another word and "e", as in "Leggiero e Vivace".
     *
     * @param text the provided text
     * @return the number of quarters per minute, or null if there is no such tempo word
     */
    public static Integer getTempo (String text)
    {
        final String[] words = text.strip().toLowerCase(Locale.ROOT).split("\\P{L}+");
        int index = 0;

        if ((words.length > 1) && words[0].equals("molto")) {
            index = 1;
        } else if ((words.length > 2) && (words[1].equals("e") || words[1].equals("ed"))) {
            index = TEMPOS.containsKey(words[0]) ? 0 : 2;
        }

        return (words.length > 0) ? TEMPOS.get(words[index]) : null;
    }
}
