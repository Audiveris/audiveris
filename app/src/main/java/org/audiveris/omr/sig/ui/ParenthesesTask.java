//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                 P a r e n t h e s e s T a s k                                  //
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
package org.audiveris.omr.sig.ui;

import org.audiveris.omr.sig.inter.DynamicsInter;

/**
 * Class <code>ParenthesesTask</code> toggles the parentheses around a dynamics.
 */
public class ParenthesesTask
        extends InterTask
{
    //~ Constructors -------------------------------------------------------------------------------

    /**
     * Creates a new <code>ParenthesesTask</code> object.
     *
     * @param dynamics the dynamics to be modified
     */
    public ParenthesesTask (DynamicsInter dynamics)
    {
        super(dynamics.getSig(), dynamics, null, null, "parentheses");
    }

    //~ Methods ------------------------------------------------------------------------------------

    @Override
    public DynamicsInter getInter ()
    {
        return (DynamicsInter) inter;
    }

    @Override
    public void performDo ()
    {
        final DynamicsInter dynamics = getInter();
        dynamics.setParentheses(!dynamics.hasParentheses());

        sheet.getInterIndex().publish(dynamics);
    }

    @Override
    public void performUndo ()
    {
        performDo(); // Since it's just a toggle
    }
}
