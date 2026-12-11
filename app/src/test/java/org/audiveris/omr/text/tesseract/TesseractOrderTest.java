//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                              T e s s e r a c t O r d e r T e s t                               //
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
package org.audiveris.omr.text.tesseract;

import org.audiveris.omr.text.FontInfo;
import org.audiveris.omr.text.TextChar;
import org.audiveris.omr.text.TextLine;
import org.audiveris.omr.text.TextWord;
import static org.audiveris.omr.util.StringUtil.EXTENSION_CHAR;
import static org.audiveris.omr.util.StringUtil.HYPHEN_STRING;

import static org.junit.Assert.assertEquals;
import org.junit.Test;

import java.awt.Rectangle;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Unitary tests for the LSTM text handling of class <code>TesseractOrder</code>.
 */
public class TesseractOrderTest
{
    private static final double EPSILON = 1e-6;

    private static final String EXTENSION = String.valueOf(EXTENSION_CHAR);

    //~ Confidence ---------------------------------------------------------------------------------

    @Test
    public void confidence_is_rescaled_from_the_symbol_floor ()
    {
        // Default floor is 0.82: 0.91 is half way to 1
        assertEquals(0.5, TesseractOrder.lstmConfidence(word("amor", 0.1), 0.91), EPSILON);
    }

    @Test
    public void confidence_keeps_the_engine_value_when_better ()
    {
        assertEquals(0.9, TesseractOrder.lstmConfidence(word("amor", 0.9), 0.91), EPSILON);
    }

    @Test
    public void confidence_below_the_floor_is_null ()
    {
        assertEquals(0.0, TesseractOrder.lstmConfidence(word("amor", 0.0), 0.5), EPSILON);
    }

    @Test
    public void confidence_of_punctuation_is_the_symbols_mean ()
    {
        assertEquals(0.91, TesseractOrder.lstmConfidence(word("--", 0.1), 0.91), EPSILON);
    }

    //~ Hyphens ------------------------------------------------------------------------------------

    @Test
    public void a_wide_dot_is_a_hyphen ()
    {
        // Dot box is 8 x 4: wider than 1.6 times its height
        final TextWord word = word(ch("a", 0, 10, 20), ch(".", 14, 8, 4));
        TesseractOrder.flatDotsToHyphens(line(word));

        assertEquals("a" + HYPHEN_STRING, word.getValue());
    }

    @Test
    public void a_round_dot_stays_a_dot ()
    {
        final TextWord word = word(ch("a", 0, 10, 20), ch(".", 14, 4, 4));
        TesseractOrder.flatDotsToHyphens(line(word));

        assertEquals("a.", word.getValue());
    }

    //~ Extensions ---------------------------------------------------------------------------------

    @Test
    public void a_run_of_dots_is_an_extension ()
    {
        final TextWord word = word(
                ch("a", 0, 10, 20),
                ch("h", 12, 10, 20),
                ch(".", 24, 4, 4),
                ch(".", 30, 4, 4),
                ch(".", 36, 4, 4),
                ch(".", 42, 4, 4));
        TesseractOrder.dotLeadersToExtensions(line(word));

        assertEquals("ah" + EXTENSION.repeat(4), word.getValue());
    }

    @Test
    public void a_run_of_dots_and_hyphens_is_an_extension ()
    {
        final TextWord word = word(
                ch("o", 0, 10, 20),
                ch(".", 12, 4, 4),
                ch(HYPHEN_STRING, 18, 8, 3),
                ch(".", 28, 4, 4),
                ch(HYPHEN_STRING, 34, 8, 3));
        TesseractOrder.dotLeadersToExtensions(line(word));

        assertEquals("o" + EXTENSION.repeat(4), word.getValue());
    }

    @Test
    public void an_ellipsis_is_kept ()
    {
        // Fewer than 4 trailing characters
        final TextWord word = word(
                ch("a", 0, 10, 20),
                ch("h", 12, 10, 20),
                ch(".", 24, 4, 4),
                ch(".", 30, 4, 4),
                ch(".", 36, 4, 4));
        TesseractOrder.dotLeadersToExtensions(line(word));

        assertEquals("ah...", word.getValue());
    }

    @Test
    public void a_run_of_hyphens_is_kept ()
    {
        // Fewer than 2 dots
        final TextWord word = word(
                ch("a", 0, 10, 20),
                ch(HYPHEN_STRING, 12, 8, 3),
                ch(HYPHEN_STRING, 22, 8, 3),
                ch(HYPHEN_STRING, 32, 8, 3),
                ch(HYPHEN_STRING, 42, 8, 3));
        TesseractOrder.dotLeadersToExtensions(line(word));

        assertEquals("a" + HYPHEN_STRING.repeat(4), word.getValue());
    }

    //~ Font size ----------------------------------------------------------------------------------

    @Test
    public void all_words_of_a_line_take_the_median_font_size ()
    {
        // Three words of the same text: boxes 20, 30 and 60 pixels high
        final TextWord small = word("Hohen", new Rectangle(0, 0, 100, 20));
        final TextWord medium = word("Hohen", new Rectangle(120, 0, 100, 30));
        final TextWord large = word("Hohen", new Rectangle(240, 0, 100, 60));
        final int expected = medium.getHeightFontSize();
        TesseractOrder.uniformFontSize(line(small, medium, large));

        assertEquals(expected, small.getFontInfo().pointSize);
        assertEquals(expected, medium.getFontInfo().pointSize);
        assertEquals(expected, large.getFontInfo().pointSize);
    }

    @Test
    public void a_one_letter_word_does_not_vote_for_the_font_size ()
    {
        final TextWord word = word("Hohen", new Rectangle(0, 0, 100, 30));
        final TextWord letter = word("o", new Rectangle(120, 0, 20, 90));
        final int expected = word.getHeightFontSize();
        TesseractOrder.uniformFontSize(line(word, letter));

        assertEquals(expected, word.getFontInfo().pointSize);
        assertEquals(expected, letter.getFontInfo().pointSize);
    }

    //~ Helpers ------------------------------------------------------------------------------------

    private static FontInfo font ()
    {
        return new FontInfo(false, false, 20, "Serif");
    }

    private static TextChar ch (String value,
                                int x,
                                int width,
                                int height)
    {
        return new TextChar(new Rectangle(x, 20 - height, width, height), value);
    }

    private static TextLine line (TextWord... words)
    {
        return new TextLine(null, new ArrayList<>(Arrays.asList(words)));
    }

    private static TextWord word (String value,
                                  double confidence)
    {
        return new TextWord(
                null,
                new Rectangle(0, 0, 40, 20),
                value,
                new Line2D.Double(0, 20, 40, 20),
                confidence,
                font(),
                null);
    }

    private static TextWord word (String value,
                                  Rectangle bounds)
    {
        return new TextWord(
                null,
                bounds,
                value,
                new Line2D.Double(
                        bounds.x,
                        bounds.y + bounds.height,
                        bounds.x + bounds.width,
                        bounds.y + bounds.height),
                1.0,
                font(),
                null);
    }

    private static TextWord word (TextChar... chars)
    {
        final List<TextChar> list = new ArrayList<>(Arrays.asList(chars));
        final StringBuilder sb = new StringBuilder();
        list.forEach(c -> sb.append(c.getValue()));

        final Rectangle box = TextChar.boundsOf(list);

        return new TextWord(
                null,
                new Line2D.Double(box.x, 20, box.x + box.width, 20),
                sb.toString(),
                font(),
                1.0,
                list,
                null);
    }
}
