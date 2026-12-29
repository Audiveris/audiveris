//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                   F r e e S t e m S c a l e r                                  //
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
package org.audiveris.omr.sheet.stem;

import org.audiveris.omr.math.IntegerFunction;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.sheet.SystemInfo;
import org.audiveris.omr.sig.inter.Inter;
import org.audiveris.omr.sig.inter.StemInter;
import org.audiveris.omr.ui.Colors;
import org.audiveris.omr.util.ChartPlotter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Class <code>FreeStemScaler</code> is meant to study the population of free lengths of stems
 * (the stem portion from last head connection to the stem end)
 *
 * @author Hervé Bitteur
 */
public class FreeStemScaler
{
    //~ Static fields/initializers -----------------------------------------------------------------

    private static final Logger logger = LoggerFactory.getLogger(FreeStemScaler.class);

    //~ Instance fields ----------------------------------------------------------------------------

    /** Related sheet. */
    private final Sheet sheet;

    /** Keeper of stems free length histogram. */
    private final HistoKeeper histoKeeper;

    //~ Constructors -------------------------------------------------------------------------------

    /**
     * Creates a new FreeStemScaler object.
     *
     * @param sheet the sheet to be processed
     */
    public FreeStemScaler (Sheet sheet)
    {
        this.sheet = sheet;
        histoKeeper = new HistoKeeper();
    }

    //~ Methods ------------------------------------------------------------------------------------

    //--------------//
    // displayChart //
    //--------------//
    /**
     * Display the stem scale histogram.
     */
    public void displayChart ()
    {
        if (histoKeeper != null) {
            histoKeeper.writePlot();
        } else {
            logger.info("No stem data available yet");
        }
    }

    //~ Static Methods -----------------------------------------------------------------------------

    //-------------//
    // HistoKeeper //
    //-------------//
    /**
     * Handles the histogram of lengths of stems free portion.
     */
    private class HistoKeeper
    {
        private final IntegerFunction function;

        int freeMin;

        int freeMedian;

        int freeMax;

        /**
         * Create an instance of histoKeeper.
         */
        HistoKeeper ()
        {
            final List<Integer> lengths = new ArrayList<>();

            for (SystemInfo system : sheet.getSystems()) {
                for (Inter s : system.getSig().inters(StemInter.class)) {
                    final StemInter stem = (StemInter) s;
                    final Integer lg = stem.getFreeLength();

                    if (lg != null) {
                        lengths.add(lg);
                    }
                }
            }

            Collections.sort(lengths);

            freeMin = lengths.getFirst() - 1;
            freeMedian = lengths.get(lengths.size() / 2);
            freeMax = lengths.getLast() + 1;
            function = new IntegerFunction(freeMin, freeMax);
            lengths.forEach(l -> function.addValue(l, 1));
        }

        public void writePlot ()
        {
            final String title = sheet.getId() + " " + "Stems free length";
            ChartPlotter plotter = new ChartPlotter(
                    title,
                    "Free length (median: " + freeMedian + ")",
                    "Counts");
            plotter.add(function.getValueSeries("Length", freeMin, freeMax), Colors.CHART_VALUE);
            plotter.display(new Point(90, 90));
        }
    }
}
