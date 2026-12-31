// SPDX-License-Identifier: AGPL-3.0-or-later
package org.audiveris.omr.sig.inter;

import org.audiveris.omr.glyph.Glyph;
import org.audiveris.omr.glyph.Shape;
import org.audiveris.omr.run.RunTable;
import org.audiveris.omr.sheet.Book;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.sheet.SheetStub;
import org.audiveris.omr.sheet.SystemInfo;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.relation.HeadFingeringRelation;
import org.junit.Test;

import java.awt.Rectangle;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;

public class HeadFingeringsTest
{
    private final SIGraph sig;
    private final HeadInter head = new HeadInter(
            new Rectangle(94, 145, 12, 10),
            Shape.NOTEHEAD_BLACK,
            1.0,
            null,
            0.0);

    public HeadFingeringsTest ()
    {
        var stub = new SheetStub(Book.createBook(Path.of("head-fingerings.omr")), 1);
        var sheet = new Sheet(stub, (RunTable) null);
        sig = new SystemInfo(1, sheet, List.of()).getSig();
        sig.addVertex(head);
    }

    /** Link to the head a digit of 8 x 12 pixels, centered at the provided point. */
    private FingeringInter add (Shape shape,
                                int x,
                                int y)
    {
        var fingering = new FingeringInter((Glyph) null, shape, 1.0);
        fingering.setBounds(new Rectangle(x - 4, y - 6, 8, 12));
        sig.addVertex(fingering);
        sig.addEdge(head, fingering, new HeadFingeringRelation());

        return fingering;
    }

    @Test
    public void stackedDigitsAreReportedFromBottomToTop ()
    {
        var top = add(Shape.DIGIT_4, 100, 86);
        var bottom = add(Shape.DIGIT_1, 100, 114);
        var middle = add(Shape.DIGIT_2, 100, 100);
        assertEquals(List.of(bottom, middle, top), head.getFingerings());
    }

    @Test
    public void digitsStackedWithAnOffsetAreReportedFromBottomToTop ()
    {
        var top = add(Shape.DIGIT_4, 100, 100);
        var bottom = add(Shape.DIGIT_1, 115, 113);
        assertEquals(List.of(bottom, top), head.getFingerings());
    }

    @Test
    public void digitsSideBySideAreReportedFromLeftToRight ()
    {
        var right = add(Shape.DIGIT_3, 110, 103);
        var left = add(Shape.DIGIT_4, 100, 100);
        assertEquals(List.of(left, right), head.getFingerings());

        var last = add(Shape.DIGIT_2, 120, 98);
        assertEquals(List.of(left, right, last), head.getFingerings());
    }
}
