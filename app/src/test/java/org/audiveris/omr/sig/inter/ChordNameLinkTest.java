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
import org.audiveris.omr.text.FontInfo;
import org.junit.Test;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class ChordNameLinkTest
{
    /** A chord name located in no measure has no chord to be linked to (issue #1044). */
    @Test
    public void testNoMeasureStack ()
    {
        var stub = new SheetStub(Book.createBook(Path.of("chord-name-link.omr")), 1);
        var sheet = new Sheet(stub, (RunTable) null);
        List<LineInfo> lines = new ArrayList<>();
        for (int y = 100; y <= 140; y += 10) {
            lines.add(new StaffLine(List.of(new Point2D.Double(0, y), new Point2D.Double(300, y)), 1));
        }
        var staff = new Staff(1, 0, 300, 10, lines);
        staff.setArea(new Area(new Rectangle(0, 0, 300, 240)));
        var system = new SystemInfo(1, sheet, List.of(staff));

        var word = new WordInter(
                null,
                new Rectangle(50, 60, 20, 12),
                Shape.TEXT,
                1.0,
                "Ab",
                FontInfo.createDefault(12),
                new Point(50, 72));
        var chordName = new ChordNameInter(word);

        assertNull(system.getStackAt(chordName.getCenter()));
        assertNull(chordName.lookupLink(system));
        assertTrue(chordName.searchLinks(system).isEmpty());
    }
}
