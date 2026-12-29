// SPDX-License-Identifier: AGPL-3.0-or-later
package org.audiveris.omr.sig.inter;

import org.audiveris.omr.glyph.Shape;
import org.audiveris.omr.math.Rational;
import org.audiveris.omr.run.RunTable;
import org.audiveris.omr.sheet.Book;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.sheet.SheetStub;
import org.audiveris.omr.sheet.Staff;
import org.audiveris.omr.sheet.StaffLine;
import org.audiveris.omr.sheet.SystemInfo;
import org.audiveris.omr.sheet.grid.LineInfo;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.relation.FlagStemRelation;
import org.junit.Test;

import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class FlagAttachmentTest
{
    private final SIGraph sig;
    private final Staff staff;

    public FlagAttachmentTest ()
    {
        var stub = new SheetStub(Book.createBook(Path.of("flag-attachment.omr")), 1);
        var sheet = new Sheet(stub, (RunTable) null);
        List<LineInfo> lines = new ArrayList<>();
        for (int y = 100; y <= 140; y += 10) {
            lines.add(new StaffLine(List.of(new Point2D.Double(0, y), new Point2D.Double(300, y)), 1));
        }
        staff = new Staff(1, 0, 300, 10, lines);
        staff.setArea(new Area(new Rectangle(0, 0, 300, 240)));
        sig = new SystemInfo(1, sheet, List.of(staff)).getSig();
    }

    private HeadChordInter noteAt (int x, boolean down)
    {
        var chord = new HeadChordInter(1.0);
        var stem = new StemInter(null, 1.0);
        stem.setBounds(new Rectangle(x, down ? 120 : 90, 1, 31));
        sig.addVertex(chord);
        sig.addVertex(stem);
        chord.setStem(stem);
        var head = new HeadInter(
                new Rectangle(down ? x : x - 10, 115, 11, 10),
                Shape.NOTEHEAD_BLACK, 1.0, staff, 0.0);
        sig.addVertex(head);
        chord.addMember(head);
        return chord;
    }

    private void addFlag (HeadChordInter note, Shape shape, Integer y)
    {
        var stem = note.getStem();
        var flag = new FlagInter(null, shape, .8);
        var rel = new FlagStemRelation();
        if (y != null) {
            rel.setExtensionPoint(new Point2D.Double(stem.getCenter().x, y));
        }
        sig.addVertex(flag);
        sig.addEdge(flag, stem, rel);
    }

    @Test
    public void repeatedHypothesesShareOneAttachment ()
    {
        var chord = noteAt(20, true);
        assertEquals(0, chord.getFlagsNumber());
        for (int i = 0; i < 24; i++) {
            addFlag(chord, Shape.FLAG_1_DOWN, 150);
        }
        assertEquals(1, chord.getFlagsNumber());
        addFlag(chord, Shape.FLAG_1_DOWN, 145);
        assertEquals(2, chord.getFlagsNumber());
    }

    @Test
    public void distinctFlagsRetainTheirFullValues ()
    {
        var chord = noteAt(20, false);
        addFlag(chord, Shape.FLAG_2, 90);
        addFlag(chord, Shape.FLAG_2, 90);
        assertEquals(2, chord.getFlagsNumber());
        addFlag(chord, Shape.FLAG_1, 95);
        assertEquals(3, chord.getFlagsNumber());
    }

    @Test
    public void missingConnectionPointsDoNotMergeFlags ()
    {
        var chord = noteAt(20, false);
        addFlag(chord, Shape.FLAG_1, null);
        addFlag(chord, Shape.FLAG_1, null);
        assertEquals(2, chord.getFlagsNumber());
        assertEquals(new Rational(1, 16), chord.getDuration());
    }

    @Test
    public void repeatedSingleFlagKeepsEighthDuration ()
    {
        var chord = noteAt(20, false);
        assertEquals(new Rational(1, 4), chord.getDuration());
        addFlag(chord, Shape.FLAG_1, 90);
        assertEquals(new Rational(1, 8), chord.getDuration());
        addFlag(chord, Shape.FLAG_1, 90);
        assertEquals(new Rational(1, 8), chord.getDuration());
    }

    @Test
    public void repeatedDoubleFlagKeepsSixteenthDuration ()
    {
        var down = noteAt(80, true);
        addFlag(down, Shape.FLAG_2_DOWN, 150);
        assertEquals(new Rational(1, 16), down.getDuration());
        addFlag(down, Shape.FLAG_2_DOWN, 150);
        assertEquals(new Rational(1, 16), down.getDuration());
    }

    @Test
    public void tripleFlagKeepsThirtySecondDuration ()
    {
        var chord = noteAt(20, false);
        addFlag(chord, Shape.FLAG_3, 90);
        assertEquals(new Rational(1, 32), chord.getDuration());
    }

    @Test
    public void distinctPointsStillShortenTheNote ()
    {
        var chord = noteAt(20, false);
        addFlag(chord, Shape.FLAG_1, 90);
        addFlag(chord, Shape.FLAG_1, 95);
        assertEquals(new Rational(1, 16), chord.getDuration());
    }

    @Test
    public void distinctShapesAtOnePointRetainTheirValues ()
    {
        var chord = noteAt(20, false);
        addFlag(chord, Shape.FLAG_1, 90);
        addFlag(chord, Shape.FLAG_2, 90);
        assertEquals(new Rational(1, 32), chord.getDuration());
    }

    @Test
    public void slashedSmallFlagsSlashTheChord ()
    {
        var plain = noteAt(20, true);
        addFlag(plain, Shape.SMALL_FLAG_DOWN, 150);
        assertFalse(plain.hasSlash());

        var up = noteAt(80, false);
        addFlag(up, Shape.SMALL_FLAG_SLASH, 90);
        assertTrue(up.hasSlash());

        var down = noteAt(140, true);
        addFlag(down, Shape.SMALL_FLAG_SLASH_DOWN, 150);
        assertTrue(down.hasSlash());
    }

    @Test
    public void adjacentNotesStillFillOneBeat ()
    {
        // An eighth, a sixteenth and two thirty-second notes on alternating stems.
        var eighth = noteAt(70, true);
        var sixteenth = noteAt(120, false);
        var firstShort = noteAt(170, true);
        var secondShort = noteAt(220, false);
        for (int i = 0; i < 2; i++) {
            addFlag(eighth, Shape.FLAG_1_DOWN, 150);
            addFlag(sixteenth, Shape.FLAG_2, 90);
        }
        addFlag(firstShort, Shape.FLAG_3_DOWN, 150);
        addFlag(secondShort, Shape.FLAG_3, 90);
        assertEquals(new Rational(1, 32), firstShort.getDuration());
        assertEquals(new Rational(1, 32), secondShort.getDuration());
        assertEquals(
                Rational.QUARTER,
                eighth.getDuration().plus(sixteenth.getDuration())
                        .plus(firstShort.getDuration()).plus(secondShort.getDuration()));
    }
}
