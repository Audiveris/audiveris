// SPDX-License-Identifier: AGPL-3.0-or-later
package org.audiveris.omr.sig.inter;

import org.audiveris.omr.glyph.Shape;
import org.audiveris.omr.run.RunTable;
import org.audiveris.omr.sheet.Book;
import org.audiveris.omr.sheet.Part;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.sheet.SheetStub;
import org.audiveris.omr.sheet.Staff;
import org.audiveris.omr.sheet.SystemInfo;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.relation.SlurHeadRelation;
import org.audiveris.omr.util.HorizontalSide;
import static org.audiveris.omr.util.HorizontalSide.LEFT;
import static org.audiveris.omr.util.HorizontalSide.RIGHT;

import org.junit.Test;

import java.awt.Rectangle;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Point2D;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A slur cut by a page break between two pieces which have no head of their own.
 */
public class SlurChainAcrossPagesTest
{
    /** A system with one part of one staff. */
    private static final class Page
    {
        final SIGraph sig;

        /** A staff without lines, on which every point is at pitch 0. */
        final Staff staff = new Staff()
        {
            @Override
            public double pitchPositionOf (Point2D pt)
            {
                return 0;
            }
        };

        Page ()
        {
            var stub = new SheetStub(Book.createBook(Path.of("slur-chain.omr")), 1);
            var system = new SystemInfo(1, new Sheet(stub, (RunTable) null), List.of());
            var part = new Part(system);
            part.addStaff(staff);
            system.addPart(part);
            sig = system.getSig();
        }

        SlurInter slur ()
        {
            var slur = new SlurInter(true, 1.0)
            {
                @Override
                public CubicCurve2D getCurve ()
                {
                    return new CubicCurve2D.Double(0, 0, 10, -5, 20, -5, 30, 0);
                }
            };
            sig.addVertex(slur);

            return slur;
        }

        void head (SlurInter slur,
                   HorizontalSide side)
        {
            var head = new HeadInter(
                    new Rectangle(100, 100, 12, 10),
                    Shape.NOTEHEAD_BLACK,
                    1.0,
                    staff,
                    0.0);
            sig.addVertex(head);
            sig.addEdge(slur, head, new SlurHeadRelation(side));
        }
    }

    @Test
    public void piecesWithNoHeadArePairedThroughTheirChain ()
    {
        var before = new Page();
        var start = before.slur();
        before.head(start, LEFT);
        var beforeBreak = before.slur();
        start.setExtension(RIGHT, beforeBreak);
        beforeBreak.setExtension(LEFT, start);

        var after = new Page();
        var afterBreak = after.slur();
        var stop = after.slur();
        after.head(stop, RIGHT);
        afterBreak.setExtension(RIGHT, stop);
        stop.setExtension(LEFT, afterBreak);

        // Recognition looks at the two pieces alone
        assertFalse(afterBreak.canExtend(beforeBreak));

        // Export looks along the chains
        assertTrue(afterBreak.canExtend(beforeBreak, true));
    }
}
