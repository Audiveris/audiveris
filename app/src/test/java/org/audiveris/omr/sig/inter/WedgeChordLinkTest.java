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
import org.audiveris.omr.sig.relation.ChordWedgeRelation;
import org.audiveris.omr.sig.relation.Link;
import org.audiveris.omr.sig.relation.Relations;
import org.audiveris.omr.util.HorizontalSide;
import static org.audiveris.omr.util.HorizontalSide.LEFT;
import static org.audiveris.omr.util.HorizontalSide.RIGHT;
import org.junit.Test;

import java.awt.Rectangle;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

public class WedgeChordLinkTest
{
    private final SIGraph sig;
    private final HeadChordInter chord = new HeadChordInter(1.0);
    private final WedgeInter wedge = new WedgeInter((Glyph) null, Shape.CRESCENDO, 1.0);

    public WedgeChordLinkTest ()
    {
        var stub = new SheetStub(Book.createBook(Path.of("wedge-chord-link.omr")), 1);
        var sheet = new Sheet(stub, (RunTable) null);
        sig = new SystemInfo(1, sheet, List.of()).getSig();
        chord.setBounds(new Rectangle(100, 90, 10, 40));
        wedge.setBounds(new Rectangle(100, 150, 60, 10));
        sig.addVertex(chord);
        sig.addVertex(wedge);
    }

    private Link link (HorizontalSide side)
    {
        return new Link(chord, new ChordWedgeRelation(side), false);
    }

    @Test
    public void bothSidesCanBeLinkedToOneChord ()
    {
        link(LEFT).applyTo(wedge);
        link(RIGHT).applyTo(wedge);
        assertSame(chord, wedge.getChord(LEFT));
        assertSame(chord, wedge.getChord(RIGHT));

        // The same side is not linked twice
        link(RIGHT).applyTo(wedge);
        assertEquals(2, sig.getRelations(wedge, ChordWedgeRelation.class).size());
    }

    @Test
    public void secondManualLinkTakesTheOtherSide ()
    {
        sig.addEdge(chord, wedge, new ChordWedgeRelation());
        assertSame(chord, wedge.getChord(LEFT));
        assertTrue(Relations.suggestedRelationsBetween(chord, wedge)
                .contains(ChordWedgeRelation.class));

        sig.addEdge(chord, wedge, new ChordWedgeRelation());
        assertSame(chord, wedge.getChord(RIGHT));
        assertFalse(Relations.suggestedRelationsBetween(chord, wedge)
                .contains(ChordWedgeRelation.class));
    }

    @Test
    public void onlyTheObsoleteSideIsUnlinked ()
    {
        sig.addEdge(chord, wedge, new ChordWedgeRelation(LEFT));
        sig.addEdge(chord, wedge, new ChordWedgeRelation(RIGHT));

        var unlinks = wedge.searchUnlinks(null, List.of(link(LEFT)));
        assertEquals(1, unlinks.size());
        assertSame(wedge.getChordRelation(RIGHT), unlinks.iterator().next().relation);
    }

    @Test
    public void chordIsNotLimitedToOneWedge ()
    {
        // Otherwise, InterController removes the link of the chord to its other wedge
        assertFalse(new ChordWedgeRelation().isSingleTarget());
    }
}
