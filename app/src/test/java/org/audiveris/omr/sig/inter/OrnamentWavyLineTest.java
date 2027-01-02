// SPDX-License-Identifier: AGPL-3.0-or-later
package org.audiveris.omr.sig.inter;

import org.audiveris.omr.glyph.Shape;
import org.audiveris.omr.run.RunTable;
import org.audiveris.omr.sheet.Book;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.sheet.SheetStub;
import org.audiveris.omr.sheet.SystemInfo;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.ui.WavyLineTask;
import org.audiveris.omr.util.Jaxb;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

import java.awt.Rectangle;
import java.io.ByteArrayOutputStream;
import java.nio.file.Path;
import java.util.List;

import javax.xml.bind.JAXBContext;

/**
 * Checks how the end of a trill wavy line is saved when its chord is deleted in the editor.
 */
public class OrnamentWavyLineTest
{
    private final SIGraph sig;
    private final HeadChordInter end = new HeadChordInter(1.0);
    private final OrnamentInter trill = new OrnamentInter(null, Shape.TR, 1.0);

    public OrnamentWavyLineTest ()
    {
        var stub = new SheetStub(Book.createBook(Path.of("ornament-wavy-line.omr")), 1);
        var sheet = new Sheet(stub, (RunTable) null);
        sig = new SystemInfo(1, sheet, List.of()).getSig();
        end.setBounds(new Rectangle(200, 90, 10, 40));
        trill.setBounds(new Rectangle(100, 60, 20, 20));
        sig.addVertex(end);
        sig.addVertex(trill);
        trill.setWavyLine(true, end);
    }

    private boolean isEndSaved ()
        throws Exception
    {
        var os = new ByteArrayOutputStream();
        Jaxb.marshal(trill, os, JAXBContext.newInstance(OrnamentInter.class));

        return os.toString("UTF-8").contains("wavy-line-end=\"" + end.getId() + "\"");
    }

    @Test
    public void removedEndIsNotSaved ()
        throws Exception
    {
        assertTrue(isEndSaved());

        end.remove();
        assertFalse(isEndSaved());

        // The deletion of the chord is undone
        sig.addVertex(end);
        assertTrue(isEndSaved());
    }

    @Test
    public void undoRestoresTheRemovedEnd ()
        throws Exception
    {
        end.remove();

        var task = new WavyLineTask(trill, false, null);
        task.performDo();
        task.performUndo();
        sig.addVertex(end);
        assertTrue(isEndSaved());
    }
}
