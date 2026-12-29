//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                  B a s i c T i m e C o l u m n                                 //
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
package org.audiveris.omr.sheet.time;

import org.audiveris.omr.sheet.Staff;
import org.audiveris.omr.sheet.rhythm.MeasureStack;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.inter.Inter;
import org.audiveris.omr.sig.relation.TimeTimeRelation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Class <code>BasycTimeColumn</code> handles a column of time signatures outside system header.
 * <p>
 * As opposed to {@link HeaderTimeColumn}, it expects the time signature candidates to have already
 * been detected.
 *
 * @author Hervé Bitteur
 */
public class BasicTimeColumn
        extends TimeColumn
{
    //~ Instance fields ----------------------------------------------------------------------------

    /** The measure stack for which a column of times is checked. */
    final MeasureStack stack;

    /** Relevant time symbols found in stack. */
    final Set<Inter> timeSet;

    //~ Constructors -------------------------------------------------------------------------------

    /**
     * Creates a new <code>BasicTimeColumn</code> object.
     *
     * @param stack   stack to be worked upon
     * @param timeSet set of time symbols found in stack
     */
    public BasicTimeColumn (MeasureStack stack,
                            Set<Inter> timeSet)
    {
        super(stack.getSystem());
        this.stack = stack;
        this.timeSet = new LinkedHashSet<>(timeSet);
    }

    //~ Methods ------------------------------------------------------------------------------------

    //-----------------//
    // allocateBuilder //
    //-----------------//
    @Override
    protected TimeBuilder allocateBuilder (Staff staff)
    {
        return new BasicTimeBuilder(staff, this);
    }

    //---------//
    // cleanup //
    //---------//
    @Override
    protected void cleanup ()
    {
        for (Inter inter : timeSet) {
            inter.remove();
        }
    }

    //----------------//
    // purgeUnaligned //
    //----------------//
    @Override
    protected void purgeUnaligned ()
    {
        // Maximum abscissa shift between de-skewed time items in column
        final int maxDxOffset = getMaxDxOffset(stack.getSystem().getSheet());

        /** A time item: whole or num or den. */
        class Item
        {
            final Inter time;

            final double xOffset;

            public Item (Inter time,
                         double xOffset)
            {
                this.time = time;
                this.xOffset = xOffset;
            }
        }

        /**
         * A rather vertical line of homogeneous time items. (all whole or all num or all den)
         */
        class Line
        {
            final List<Item> items = new ArrayList<>();

            Double meanOffset = null;

            void addItem (Item item)
            {
                items.add(item);
                meanOffset = null; // Reset cached value
            }

            double getOffset ()
            {
                if (meanOffset == null) {
                    double sum = 0;

                    for (Item item : items) {
                        sum += item.xOffset;
                    }

                    sum /= items.size();
                    meanOffset = sum;
                }

                return meanOffset;
            }
        }

        final List<Line> lines = new ArrayList<>();

        for (Staff staff : system.getStaves()) {
            if (staff.isTablature()) {
                continue;
            }

            final TimeBuilder builder = builders.get(staff);

            for (List<Inter> list : Arrays.asList(builder.wholes, builder.nums, builder.dens)) {
                for (Inter inter : list) {
                    final double xOffset = stack.getXOffset(inter.getCenter(), inter.getStaff());
                    final Item item = new Item(inter, xOffset);

                    // is there a compatible line?
                    boolean found = false;

                    for (Line line : lines) {
                        if (Math.abs(line.getOffset() - xOffset) <= maxDxOffset) {
                            line.addItem(item);
                            found = true;

                            break;
                        }
                    }

                    if (!found) {
                        // No compatible line found, create a brand new one
                        Line line = new Line();
                        line.addItem(item);
                        lines.add(line);
                    }
                }
            }
        }

        // Select a single vertical line (based on item count? or the left-most line?)
        // TODO: to be refined!
        // We could accept say 2/4 whole in one staff and 2/ num + /4 den in another staff
        Collections.sort(
                lines,
                (o1,
                 o2) -> Double.compare(o1.getOffset(), o2.getOffset()));

        final Line chosenLine = lines.get(0);
        final List<Inter> kept = new ArrayList<>();

        for (Item item : chosenLine.items) {
            kept.add(item.time);
        }

        // Purge all entities non kept
        for (Staff staff : system.getStaves()) {
            if (staff.isTablature()) {
                continue;
            }

            TimeBuilder builder = builders.get(staff);

            for (List<Inter> list : Arrays.asList(builder.wholes, builder.nums, builder.dens)) {
                for (Iterator<Inter> it = list.iterator(); it.hasNext();) {
                    Inter inter = it.next();

                    if (!kept.contains(inter)) {
                        inter.remove();
                        it.remove();
                    }
                }
            }
        }

        // Identical time signatures support each other in the same column
        final SIGraph sig = system.getSig();
        for (int i = 0; i < kept.size(); i++) {
            final Inter one = kept.get(i);

            for (Inter two : kept.subList(i + 1, kept.size())) {
                sig.insertSupport(one, two, TimeTimeRelation.class);
            }
        }
        sig.contextualize();
    }
}
