//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                 T r a i n e d D a t a T e s t                                  //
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
package org.audiveris.omr.text.tesseract;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;

/**
 * Unitary tests for class <code>TrainedData</code>.
 */
public class TrainedDataTest
{
    @Rule
    public TemporaryFolder temp = new TemporaryFolder();

    @Test
    public void a_file_with_both_engines ()
        throws IOException
    {
        final TrainedData.Engines engines = engines(header(true, true, ByteOrder.LITTLE_ENDIAN));

        assertTrue(engines.legacy);
        assertTrue(engines.lstm);
    }

    @Test
    public void a_file_with_only_lstm ()
        throws IOException
    {
        final TrainedData.Engines engines = engines(header(false, true, ByteOrder.LITTLE_ENDIAN));

        assertFalse(engines.legacy);
        assertTrue(engines.lstm);
    }

    @Test
    public void a_file_with_only_legacy ()
        throws IOException
    {
        final TrainedData.Engines engines = engines(header(true, false, ByteOrder.LITTLE_ENDIAN));

        assertTrue(engines.legacy);
        assertFalse(engines.lstm);
    }

    @Test
    public void a_file_built_on_a_big_endian_machine ()
        throws IOException
    {
        final TrainedData.Engines engines = engines(header(false, true, ByteOrder.BIG_ENDIAN));

        assertFalse(engines.legacy);
        assertTrue(engines.lstm);
    }

    @Test
    public void a_file_from_before_lstm_has_fewer_entries ()
        throws IOException
    {
        // 17 entries: no room for the LSTM one
        final ByteBuffer buf = ByteBuffer.allocate(4 + (17 * 8)).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(17);

        for (int i = 0; i < 17; i++) {
            buf.putLong(100 + i);
        }

        final TrainedData.Engines engines = engines(buf.array());

        assertTrue(engines.legacy);
        assertFalse(engines.lstm);
    }

    @Test
    public void a_file_that_is_no_language_file ()
        throws IOException
    {
        assertNull(engines(new byte[]{1, 2}));
        assertNull(engines("not a language file, just text".getBytes()));
    }

    @Test
    public void languages_that_lack_the_engine_are_reported ()
        throws IOException
    {
        final Path folder = temp.getRoot().toPath();
        Files.write(folder.resolve("deu.traineddata"), header(true, true, ByteOrder.LITTLE_ENDIAN));
        Files.write(folder.resolve("ara.traineddata"), header(false, true, ByteOrder.LITTLE_ENDIAN));
        Files.write(
                folder.resolve("deu_frak.traineddata"),
                header(true, false, ByteOrder.LITTLE_ENDIAN));

        assertEquals(Arrays.asList("ara"), TrainedData.lacking(folder, "deu+ara+deu_frak", false));
        assertEquals(
                Arrays.asList("deu_frak"),
                TrainedData.lacking(folder, "deu+ara+deu_frak", true));
        assertEquals(Collections.emptyList(), TrainedData.lacking(folder, "deu", true));
    }

    @Test
    public void a_missing_language_file_is_not_reported ()
    {
        final Path folder = temp.getRoot().toPath();

        assertEquals(Collections.emptyList(), TrainedData.lacking(folder, "eng+fra", true));
    }

    private static TrainedData.Engines engines (byte[] bytes)
        throws IOException
    {
        return TrainedData.engines(new ByteArrayInputStream(bytes));
    }

    /** The header of a language file of 24 entries. */
    private static byte[] header (boolean legacy,
                                  boolean lstm,
                                  ByteOrder order)
    {
        final int count = 24;
        final ByteBuffer buf = ByteBuffer.allocate(4 + (count * 8)).order(order);
        buf.putInt(count);

        for (int i = 0; i < count; i++) {
            final boolean present = switch (i) {
                case 3 -> legacy;
                case 17 -> lstm;
                default -> (i < 3);
            };
            buf.putLong(present ? (1000 + i) : -1);
        }

        return buf.array();
    }
}
