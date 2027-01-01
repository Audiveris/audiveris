//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                    T e m p o W o r d s T e s t                                 //
//                                                                                                //
//------------------------------------------------------------------------------------------------//
package org.audiveris.omr.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

/**
 * Unit test for <code>TempoWords</code>.
 */
public class TempoWordsTest
{
    @Test
    public void testLeadingWord ()
    {
        assertEquals(Integer.valueOf(144), TempoWords.getTempo("Allegro con brio"));
        assertEquals(Integer.valueOf(172), TempoWords.getTempo("Vivace."));
        assertEquals(Integer.valueOf(71), TempoWords.getTempo("ADAGIO"));
    }

    @Test
    public void testLaterWord ()
    {
        assertEquals(Integer.valueOf(172), TempoWords.getTempo("Leggiero e Vivace."));
        assertEquals(Integer.valueOf(144), TempoWords.getTempo("Molto allegro"));
        assertEquals(Integer.valueOf(144), TempoWords.getTempo("Allegro ed agitato"));
        assertNull(TempoWords.getTempo("dolce e legato"));
    }

    @Test
    public void testFirstTempo ()
    {
        assertTrue(TempoWords.isFirstTempo("Tempo I."));
        assertTrue(TempoWords.isFirstTempo("Tempo 1º"));
        assertTrue(TempoWords.isFirstTempo("tempo primo"));
        assertFalse(TempoWords.isFirstTempo("Tempo II"));
        assertFalse(TempoWords.isFirstTempo("a tempo"));
        assertFalse(TempoWords.isFirstTempo("Tempo di Menuetto"));
    }

    @Test
    public void testPairsAndOtherLanguages ()
    {
        assertEquals(Integer.valueOf(128), TempoWords.getTempo("Allegro moderato."));
        assertEquals(Integer.valueOf(103), TempoWords.getTempo("Andante moderato"));
        assertEquals(Integer.valueOf(144), TempoWords.getTempo("Allegro ma non troppo"));
        assertEquals(Integer.valueOf(144), TempoWords.getTempo("un poco allegro"));
        assertEquals(Integer.valueOf(114), TempoWords.getTempo("Mäßig"));
        assertEquals(Integer.valueOf(114), TempoWords.getTempo("Modéré"));
        assertEquals(Integer.valueOf(178), TempoWords.getTempo("Allegrissimo"));
    }

    @Test
    public void testMood ()
    {
        assertEquals(Integer.valueOf(80), TempoWords.getMoodTempo("Tranquillo."));
        assertEquals(Integer.valueOf(120), TempoWords.getMoodTempo("Poco animato."));
        assertEquals(Integer.valueOf(108), TempoWords.getMoodTempo("Con moto"));
        assertNull(TempoWords.getMoodTempo("cantabile"));
        assertNull(TempoWords.getMoodTempo("Dolce"));
        assertNull(TempoWords.getMoodTempo("Più animato"));
        assertNull(TempoWords.getMoodTempo("Poco a poco animato"));
    }

    @Test
    public void testRelative ()
    {
        assertEquals(Double.valueOf(0.85), TempoWords.getTempoRatio("Meno mosso"));
        assertEquals(Double.valueOf(0.85), TempoWords.getTempoRatio("Poco meno Allegro"));
        assertEquals(Double.valueOf(1.15), TempoWords.getTempoRatio("più mosso"));
        assertEquals(Double.valueOf(0.85), TempoWords.getTempoRatio("Più lento"));
        assertNull(TempoWords.getTempoRatio("più f"));
        assertNull(TempoWords.getTempoRatio("sempre più mosso"));
        assertTrue(TempoWords.isATempo("a Tempo."));
        assertTrue(TempoWords.isATempo("poco rit. a tempo"));
        assertFalse(TempoWords.isATempo("a tempo di Menuetto"));
        assertFalse(TempoWords.isATempo("sempre in tempo"));
    }

    @Test
    public void testOtherTexts ()
    {
        assertNull(TempoWords.getTempo("dolce"));
        assertNull(TempoWords.getTempo("più allegro"));
        assertNull(TempoWords.getTempo("meno presto"));
        assertNull(TempoWords.getTempo("rit. lento"));
        assertNull(TempoWords.getTempo(""));
    }
}
