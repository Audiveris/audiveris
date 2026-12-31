//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                               S e l f T i e d C h o r d T e s t                                //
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
import org.audiveris.omr.math.Rational;
import org.audiveris.omr.run.RunTable;
import org.audiveris.omr.sheet.Book;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.sheet.SheetStub;
import org.audiveris.omr.sheet.SystemInfo;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.relation.SlurHeadRelation;
import static org.audiveris.omr.util.HorizontalSide.LEFT;
import static org.audiveris.omr.util.HorizontalSide.RIGHT;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

import java.awt.Rectangle;
import java.nio.file.Path;
import java.util.List;

/**
 * A chord whose tie is linked on both sides to one of its own heads.
 */
public class SelfTiedChordTest
{
    private final SIGraph sig = newSig();

    @Test
    public void aChordIsNotTiedToItself ()
    {
        final HeadChordInter chord = chord();
        final HeadInter head = head(chord, 100);
        tie(head, head);

        assertTrue(chord.getFollowingTiedChords().isEmpty());

        // Used to never return
        chord.setAndPushTime(Rational.ZERO);
    }

    @Test
    public void aTieToAnotherChordIsKept ()
    {
        final HeadChordInter first = chord();
        final HeadChordInter second = chord();
        tie(head(first, 100), head(second, 200));

        assertEquals(List.of(second), first.getFollowingTiedChords());
    }

    private static SIGraph newSig ()
    {
        var stub = new SheetStub(Book.createBook(Path.of("self-tied-chord.omr")), 1);
        var sheet = new Sheet(stub, (RunTable) null);

        return new SystemInfo(1, sheet, List.of()).getSig();
    }

    private HeadChordInter chord ()
    {
        final HeadChordInter chord = new HeadChordInter(1.0);
        sig.addVertex(chord);

        return chord;
    }

    private HeadInter head (HeadChordInter chord,
                            int x)
    {
        final HeadInter head = new HeadInter(
                new Rectangle(x, 100, 12, 10),
                Shape.NOTEHEAD_BLACK,
                1.0,
                null,
                0.0);
        sig.addVertex(head);
        chord.addMember(head);

        return head;
    }

    private void tie (HeadInter left,
                      HeadInter right)
    {
        final SlurInter slur = new SlurInter(true, 1.0);
        sig.addVertex(slur);
        sig.addEdge(slur, left, new SlurHeadRelation(LEFT));
        sig.addEdge(slur, right, new SlurHeadRelation(RIGHT));
        slur.setTie(true);
    }
}
