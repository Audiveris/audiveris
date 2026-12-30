//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                D y n a m i c s W o r d T e s t                                 //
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
package org.audiveris.omr.text;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * Class <code>DynamicsWordTest</code> checks the recognition of words such as "cresc.".
 *
 * @author Hervé Bitteur
 */
public class DynamicsWordTest
{
    @Test
    public void testIn ()
    {
        assertEquals(DynamicsWord.CRESCENDO, DynamicsWord.in("poco a poco cresc."));
        assertEquals(DynamicsWord.CRESCENDO, DynamicsWord.in("p cresc."));
        assertEquals(DynamicsWord.CRESCENDO, DynamicsWord.in("poco cre - scen - do"));
        assertEquals(DynamicsWord.CRESCENDO, DynamicsWord.in("p cre - scen - do"));
        assertEquals(DynamicsWord.DIMINUENDO, DynamicsWord.in("dim. e rit."));
        assertEquals(DynamicsWord.DIMINUENDO, DynamicsWord.in("sempre di - mi - nu - en - do"));
        assertEquals(DynamicsWord.DIMINUENDO, DynamicsWord.in("p de - cresc - en - do"));
        assertNull(DynamicsWord.in("Allegro"));
        assertNull(DynamicsWord.in("senza cresc."));
        assertNull(DynamicsWord.in("cresc. e dim."));
        assertNull(DynamicsWord.in("cresc. e di - mi - nu - en - do"));
    }

    @Test
    public void testIsPart ()
    {
        assertTrue(DynamicsWord.isPart("cre", "p cre - scen - do"));
        assertTrue(DynamicsWord.isPart("-", "poco cre - scen - do"));
        assertFalse(DynamicsWord.isPart("p", "p cre - scen - do"));
        assertFalse(DynamicsWord.isPart("cre", "Allegro"));
    }

    //------------//
    // testIsSign //
    //------------//
    @Test
    public void testIsSign ()
    {
        assertTrue(DynamicsWord.isSign("mf"));
        assertTrue(DynamicsWord.isSign("sfz"));
        assertFalse(DynamicsWord.isSign("dolce"));
    }

    @Test
    public void testJoinSyllables ()
    {
        assertEquals("crescendo -", DynamicsWord.joinSyllables("cre - seen - do"));
        assertEquals("Diminuendo -", DynamicsWord.joinSyllables("Di-mi-nu-en-do"));
        assertEquals("p crescendo -", DynamicsWord.joinSyllables("p cre - scen - do"));
        assertEquals("crescendo -", DynamicsWord.joinSyllables("cre - scen - do - - -"));
        assertEquals("crescendo -", DynamicsWord.joinSyllables("cre - scen - do-"));
        assertEquals("poco dimin. molto", DynamicsWord.joinSyllables("poco di - min. molto"));
        assertEquals("crescendo 2", DynamicsWord.joinSyllables("cre - scen - do 2"));
        assertNull(DynamicsWord.joinSyllables("cre 2 scen do"));
        assertNull(DynamicsWord.joinSyllables("poco cresc. - - -"));
        assertNull(DynamicsWord.joinSyllables("Allegro ma non troppo"));
    }

    @Test
    public void testOf ()
    {
        assertEquals(DynamicsWord.CRESCENDO, DynamicsWord.of("cresc."));
        assertEquals(DynamicsWord.CRESCENDO, DynamicsWord.of("cre - seen - do"));
        assertEquals(DynamicsWord.CRESCENDO, DynamicsWord.of("Crescendo"));
        assertEquals(DynamicsWord.DIMINUENDO, DynamicsWord.of("decresc."));
        assertEquals(DynamicsWord.DIMINUENDO, DynamicsWord.of("dl- mi- nu- en- do"));
        assertNull(DynamicsWord.of("dimanche"));
        assertNull(DynamicsWord.of("do"));
        assertNull(DynamicsWord.of("poco cresc."));
    }
}
