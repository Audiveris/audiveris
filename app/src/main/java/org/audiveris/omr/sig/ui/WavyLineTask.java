//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                    W a v y L i n e T a s k                                     //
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

import org.audiveris.omr.sig.inter.AbstractChordInter;
import org.audiveris.omr.sig.inter.OrnamentInter;

/**
 * Class <code>WavyLineTask</code> sets or unsets the wavy line of a trill sign.
 */
public class WavyLineTask
        extends InterTask
{
    //~ Instance fields ----------------------------------------------------------------------------

    private final boolean oldWavyLine;

    private final boolean newWavyLine;

    private final AbstractChordInter newEnd;

    /** Previous end, perhaps removed, since its removal can be undone after this task. */
    private AbstractChordInter oldEnd;

    //~ Constructors -------------------------------------------------------------------------------

    /**
     * Creates a new <code>WavyLineTask</code> object.
     *
     * @param ornament the trill sign to be modified
     * @param wavyLine true for a wavy line
     * @param end      the last chord under the line, or null for the last tied chord
     */
    public WavyLineTask (OrnamentInter ornament,
                         boolean wavyLine,
                         AbstractChordInter end)
    {
        super(ornament.getSig(), ornament, null, null, "wavy-line");
        oldWavyLine = ornament.hasWavyLine();
        newWavyLine = wavyLine;
        newEnd = end;
    }

    //~ Methods ------------------------------------------------------------------------------------

    @Override
    public OrnamentInter getInter ()
    {
        return (OrnamentInter) inter;
    }

    @Override
    public void performDo ()
    {
        oldEnd = getInter().setWavyLine(newWavyLine, newEnd);

        sheet.getInterIndex().publish(getInter());
    }

    @Override
    public void performUndo ()
    {
        getInter().setWavyLine(oldWavyLine, oldEnd);

        sheet.getInterIndex().publish(getInter());
    }
}
