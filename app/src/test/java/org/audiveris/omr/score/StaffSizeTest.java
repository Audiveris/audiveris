//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                    S t a f f S i z e T e s t                                   //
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
package org.audiveris.omr.score;

import org.audiveris.omr.sheet.Staff;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.List;

public class StaffSizeTest
{
    @Test
    public void testSmallStavesAreAveraged ()
    {
        final List<Staff> staves = List.of(
                staff(true, 13.5),
                staff(false, 25.0),
                staff(true, 13.7));

        assertEquals(BigDecimal.valueOf(54), PartwiseBuilder.staffSizeOf(staves, 25));
    }

    @Test
    public void testNoSizeWithoutSmallStaff ()
    {
        assertNull(PartwiseBuilder.staffSizeOf(List.of(staff(false, 25.0)), 25));
        assertNull(PartwiseBuilder.staffSizeOf(List.of(staff(true, 0)), 25));
    }

    private static Staff staff (boolean small,
                                double meanInterline)
    {
        return new Staff()
        {
            @Override
            public boolean isSmall ()
            {
                return small;
            }

            @Override
            public double getMeanInterline ()
            {
                return meanInterline;
            }
        };
    }
}
