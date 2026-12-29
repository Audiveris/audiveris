package org.audiveris.omr.sig.inter;

import org.audiveris.omr.glyph.Shape;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.relation.ChordGraceRelation;
import org.audiveris.omr.sig.relation.Containment;
import org.audiveris.omr.sig.relation.Relation;
import org.audiveris.omr.sig.relation.SlurHeadRelation;
import org.audiveris.omr.util.HorizontalSide;

import org.jgrapht.Graph;
import org.jgrapht.graph.GraphDelegator;
import org.junit.Assert;
import org.junit.Test;

import java.awt.Rectangle;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;

/**
 * Class <code>HeadChordInterTest</code> checks how a chord finds its grace chords.
 */
public class HeadChordInterTest
{
    private SIGraph sig;

    /** A grace chord linked after a chord doesn't also belong to the chord it is slurred to. */
    @Test
    public void testLinkedGraceIsNotTakenViaSlur ()
        throws Exception
    {
        final Constructor<SIGraph> constructor = SIGraph.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        sig = constructor.newInstance();

        final HeadChordInter first = new HeadChordInter(1.0);
        final SmallChordInter grace = new SmallChordInter(1.0);
        final HeadChordInter second = new HeadChordInter(1.0);
        head(first, Shape.NOTEHEAD_BLACK, 0);
        final HeadInter graceHead = head(grace, Shape.NOTEHEAD_BLACK_SMALL, 100);
        final HeadInter secondHead = head(second, Shape.NOTEHEAD_BLACK, 200);

        // Slur from the grace head to the second chord
        final SlurInter slur = new SlurInter(true, 1.0);
        add(slur);
        sig.addEdge(slur, graceHead, new SlurHeadRelation(HorizontalSide.LEFT));
        sig.addEdge(slur, secondHead, new SlurHeadRelation(HorizontalSide.RIGHT));

        Assert.assertSame(grace, second.getGraceChord(HorizontalSide.LEFT));

        // Direct link of the grace chord after the first chord
        sig.addEdge(first, grace, new ChordGraceRelation());

        Assert.assertSame(grace, first.getGraceChord(HorizontalSide.RIGHT));
        Assert.assertNull(second.getGraceChord(HorizontalSide.LEFT));
    }

    /** Add an inter without the sheet-wide index which SIGraph.addVertex() requires. */
    @SuppressWarnings("unchecked")
    private void add (Inter inter)
        throws Exception
    {
        final Field delegate = GraphDelegator.class.getDeclaredField("delegate");
        delegate.setAccessible(true);
        ((Graph<Inter, Relation>) delegate.get(sig)).addVertex(inter);
        inter.setSig(sig);
    }

    private HeadInter head (AbstractChordInter chord,
                            Shape shape,
                            int x)
        throws Exception
    {
        final HeadInter head = new HeadInter(new Rectangle(x, 0, 10, 10), shape, 1.0, null, null);
        add(chord);
        add(head);
        sig.addEdge(chord, head, new Containment());
        chord.setBounds(new Rectangle(x, 0, 10, 10));

        return head;
    }
}
