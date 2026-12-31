//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                            H e a d T i e A l t e r a t i o n T e s t                           //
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
package org.audiveris.omr.sig.inter;

import org.audiveris.omr.glyph.Shape;
import org.audiveris.omr.run.RunTable;
import org.audiveris.omr.sheet.Book;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.sheet.SheetStub;
import org.audiveris.omr.sheet.Staff;
import org.audiveris.omr.sheet.SystemInfo;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.relation.AlterHeadRelation;
import org.audiveris.omr.sig.relation.SlurHeadRelation;
import static org.audiveris.omr.util.HorizontalSide.LEFT;
import static org.audiveris.omr.util.HorizontalSide.RIGHT;

import org.junit.Test;

import java.awt.Rectangle;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.Assert.assertEquals;

/**
 * Alteration of a note which is tied from the preceding page.
 */
public class HeadTieAlterationTest
{
    private final SIGraph previousPage = newSig();

    private final SIGraph page = newSig();

    private static SIGraph newSig ()
    {
        var stub = new SheetStub(Book.createBook(Path.of("head-tie-alteration.omr")), 1);
        var sheet = new Sheet(stub, (RunTable) null);

        return new SystemInfo(1, sheet, List.of()).getSig();
    }

    /** A head with no other note in its measure. */
    private static HeadInter head (SIGraph sig)
    {
        HeadInter head = new HeadInter(
                new Rectangle(100, 100, 12, 10),
                Shape.NOTEHEAD_BLACK,
                1.0,
                null,
                0.0)
        {
            @Override
            public AlterInter getMeasureAccidental ()
            {
                return getAccidental();
            }
        };
        sig.addVertex(head);

        return head;
    }

    private static void sharpen (SIGraph sig,
                                 HeadInter head)
    {
        var sharp = new AlterInter(null, Shape.SHARP, 1.0, (Staff) null, 0.0, 0.0);
        sig.addVertex(sharp);
        sig.addEdge(sharp, head, new AlterHeadRelation());
    }

    private static SlurInter tie (SIGraph sig,
                                  HeadInter left,
                                  HeadInter right)
    {
        var slur = new SlurInter(true, 1.0);
        sig.addVertex(slur);

        if (left != null) {
            sig.addEdge(slur, left, new SlurHeadRelation(LEFT));
        }

        if (right != null) {
            sig.addEdge(slur, right, new SlurHeadRelation(RIGHT));
        }

        slur.setTie(true);

        return slur;
    }

    @Test
    public void sharpIsKeptAcrossAPageBreak ()
    {
        var start = head(previousPage);
        sharpen(previousPage, start);
        var first = tie(previousPage, start, null);

        var stop = head(page);
        var second = tie(page, null, stop);
        Function<SlurInter, SlurInter> links = Map.of(second, first)::get;

        assertEquals(1, stop.getAlteration(null, true, links, head -> null));

        // Tied once more, within the new page
        var next = head(page);
        tie(page, stop, next);
        assertEquals(1, next.getAlteration(null, true, links, head -> null));
    }

    @Test
    public void theAlterationFoundAtTheStartIsKeptAcrossAKeyChange ()
    {
        // The start note got its sharp from a key signature, which the new page no longer has
        var start = head(previousPage);
        var first = tie(previousPage, start, null);

        var stop = head(page);
        var second = tie(page, null, stop);

        assertEquals(
                1,
                stop.getAlteration(null, true, Map.of(second, first)::get, Map.of(start, 1)::get));
    }

    @Test
    public void withoutALinkTheNoteIsUnchanged ()
    {
        var stop = head(page);
        tie(page, null, stop);

        assertEquals(0, stop.getAlteration(null, true, slur -> null, head -> null));
    }

    @Test
    public void aLocalAccidentalStillWins ()
    {
        var start = head(previousPage);
        sharpen(previousPage, start);
        var first = tie(previousPage, start, null);

        var stop = head(page);
        var second = tie(page, null, stop);
        var natural = new AlterInter(null, Shape.NATURAL, 1.0, (Staff) null, 0.0, 0.0);
        page.addVertex(natural);
        page.addEdge(natural, stop, new AlterHeadRelation());

        assertEquals(0, stop.getAlteration(null, true, Map.of(second, first)::get, head -> null));
    }
}
