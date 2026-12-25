// SPDX-License-Identifier: AGPL-3.0-or-later
package org.audiveris.omr.sig.inter;

import org.audiveris.omr.glyph.Shape;
import org.audiveris.omr.run.RunTable;
import org.audiveris.omr.sheet.Book;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.sheet.SheetStub;
import org.audiveris.omr.sheet.Staff;
import org.audiveris.omr.sheet.StaffLine;
import org.audiveris.omr.sheet.SystemInfo;
import org.audiveris.omr.sheet.grid.LineInfo;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.relation.Link;
import org.audiveris.omr.sig.relation.OctaveShiftChordRelation;
import static org.audiveris.omr.util.HorizontalSide.LEFT;
import static org.audiveris.omr.util.HorizontalSide.RIGHT;
import org.junit.Test;

import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;

public class OctaveShiftLinkTest
{
    private final SystemInfo system;

    private final SIGraph sig;

    private final Staff staff;

    public OctaveShiftLinkTest ()
    {
        var stub = new SheetStub(Book.createBook(Path.of("octave-shift-link.omr")), 1);
        var sheet = new Sheet(stub, (RunTable) null);
        List<LineInfo> lines = new ArrayList<>();
        for (int y = 100; y <= 140; y += 10) {
            lines.add(new StaffLine(List.of(new Point2D.Double(0, y), new Point2D.Double(300, y)), 1));
        }
        staff = new Staff(1, 0, 300, 10, lines);
        staff.setArea(new Area(new Rectangle(0, 0, 300, 240)));
        system = new SystemInfo(1, sheet, List.of(staff));
        sig = system.getSig();
    }

    private HeadChordInter chordAt (int x)
    {
        var chord = new HeadChordInter(1.0);
        sig.addVertex(chord);
        var head = new HeadInter(new Rectangle(x - 5, 115, 11, 10), Shape.WHOLE_NOTE, 1.0, staff, 0.0);
        sig.addVertex(head);
        chord.addMember(head);
        return chord;
    }

    private OctaveShiftInter shiftOver (int x1,
                                        int x2)
    {
        var os = new OctaveShiftInter(
                Shape.OTTAVA,
                OctaveShiftInter.Kind.BASSA,
                new Line2D.Double(x1, 180, x2, 180),
                null);
        os.setStaff(staff);
        sig.addVertex(os);
        return os;
    }

    @Test
    public void shiftOnASingleChordGetsBothSides ()
    {
        var chord = chordAt(100);
        var os = shiftOver(80, 120);

        // Linking again must not add any relation
        for (int i = 0; i < 2; i++) {
            for (Link link : os.searchLinks(system)) {
                link.applyTo(os);
            }
        }

        assertSame(chord, os.getChord(LEFT));
        assertSame(chord, os.getChord(RIGHT));
        assertEquals(2, sig.getRelations(os, OctaveShiftChordRelation.class).size());
    }

    @Test
    public void sameSideLinkIsNotDuplicated ()
    {
        var chord = chordAt(100);
        var os = shiftOver(80, 120);
        sig.addEdge(os, chord, new OctaveShiftChordRelation(LEFT));

        assertFalse(new Link(chord, new OctaveShiftChordRelation(LEFT), true).applyTo(os));
        assertEquals(1, sig.getRelations(os, OctaveShiftChordRelation.class).size());
    }

    @Test
    public void extendingASingleChordShiftDropsItsOldStop ()
    {
        var first = chordAt(100);
        var second = chordAt(200);
        var os = shiftOver(80, 220);
        sig.addEdge(os, first, new OctaveShiftChordRelation(LEFT));
        sig.addEdge(os, first, new OctaveShiftChordRelation(RIGHT));

        Collection<Link> links = os.searchLinks(system);
        for (Link unlink : os.searchUnlinks(system, links)) {
            unlink.removeFrom(os);
        }
        for (Link link : links) {
            link.applyTo(os);
        }

        assertSame(first, os.getChord(LEFT));
        assertSame(second, os.getChord(RIGHT));
        assertEquals(2, sig.getRelations(os, OctaveShiftChordRelation.class).size());
    }
}
