//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                  W e d g e O f f s e t T e s t                                 //
//                                                                                                //
//------------------------------------------------------------------------------------------------//
package org.audiveris.omr.score;

import org.audiveris.omr.math.Rational;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

/**
 * A wedge event is written when a voice reaches its time, or passes it. In the latter case, the
 * direction needs an offset to stay at its own time.
 */
public class WedgeOffsetTest
{
    @Test
    public void anEventWrittenLateGetsANegativeOffset ()
    {
        // Event one eighth after the start, written before the chord found at three eighths
        assertEquals(
                new Rational(-1, 4),
                PartwiseBuilder.wedgeOffset(new Rational(1, 8), new Rational(3, 8)));
    }

    @Test
    public void anEventWrittenAtItsTimeNeedsNone ()
    {
        assertNull(PartwiseBuilder.wedgeOffset(new Rational(3, 8), new Rational(3, 8)));
        assertNull(PartwiseBuilder.wedgeOffset(null, new Rational(3, 8)));
    }
}
