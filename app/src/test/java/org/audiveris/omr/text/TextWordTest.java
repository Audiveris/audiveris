//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                    T e x t W o r d T e s t                                     //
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

import java.awt.Rectangle;
import java.awt.geom.Line2D;
import java.util.ArrayList;
import java.util.List;

/**
 * Unitary tests for class <code>TextWord</code>.
 */
public class TextWordTest
{
    @Test
    public void lone_J_is_a_slur ()
    {
        assertEquals("slur-like-word-value", word("J").checkValidity(null));
    }

    @Test
    public void J_before_text_is_a_slur ()
    {
        assertEquals("slur-like-word-value", word("J").checkValidity(word("Allegro")));
    }

    @Test
    public void J_before_equal_sign_is_a_metronome_note ()
    {
        assertNull(word("J").checkValidity(word("=121")));
        assertNull(word("J").checkValidity(word("=")));
    }

    @Test
    public void J_before_colon_is_a_metronome_note ()
    {
        assertNull(word("J").checkValidity(word(":160")));
    }

    @Test
    public void a_font_size_set_as_such_is_not_fitted_again ()
    {
        final TextWord w = sized("Allegro");
        w.setFontSize(33);
        w.adjustFont();

        assertEquals(33, w.getFontInfo().pointSize);
    }

    @Test
    public void a_font_size_set_as_such_is_kept_by_a_copy ()
    {
        final TextWord w = sized("Allegro");
        w.setFontSize(33);

        assertEquals(33, w.copy().getFontInfo().pointSize);
    }

    @Test
    public void a_font_size_set_as_such_is_kept_by_a_merge ()
    {
        final TextWord one = sized("Alle");
        final TextWord two = sized("gro");
        one.setFontSize(33);

        assertEquals(33, TextWord.mergeOf(one, two).getFontInfo().pointSize);
    }

    @Test
    public void height_font_size_follows_the_bounds_height ()
    {
        final TextWord low = new TextWord(null, new Rectangle(0, 0, 100, 20), "Hohen", null, 1.0, font(), null);
        final TextWord high = new TextWord(null, new Rectangle(0, 0, 100, 40), "Hohen", null, 1.0, font(), null);

        assertEquals(2.0, high.getHeightFontSize() / (double) low.getHeightFontSize(), 0.1);
    }

    private static FontInfo font ()
    {
        return new FontInfo(false, false, 20, "Serif");
    }

    /** A word with its chars, each 10 pixels wide, so that it can be copied or merged. */
    private static TextWord sized (String value)
    {
        final List<TextChar> chars = new ArrayList<>();

        for (int i = 0; i < value.length(); i++) {
            chars.add(new TextChar(new Rectangle(10 * i, 0, 10, 20), value.substring(i, i + 1)));
        }

        return new TextWord(
                null,
                new Line2D.Double(0, 20, 10 * value.length(), 20),
                value,
                font(),
                1.0,
                chars,
                null);
    }

    private static TextWord word (String value)
    {
        return new TextWord(null, new Rectangle(0, 0, 10, 10), value, null, 1.0, null, null);
    }
}
