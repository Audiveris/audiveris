//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                    T e m p o W o r d s T e s t                                 //
//                                                                                                //
//------------------------------------------------------------------------------------------------//
package org.audiveris.omr.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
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
    public void testOtherTexts ()
    {
        assertNull(TempoWords.getTempo("dolce"));
        assertNull(TempoWords.getTempo("un poco allegro"));
        assertNull(TempoWords.getTempo("Allegrissimo"));
        assertNull(TempoWords.getTempo(""));
    }
}
