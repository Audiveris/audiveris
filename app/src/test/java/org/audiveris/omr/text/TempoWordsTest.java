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
    public void testOtherTexts ()
    {
        assertNull(TempoWords.getTempo("dolce"));
        assertNull(TempoWords.getTempo("un poco allegro"));
        assertNull(TempoWords.getTempo("Allegrissimo"));
        assertNull(TempoWords.getTempo(""));
    }
}
