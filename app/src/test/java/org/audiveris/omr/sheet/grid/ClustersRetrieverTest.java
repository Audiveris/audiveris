//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                           C l u s t e r s R e t r i e v e r T e s t                            //
//                                                                                                //
//------------------------------------------------------------------------------------------------//
// <editor-fold defaultstate="collapsed" desc="hdr">
//
//  Copyright © Audiveris 2026. All rights reserved.
//
//  This program is free software: you can redistribute it and/or modify it under the terms of the
//  GNU Affero General Public License as published by the Free Software Foundation, either version
//  3 of the License, or (at your option) any later version.
//
//  This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
//  without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
//  See the GNU Affero General Public License for more details.
//
//  You should have received a copy of the GNU Affero General Public License along with this
//  program.  If not, see <http://www.gnu.org/licenses/>.
//------------------------------------------------------------------------------------------------//
// </editor-fold>
package org.audiveris.omr.sheet.grid;

import org.audiveris.omr.lag.DynamicSection;
import org.audiveris.omr.run.Orientation;
import org.audiveris.omr.run.Run;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

import java.util.Arrays;

/**
 * Unitary tests for class <code>ClustersRetriever</code>.
 */
public class ClustersRetrieverTest
{
    private static final int INTERLINE = 20;

    /**
     * A filament that absorbs another one while its own combs are being browsed
     * receives the combs of the absorbed filament.
     * This used to throw a ConcurrentModificationException.
     */
    @Test
    public void filament_can_grow_while_its_combs_are_browsed ()
    {
        final StaffFilament pivot = filament(0);
        final StaffFilament merged = filament(20); // Already part of pivot
        final StaffFilament below = filament(40);
        final StaffFilament other = filament(60);
        final StaffFilament last = filament(80);
        pivot.include(merged);

        // Column 1: pivot, with its merged part one line below
        comb(1, pivot, merged);

        // Column 2: pivot, with a different filament one line below
        comb(2, pivot, below);

        // Column 3: one more comb for pivot, to be browsed after the merge
        comb(3, pivot, last);

        // Column 4: a comb known only to 'below', which pivot receives when absorbing it
        comb(4, below, other);

        ClustersRetriever.connectThroughCombs(Arrays.asList(pivot));

        assertSame("below is merged into pivot", pivot, below.getAncestor());
        assertTrue("pivot received the comb of below", pivot.getCombs().containsKey(4));
    }

    /** A filament made of one horizontal run, at the provided ordinate. */
    private static StaffFilament filament (int y)
    {
        final DynamicSection section = new DynamicSection(Orientation.HORIZONTAL);
        section.setFirstPos(y);
        section.append(new Run(0, 100));

        final StaffFilament fil = new StaffFilament(INTERLINE);
        fil.addSection(section);

        return fil;
    }

    private static FilamentComb comb (int col,
                                      StaffFilament... filaments)
    {
        final FilamentComb comb = new FilamentComb(col);
        double y = 0;

        for (StaffFilament fil : filaments) {
            comb.append(fil, y);
            y += INTERLINE;
        }

        return comb;
    }
}
