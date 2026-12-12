//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                     T r a i n e d D a t a                                      //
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

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Class <code>TrainedData</code> reads the header of a Tesseract language file
 * (<code>xxx.traineddata</code>) to tell which OCR engines the file can serve.
 * <p>
 * A language file starts with its number of entries, followed by the offset of each entry in
 * the file, an offset of -1 standing for an absent entry.
 * The files of <code>tessdata</code> generally hold both the legacy and the LSTM engines,
 * but some hold only one of them, and the files of <code>tessdata_best</code> and
 * <code>tessdata_fast</code> hold only the LSTM engine.
 *
 * @author Audiveris contributors
 */
public abstract class TrainedData
{
    //~ Static fields/initializers -----------------------------------------------------------------

    /** Extension of a language file. */
    private static final String FILE_EXT = ".traineddata";

    /** Index of the legacy classifier templates (TESSDATA_INTTEMP). */
    private static final int LEGACY_ENTRY = 3;

    /** Index of the LSTM network (TESSDATA_LSTM). */
    private static final int LSTM_ENTRY = 17;

    /** Sanity limit on the number of entries. */
    private static final int MAX_ENTRIES = 256;

    //~ Constructors -------------------------------------------------------------------------------

    private TrainedData ()
    {
    }

    //~ Methods ------------------------------------------------------------------------------------

    //---------//
    // lacking //
    //---------//
    /**
     * Report the languages of a specification whose file does not hold the desired engine.
     * <p>
     * A language whose file is missing or cannot be read is not reported.
     *
     * @param folder   the folder of language files
     * @param langSpec the language specification, such as "deu+ita"
     * @param lstm     true for the LSTM engine, false for the legacy one
     * @return the languages that lack the desired engine, perhaps empty
     */
    public static List<String> lacking (Path folder,
                                        String langSpec,
                                        boolean lstm)
    {
        final List<String> found = new ArrayList<>();

        for (String lang : langSpec.split("\\+")) {
            lang = lang.trim();

            if (lang.isEmpty()) {
                continue;
            }

            try (InputStream is = Files.newInputStream(folder.resolve(lang + FILE_EXT))) {
                final Engines engines = engines(is);

                if ((engines != null) && !(lstm ? engines.lstm : engines.legacy)) {
                    found.add(lang);
                }
            } catch (IOException | RuntimeException ignored) {
                // No file or no access: nothing to say about this language
            }
        }

        return found;
    }

    //---------//
    // engines //
    //---------//
    /**
     * Report the engines served by a language file.
     *
     * @param is the stream on the language file, read from its start
     * @return the engines, or null if the header cannot be read
     * @throws IOException if the stream cannot be read
     */
    static Engines engines (InputStream is)
        throws IOException
    {
        final byte[] head = is.readNBytes(4);

        if (head.length < 4) {
            return null;
        }

        // The file is written in the byte order of the machine that built it
        ByteOrder order = ByteOrder.LITTLE_ENDIAN;
        int count = ByteBuffer.wrap(head).order(order).getInt();

        if ((count <= 0) || (count > MAX_ENTRIES)) {
            order = ByteOrder.BIG_ENDIAN;
            count = ByteBuffer.wrap(head).order(order).getInt();

            if ((count <= 0) || (count > MAX_ENTRIES)) {
                return null;
            }
        }

        final byte[] table = is.readNBytes(count * Long.BYTES);

        if (table.length < (count * Long.BYTES)) {
            return null;
        }

        final ByteBuffer offsets = ByteBuffer.wrap(table).order(order);

        return new Engines(
                has(offsets, count, LEGACY_ENTRY),
                has(offsets, count, LSTM_ENTRY));
    }

    private static boolean has (ByteBuffer offsets,
                                int count,
                                int entry)
    {
        return (entry < count) && (offsets.getLong(entry * Long.BYTES) >= 0);
    }

    //~ Inner Classes ------------------------------------------------------------------------------

    //---------//
    // Engines //
    //---------//
    /**
     * The engines a language file can serve.
     */
    static class Engines
    {
        /** True if the legacy engine can be used. */
        final boolean legacy;

        /** True if the LSTM engine can be used. */
        final boolean lstm;

        Engines (boolean legacy,
                 boolean lstm)
        {
            this.legacy = legacy;
            this.lstm = lstm;
        }
    }
}
