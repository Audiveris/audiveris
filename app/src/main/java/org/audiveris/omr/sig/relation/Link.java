//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                             L i n k                                            //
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
package org.audiveris.omr.sig.relation;

import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.inter.Inter;
import org.audiveris.omr.sig.inter.OctaveShiftInter;
import org.audiveris.omr.sig.inter.WedgeInter;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Seen from an Inter instance, class <code>Link</code> describes a <b>potential</b> relation
 * with another Inter instance (the partner).
 * <p>
 * This is meant to deal with a <b>potential</b> relation between the inter instance and the
 * partner, before perhaps recording the relation as an edge within the SIG.
 *
 * @author Hervé Bitteur
 */
public class Link
{
    //~ Instance fields ----------------------------------------------------------------------------

    /**
     * For comparing Link instances by decreasing grade.
     */
    public static final Comparator<Link> byReverseGrade = (l1,
                                                           l2) -> Double.compare(
                                                                   ((Support) l2.relation)
                                                                           .getGrade(),
                                                                   ((Support) l1.relation)
                                                                           .getGrade());

    //~ Instance fields ----------------------------------------------------------------------------

    /** The other Inter instance, the one to be linked with. */
    public Inter partner;

    /** The concrete relation. */
    public final Relation relation;

    /** True for Inter as source and Partner as target, false for the reverse. */
    public final boolean outgoing;

    //~ Constructors -------------------------------------------------------------------------------

    /**
     * Creates a new <code>Link</code> object.
     *
     * @param partner  the partnering inter instance
     * @param relation the relation with this partner
     * @param outgoing true if partner is target, false if it is source
     */
    public Link (Inter partner,
                 Relation relation,
                 boolean outgoing)
    {
        this.partner = partner;
        this.relation = relation;
        this.outgoing = outgoing;
    }

    //~ Methods ------------------------------------------------------------------------------------

    //---------//
    // applyTo //
    //---------//
    /**
     * Add the relation between the provided inter and the partner, unless an instance
     * of the same relation class already exists between them.
     * <p>
     * For an octave shift, the existing relation must also be on the same side, since a shift
     * that starts and stops on the same chord is linked to this chord on both sides.
     *
     * @param inter the provided inter
     * @return true if the relation was actually added
     */
    public boolean applyTo (Inter inter)
    {
        final SIGraph sig = inter.getSig();
        final Inter source = outgoing ? inter : partner;
        final Inter target = outgoing ? partner : inter;

        if (!source.isRemoved() && !target.isRemoved()) {
            final boolean linked = switch (relation) {
                case ChordWedgeRelation rel -> //
                        ((WedgeInter) target).getChord(rel.getSide()) == source;
                case OctaveShiftChordRelation rel -> //
                        ((OctaveShiftInter) source).getChord(rel.getSide()) == target;
                default -> sig.getRelation(source, target, relation.getClass()) != null;
            };

            if (!linked) {
                return sig.addEdge(source, target, relation);
            }
        }

        return false;
    }

    //----------//
    // existsIn //
    //----------//
    /**
     * Tell whether the sig already holds a relation of the same class between source and
     * target, and on the same side for an octave shift.
     *
     * @param sig    the containing sig
     * @param source the relation source
     * @param target the relation target
     * @return true if such relation exists
     */
    private boolean existsIn (SIGraph sig,
                              Inter source,
                              Inter target)
    {
        final Set<Relation> edges = sig.getAllEdges(source, target);

        if (edges != null) {
            for (Relation rel : edges) {
                if (relation.getClass().isInstance(rel)) {
                    if (relation instanceof OctaveShiftChordRelation osRel && osRel
                            .getSide() != null && osRel
                                    .getSide() != ((OctaveShiftChordRelation) rel).getSide()) {
                        continue;
                    }

                    return true;
                }
            }
        }

        return false;
    }

    //------------//
    // removeFrom //
    //------------//
    /**
     * Remove the relation between the provided inter and the partner.
     *
     * @param inter the provided inter
     * @return true if the relation was actually removed
     */
    public boolean removeFrom (Inter inter)
    {
        final SIGraph sig = inter.getSig();
        final Inter source = outgoing ? inter : partner;
        final Inter target = outgoing ? partner : inter;

        if (!source.isRemoved() && !target.isRemoved()) {
            return sig.removeEdge(relation);
        }

        return false;
    }

    //---------//
    // reverse //
    //---------//
    /**
     * Report a reversed link from partner to inter
     *
     * @param inter the new partner
     * @return the reversed link
     */
    public Link reverse (Inter inter)
    {
        return new Link(inter, relation, !outgoing);
    }

    //----------//
    // toString //
    //----------//
    @Override
    public String toString ()
    {
        StringBuilder sb = new StringBuilder("Link{");
        sb.append(partner);
        sb.append(" ").append(relation);
        sb.append(" ").append(outgoing ? "OUTGOING" : "INCOMING");
        sb.append("}");

        return sb.toString();
    }

    //~ Static Methods -----------------------------------------------------------------------------

    //--------//
    // bestOf //
    //--------//
    /**
     * Report the best of provided links.
     *
     * @param links provided links
     * @return the best link or null if empty
     */
    public static Link bestOf (List<Link> links)
    {
        if (links.size() > 1) {
            Collections.sort(links, byReverseGrade);
        }

        return links.isEmpty() ? null : links.get(0);
    }
}
