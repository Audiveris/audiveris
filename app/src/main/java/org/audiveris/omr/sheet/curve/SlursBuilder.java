//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                     S l u r s B u i l d e r                                    //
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
package org.audiveris.omr.sheet.curve;

import org.audiveris.omr.constant.Constant;
import org.audiveris.omr.constant.ConstantSet;
import org.audiveris.omr.math.Circle;
import org.audiveris.omr.score.Page;
import org.audiveris.omr.sheet.Part;
import org.audiveris.omr.sheet.Scale;
import org.audiveris.omr.sheet.Staff;
import org.audiveris.omr.sheet.SystemInfo;
import org.audiveris.omr.sheet.SystemManager;
import static org.audiveris.omr.sheet.curve.ArcShape.STAFF_ARC;
import org.audiveris.omr.sheet.grid.LineInfo;
import org.audiveris.omr.sig.GradeImpacts;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.inter.HeadChordInter;
import org.audiveris.omr.sig.inter.HeadInter;
import org.audiveris.omr.sig.inter.Inter;
import org.audiveris.omr.sig.inter.Inters;
import org.audiveris.omr.sig.inter.SlurInter;
import org.audiveris.omr.sig.relation.Relation;
import org.audiveris.omr.sig.relation.SlurHeadRelation;
import org.audiveris.omr.ui.util.UIUtil;
import org.audiveris.omr.util.Dumping;
import org.audiveris.omr.util.HorizontalSide;
import org.audiveris.omr.util.Translator;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.geom.CubicCurve2D;
import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import static java.lang.Math.PI;
import static java.lang.Math.abs;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.toRadians;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.audiveris.omr.GlobalMessages;

/**
 * Class <code>SlursBuilder</code> builds all slur curves from a sheet skeleton.
 *
 * @author Hervé Bitteur
 */
public class SlursBuilder
        extends CurvesBuilder
{
    //~ Static fields/initializers -----------------------------------------------------------------

    private static final Constants constants = new Constants();

    private static final Logger logger = LoggerFactory.getLogger(SlursBuilder.class);

    private static final Translator ct = new Translator();

    private static final Color SLUR_POINTS = new Color(255, 0, 0, 50);

    private static final Color SLUR_CURVES = new Color(0, 255, 0, 100);

    private static final Color SLUR_MODELS = new Color(255, 255, 0, 100);

    //~ Instance fields ----------------------------------------------------------------------------

    /** Scale-dependent parameters. */
    private final Parameters params;

    /** Companion for slur-heads connections. */
    private final ClumpPruner clumpPruner;

    /** All slur informations created. */
    private final List<SlurInfo> pageInfos = new ArrayList<>();

    /** All slur inters retrieved. */
    private final List<SlurInter> pageSlurs = new ArrayList<>();

    /** Current maximum length for arcs to be tried. */
    private Integer maxLength = null;

    //~ Constructors -------------------------------------------------------------------------------

    /**
     * Creates a new SlursBuilder object.
     *
     * @param curves curves environment
     */
    public SlursBuilder (Curves curves)
    {
        super(curves);
        clumpPruner = new ClumpPruner(sheet);

        params = new Parameters(sheet.getScale());
    }

    //~ Methods ------------------------------------------------------------------------------------

    //--------//
    // addArc //
    //--------//
    @Override
    protected Curve addArc (ArcView arcView,
                            Curve curve)
    {
        final Arc arc = arcView.getArc();

        if ((maxLength != null) && (arc.getLength() > maxLength)) {
            return null;
        }

        SlurInfo slur = (SlurInfo) curve;

        // Check extension is compatible with slur (side) circle
        // Use slur side circle to check position of arc WRT circle
        // If OK, allocate a new slur
        Model sideModel = slur.getSideModel(reverse);

        if (sideModel == null) {
            return null;
        }

        // Check arc roughly goes in curve end direction
        double projection = projection(arcView, sideModel);

        if (projection < params.minProjection) {
            logger.debug("{} not extended by {} projection:{}", slur, arc, projection);

            return null;
        }

        double dist = arcDistance(sideModel, arcView);

        if (dist <= params.maxExtDistance) {
            // Check new side model (computed on slur side + arc)
            Model newSideModel = null;
            List<Point> pts = curve.getAllPoints(arcView, reverse);

            if (pts.size() >= params.sideLength) {
                // Side CCW cannot change with respect to slur CCW
                newSideModel = slur.computeSideModel(pts, reverse);

                if (newSideModel == null) {
                    return null;
                }

                if (slur.getModel() != null) {
                    if ((newSideModel.ccw() * slur.getModel().ccw()) < 0
                            && !isMostlyStraight(slur, newSideModel)) {
                        return null;
                    }
                }
            }

            SlurInfo s = (SlurInfo) createCurve(slur, arcView, pts, newSideModel);
            logger.debug("Slur#{} extended as {} dist:{}", slur.getId(), s, dist);

            if (newSideModel != null) {
                s.setSideModel(newSideModel, reverse);
            }

            if (slur.hasSideModel(!reverse)) {
                s.setSideModel(slur.getSideModel(!reverse), !reverse);
            }

            Model sModel = computeModel(pts, false);
            s.setModel(sModel);

            return s;
        } else {
            logger.debug("Slur#{} could not add {} dist:{}", slur.getId(), arc, dist);

            return null;
        }
    }

    //------------------//
    // scansBeyondPivot //
    //------------------//
    /**
     * A long slur crosses many items (stems, bar lines...) whose erasure leaves junction points
     * along its path, so a pivot scan alone is not enough to follow the slur ink.
     *
     * @param curve the slur to be extended
     * @return true, to also look for a gap beyond a pivot point
     */
    @Override
    protected boolean scansBeyondPivot (Curve curve)
    {
        return curve.getBounds().width >= params.minGappedSlurWidth;
    }

    //------------------//
    // isMostlyStraight //
    //------------------//
    /**
     * Report whether the side model of a slur is so flat that the direction of its curvature has
     * no meaning.
     * <p>
     * A long slur often contains a rather straight portion, typically where it runs along, or
     * crosses, a staff line. The osculating circle, computed on the side window of such a
     * portion, may then turn either CW or CCW, which must not forbid the extension. So we check
     * the actual bend of this side window, from its chord to its arc.
     *
     * @param slur          the slur being extended
     * @param straightModel side model computed on slur points plus extension arc points
     * @return true if the side window is nearly straight
     */
    private boolean isMostlyStraight (SlurInfo slur,
                                      Model straightModel)
    {
        // This relaxation is reserved for long slurs
        final List<Point> points = slur.getPoints();
        final int width = Math.abs(points.get(points.size() - 1).x - points.get(0).x);

        if (width < params.minStraightSlurWidth) {
            return false;
        }

        if (!(straightModel instanceof CircleModel circleModel)) {
            return true; // A line model has no curvature direction
        }

        final Circle circle = circleModel.getCircle();
        final double radius = circle.getRadius();

        if (Double.isInfinite(radius)) {
            return true;
        }

        // Sagitta, that is the distance from the chord to the middle of the arc
        final double sagitta = radius * (1 - Math.cos(circle.getArcAngle() / 2));

        return sagitta <= params.maxStraightSagitta;
    }

    //------------//
    // buildSlurs //
    //------------//
    /**
     * Build slurs for the system.
     */
    public void buildSlurs ()
    {
        try {
            final List<Arc> relevants = getSeedArcs();
            maxLength = null;

            // Build slurs from initial SLUR seed
            // Extend slur seeds as much as possible through junction points & small gaps
            for (Arc arc : relevants) {
                if (!arc.isAssigned() && (arc.getShape() == ArcShape.SLUR)) {
                    buildCurve(arc);
                }
            }

            // Build slurs from NO initial SLUR seed
            // Since arcs are sorted by decreasing length, extension should
            // never try to include an arc longer than the initial one.
            for (Arc arc : relevants) {
                if (!arc.isAssigned() && (arc.getShape() != ArcShape.SLUR)) {
                    maxLength = arc.getLength();
                    buildCurve(arc);
                }
            }

            // Handle tie collisions on same chord, although ties are not fully known
            // (because alterations & clefs have not been handled yet)
            handleTieCollisions();

            logger.info(ct.trans("slurs", pageSlurs.size()));
            logger.debug("Slur maxClumpSize: {}", maxClumpSize);

            // Dispatch slurs to their containing parts
            dispatchToParts();

            // Try to connect orphans across systems (and purge the ones that don't connect)
            for (Page page : sheet.getPages()) {
                page.connectOrphanSlurs();
            }

            // Handle slurs collision on same head (TODO: just for information right now)
            handleCollisions();
        } catch (Throwable ex) {
            logger.warn(ct.trans("error.in", getClass().getSimpleName(), ex), ex);
        }
    }

    //----------------//
    // computeImpacts //
    //----------------//
    /**
     * Compute impacts for slur candidate.
     *
     * @param curve     curve information
     * @param bothSides true for both sides, false for current side
     * @return grade impacts
     */
    @Override
    protected SlurInter.Impacts computeImpacts (Curve curve,
                                                boolean bothSides)
    {
        SlurInfo slur = (SlurInfo) curve;
        Model global = needGlobalModel(slur);

        if (!(global instanceof CircleModel)) {
            return null;
        }

        // Distance to model (both side models or just a single side model)
        double dist;

        if (bothSides) {
            double sum = 0;

            for (boolean bool : new boolean[] { true, false }) {
                Model sideModel = slur.getSideModel(bool);

                if (sideModel == null) {
                    return null;
                }

                double d = sideModel.computeDistance(slur.getSidePoints(bool));
                sideModel.setDistance(d);
                sum += d;
            }

            dist = sum / 2;
        } else {
            Model sideModel = slur.getSideModel(reverse);

            if (sideModel == null) {
                return null;
            }

            dist = sideModel.computeDistance(slur.getSidePoints(reverse));
        }

        // Distance to model
        // A long slur, often drawn thick, gets more room around its model, with a low impact
        final List<Point> slurPoints = slur.getPoints();
        final boolean isLong = abs(slurPoints.get(slurPoints.size() - 1).x - slurPoints.get(0).x)
                >= params.minLongSlurWidth;

        if (dist > (isLong ? params.maxLongSlurDistance : params.maxSlurDistance)) {
            return null;
        }

        double distImpact = 1 - (dist / params.maxSlurDistance);

        if (isLong) {
            distImpact = Math.max(distImpact, constants.minLongSlurDistImpact.getValue());
        }

        // Max arc angle value
        Circle circle = ((CircleModel) global).getCircle();

        double arcAngle = circle.getArcAngle();

        if (arcAngle > params.maxArcAngleHigh) {
            logger.debug("Slur too curved {} {}", arcAngle, this);

            return null;
        }

        double angleImpact = (params.maxArcAngleHigh - arcAngle) / (params.maxArcAngleHigh
                - params.maxArcAngleLow);

        // Features below are relevant only for full slur evaluations
        if (!bothSides) {
            return new SlurInter.Impacts(distImpact, angleImpact, 1, 1, 1);
        }

        // No vertical slur (mid angle close to 0 or PI)
        double midAngle = circle.getMidAngle();

        if (midAngle < 0) {
            midAngle += (2 * PI);
        }

        midAngle %= PI;

        double fromVertical = min(abs(midAngle), abs(PI - midAngle));

        if (fromVertical < params.minAngleFromVerticalLow) {
            logger.debug("Slur too vertical {} {}", midAngle, circle);

            return null;
        }

        double vertImpact = (fromVertical - params.minAngleFromVerticalLow)
                / (params.minAngleFromVerticalHigh - params.minAngleFromVerticalLow);

        List<Point> points = slur.getPoints();
        Point p0 = points.get(0);
        Point p1 = points.get(points.size() / 2);
        Point p2 = points.get(points.size() - 1);

        // Slur wide enough
        int width = abs(p2.x - p0.x);

        if (width < params.minSlurWidthLow) {
            logger.debug("Slur too narrow {} at {}", width, p0);

            return null;
        }

        double widthImpact = (width - params.minSlurWidthLow) / (params.minSlurWidthHigh
                - params.minSlurWidthLow);

        // Slur high enough (bent enough)
        double height = Line2D.ptLineDist(p0.x, p0.y, p2.x, p2.y, p1.x, p1.y);

        if (height < params.minSlurHeightLow) {
            logger.debug("Slur too flat {} at {}", height, p0);

            return null;
        }

        double heightImpact = (height - params.minSlurHeightLow) / (params.minSlurHeightHigh
                - params.minSlurHeightLow);

        return new SlurInter.Impacts(
                distImpact,
                angleImpact,
                widthImpact,
                heightImpact,
                vertImpact);
    }

    //--------------//
    // computeModel //
    //--------------//
    @Override
    protected Model computeModel (List<Point> points,
                                  boolean isSeed)
    {
        Point p0 = points.get(0);
        Point p1 = points.get(points.size() / 2);
        Point p2 = points.get(points.size() - 1);

        // Compute rough circle values for quick tests
        Circle rough = new Circle(p0, p1, p2);

        // Minimum circle radius
        double radius = rough.getRadius();
        double minRadius = isSeed ? params.minSeedCircleRadius : params.minCircleRadius;

        if (radius < minRadius) {
            logger.debug("Arc radius too small {} at {}", radius, p0);

            return null;
        }

        if (!Double.isInfinite(radius)) {
            // Max arc angle value
            double arcAngle = rough.getArcAngle();

            if (arcAngle > params.maxArcAngleHigh) {
                logger.debug("Arc angle too large {} at {}", arcAngle, p0);

                return null;
            }
        }

        // Now compute "precise" circle
        try {
            Circle fitted = new Circle(points);

            // Check circle radius is rather similar to rough radius. If not, keep the rough one.
            // (because algebraic circle are sometimes fancy on short slurs).
            final Circle circle;
            final double dist;
            final double r1 = rough.getRadius();
            final double r2 = fitted.getRadius();

            if (Double.isInfinite(r1) || ((abs(r1 - r2) / (max(
                    r1,
                    r2))) <= params.similarRadiusRatio)) {
                circle = fitted;
                dist = circle.getDistance();
            } else {
                circle = rough;
                dist = rough.computeDistance(points);
                rough.setDistance(dist);
            }

            if (dist > params.maxArcsDistance) {
                logger.debug("Bad circle fit {} at {}", dist, p0);

                return null;
            } else {
                logger.debug("{} to {} Circle {}", p0, p2, circle);

                return new CircleModel(circle);
            }
        } catch (Exception ex) {
            logger.debug("Could not compute circle at {}", p0);

            return null;
        }
    }

    //----------------//
    // createInstance //
    //----------------//
    @Override
    protected Curve createInstance (Point firstJunction,
                                    Point lastJunction,
                                    List<Point> points,
                                    Model model,
                                    Collection<Arc> parts)
    {
        SlurInfo slur = new SlurInfo(
                ++globalId,
                firstJunction,
                lastJunction,
                points,
                model,
                parts,
                params.sideLength);
        pageInfos.add(slur);

        return slur;
    }

    //-------------//
    // createInter //
    //-------------//
    @Override
    protected void createInter (Curve seq,
                                Set<Inter> inters)
    {
        SlurInfo slur = (SlurInfo) seq;
        GradeImpacts impacts = computeImpacts(slur, true);

        if ((impacts != null) && (impacts.getGrade() >= SlurInter.getMinGrade()) && (slur
                .getCurve() != null)) {
            slur.retrieveGlyph(sheet, params.maxRunDistance, params.minRunRatio);

            if (slur.getGlyph() != null) {
                inters.add(new SlurInter(slur, impacts));
            }
        }
    }

    //-----------------//
    // dispatchToParts //
    //-----------------//
    /**
     * Dispatch each slur to its containing part.
     */
    private void dispatchToParts ()
    {
        for (SystemInfo system : sheet.getSystems()) {
            final List<Inter> slurs = system.getSig().inters(SlurInter.class);

            for (Inter inter : slurs) {
                SlurInter slur = (SlurInter) inter;
                Part slurPart = null;

                for (HorizontalSide side : HorizontalSide.values()) {
                    HeadInter head = slur.getHead(side);

                    if (head != null) {
                        Part headPart = head.getStaff().getPart();

                        if (slurPart == null) {
                            slurPart = headPart;
                            slurPart.addSlur(slur);
                            slur.setPart(slurPart);
                        } else if (slurPart != headPart) {
                            logger.warn(ct.trans("slur.crosses.parts", slur));
                        }
                    }
                }
            }
        }
    }

    //-------------------//
    // getArcCheckLength //
    //-------------------//
    @Override
    protected Integer getArcCheckLength ()
    {
        return params.arcCheckLength;
    }

    //-----------//
    // getBounds //
    //-----------//
    /**
     * Report the bounding box of a collection of slurs
     *
     * @param slurs the collection
     * @return the bounding box
     */
    private Rectangle getBounds (Set<SlurInter> slurs)
    {
        Rectangle box = null;

        for (SlurInter slur : slurs) {
            Rectangle b = slur.getInfo().getBounds();

            if (box == null) {
                box = b;
            } else {
                box.add(b);
            }
        }

        return box;
    }

    //--------------//
    // getEndVector //
    //--------------//
    @Override
    protected Point2D getEndVector (Curve seq)
    {
        SlurInfo info = (SlurInfo) seq;
        Model model = needGlobalModel(info);

        if (model == null) {
            return null;
        } else {
            return model.getEndVector(reverse);
        }
    }

    //-------------//
    // getSeedArcs //
    //-------------//
    /**
     * Build the arcs that can be used to start slur building.
     * They contain only arcs with relevant shape and of sufficient length.
     *
     * @return the collection sorted by decreasing length
     */
    private List<Arc> getSeedArcs ()
    {
        Set<Arc> set = new LinkedHashSet<>();

        for (Arc arc : skeleton.arcsMap.values()) {
            if (arc.getLength() >= params.arcMinSeedLength) {
                set.add(arc);
            }
        }

        List<Arc> list = new ArrayList<>(set);
        Collections.sort(list, Arc.byReverseLength);

        return list;
    }

    //------------------//
    // handleCollisions //
    //------------------//
    /**
     * In crowded areas, a head may got linked to more than one slur on the same side.
     * Note however that having both a tie and a slur on same head side is legal.
     */
    private void handleCollisions ()
    {
        for (SystemInfo system : sheet.getSystems()) {
            SIGraph sig = system.getSig();
            List<Inter> slurs = sig.inters(SlurInter.class);

            for (Inter inter : slurs) {
                SlurInter slur = (SlurInter) inter;

                // Check on both sides of this slur
                for (HorizontalSide side : HorizontalSide.values()) {
                    HeadInter head = slur.getHead(side);

                    if (head != null) {
                        // Check this head for colliding slur links
                        Set<Relation> rels = sig.getRelations(head, SlurHeadRelation.class);

                        for (Relation rel : rels) {
                            SlurHeadRelation shRel = (SlurHeadRelation) rel;
                            HorizontalSide relSide = shRel.getSide();

                            if (relSide == side) {
                                SlurInter s = (SlurInter) sig.getOppositeInter(head, rel);

                                if ((slur != s) && (slur.isTie() == s.isTie())) {
                                    logger.debug("{} collision {} & {} @ {}", side, slur, s, head);

                                    // TODO: handle collision ???
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    //---------------------//
    // handleTieCollisions //
    //---------------------//
    /**
     * Check and resolve collisions of ties on a chord.
     * <p>
     * Assumption: Incoming ties may originate from different chords, but not departing ties.
     * <p>
     * A significant problem is that heads & stems are rather reliable, whereas slurs are not.
     */
    private void handleTieCollisions ()
    {
        for (SystemInfo system : sheet.getSystems()) {
            final SIGraph sig = system.getSig();
            final List<Inter> chords = sig.inters(HeadChordInter.class);

            for (Inter cInter : chords) {
                final HeadChordInter chord = (HeadChordInter) cInter;

                if (chord.isVip()) {
                    logger.info("VIP handleTieCollisions on {}", chord);
                }

                if (chord.getNotes().size() < 2) {
                    continue;
                }

                for (HorizontalSide slurSide : HorizontalSide.values()) {
                    // Count ties for this chord on selected *slur* side
                    final Set<SlurInter> ties = new LinkedHashSet<>();

                    for (Inter nInter : chord.getNotes()) {
                        for (Relation rel : sig.getRelations(nInter, SlurHeadRelation.class)) {
                            final SlurHeadRelation shRel = (SlurHeadRelation) rel;

                            if (shRel.getSide() == slurSide) {
                                SlurInter slur = (SlurInter) sig.getOppositeInter(nInter, rel);

                                if (slur.isTie()) {
                                    ties.add(slur);
                                }
                            }
                        }
                    }

                    if (ties.size() > 1) {
                        HorizontalSide oppSide = slurSide.opposite();
                        Map<HeadChordInter, List<SlurInter>> origins;
                        origins = new LinkedHashMap<>();

                        // Check whether the ties are linked to different chords
                        for (SlurInter tie : ties) {
                            for (Relation rel : sig.getRelations(tie, SlurHeadRelation.class)) {
                                if (((SlurHeadRelation) rel).getSide() == oppSide) {
                                    Inter head = sig.getOppositeInter(tie, rel);
                                    HeadChordInter ch = (HeadChordInter) head.getEnsemble();

                                    if (ch != null) {
                                        List<SlurInter> list = origins.get(ch);

                                        if (list == null) {
                                            origins.put(ch, list = new ArrayList<>());
                                        }

                                        list.add(tie);
                                    }
                                }
                            }
                        }

                        logger.debug("origins: {}", origins);

                        if (origins.keySet().size() > 1) {
                            // This may result from a mirrored head
                            HeadInter mirror = (HeadInter) chord.getLeadingNote().getMirror();

                            if (mirror != null) {
                                // TODO: what to do???
                            } else {
                                new ChordSplitter(chord, slurSide, origins).split();
                            }
                        }
                    }
                }
            }
        }
    }

    //------------//
    // pruneClump //
    //------------//
    @Override
    protected void pruneClump (Set<Inter> clump)
    {
        // Delegate final selection to ClumpPruner
        SlurInter selected = clumpPruner.prune(clump);

        if (selected != null) {
            selected.getInfo().assign(); // Assign arcs
            pageSlurs.add(selected);
        }
    }

    //-----------------------//
    // purgeIdenticalEndings //
    //-----------------------//
    /**
     * Purge the inters with identical ending point (keeping the best grade)
     *
     * @param inters the collection to purge
     */
    private void purgeIdenticalEndings (List<SlurInter> inters)
    {
        Collections.sort(inters, Inters.byReverseGrade);

        for (int i = 0; i < inters.size(); i++) {
            SlurInter slur = inters.get(i);
            Point end = slur.getInfo().getEnd(reverse);

            List<SlurInter> toDelete = new ArrayList<>();

            for (SlurInter otherSlur : inters.subList(i + 1, inters.size())) {
                Point otherEnd = otherSlur.getInfo().getEnd(reverse);

                if (end.equals(otherEnd)) {
                    toDelete.add(otherSlur);
                }
            }

            if (!toDelete.isEmpty()) {
                inters.removeAll(toDelete);
            }
        }
    }

    //----------------//
    // purgeShortests //
    //----------------//
    /**
     * Discard the inters with shortest extension.
     *
     * @param inters the collection to purge
     * @return the longest inter
     */
    private SlurInter purgeShortests (List<SlurInter> inters)
    {
        int maxExt2 = 0;
        SlurInter longest = null;

        for (SlurInter slur : inters) {
            int ext2 = slur.getInfo().getSegmentSq();

            if (maxExt2 < ext2) {
                maxExt2 = ext2;
                longest = slur;
            }
        }

        if (longest == null) {
            return null;
        }

        int quorum = (int) Math.ceil(params.quorumRatio * params.quorumRatio * maxExt2);

        for (Iterator<SlurInter> it = inters.iterator(); it.hasNext();) {
            SlurInfo slur = it.next().getInfo();

            if (slur.getSegmentSq() < quorum) {
                it.remove();
            }
        }

        return longest;
    }

    //-----------------//
    // purgeAlongLines //
    //-----------------//
    /**
     * Purge the clump candidates that run along a staff line.
     * <p>
     * On a scan or a photocopy, what is left of a thick staff line between two heads drawn
     * on that line looks like a flat slur: its ends bend towards the heads, but its whole
     * central half lies on the line, within the line thickness. A real slur or tie keeps
     * clear of that band, but for the rare tie engraved right onto a staff line.
     *
     * @param inters the candidates to weed
     */
    private void purgeAlongLines (List<SlurInter> inters)
    {
        for (Iterator<SlurInter> it = inters.iterator(); it.hasNext();) {
            final SlurInter inter = it.next();
            final List<Point> points = inter.getInfo().getPoints();

            if (points.isEmpty()) {
                continue;
            }

            final Point mid = points.get(points.size() / 2);
            final Staff staff = sheet.getStaffManager().getClosestStaff(mid);

            if ((staff == null) || staff.isTablature()) {
                continue;
            }

            final LineInfo line = staff.getClosestStaffLine(mid);
            final double maxDy = min(params.maxStaffLineDy, line.getThickness());
            boolean along = true;

            for (int i = points.size() / 4; i <= ((3 * points.size()) / 4); i++) {
                final Point p = points.get(i);

                if (abs(p.y - line.yAt((double) p.x)) > maxDy) {
                    along = false;

                    break;
                }
            }

            if (along) {
                if (debugArc) {
                    logger.info("{} runs along a staff line", inter);
                }

                it.remove();
            }
        }
    }

    //-----------------//
    // purgeStaffLines //
    //-----------------//
    /**
     * Purge the clump candidates that end as a portion of staff line.
     * <p>
     * First, check that slur end point is very close to a staff line.
     * Second, check the model is a LineModel (or a CircleModel with a huge radius).
     * Third, check incidence angle with staff line.
     *
     * @param inters the candidates to weed
     */
    private void purgeStaffLines (List<SlurInter> inters)
    {
        List<SlurInter> toDelete = new ArrayList<>();

        for (SlurInter inter : inters) {
            SlurInfo slur = inter.getInfo();
            Point end = slur.getEnd(reverse);

            if (debugArc) {
                curves.selectPoint(end);
                logger.info("purgeStaffLines {} {} at {}", inter, slur, end);
            }

            // Vertical distance from slur end to closest staff line
            Staff staff = sheet.getStaffManager().getClosestStaff(end);

            if (staff == null) {
                // Outside every staff area (e.g. a margin text): not ending on a staff line
                continue;
            }

            if (!staff.isTablature()) {
                final LineInfo line = staff.getClosestStaffLine(end);
                final double toLine = line.yAt(end.x) - end.y;

                if (abs(toLine) > params.maxStaffLineDy) {
                    continue;
                }
            }

            // Delete slur ending as a STAFF_ARC
            Arc endPart = slur.getPartAt(end);

            if ((endPart != null) && (endPart.getShape() == STAFF_ARC)) {
                if (debugArc) {
                    logger.info("{} ending as STAFF_ARC", slur);
                }

                toDelete.add(inter);

                continue;
            }

            // Check straightness & incidence angle
            //            final Model model = slur.getSideModel(reverse);
            //
            //            if (model instanceof CircleModel) {
            //
            //                CircleModel circleModel = (CircleModel) model;
            //                double radius = circleModel.getCircle().getRadius();
            //
            //                if (Double.isInfinite(radius)) {
            //                    List<Point> pts = slur.getSidePoints(reverse);
            //                    Point p1 = reverse ? pts.get(pts.size() - 1) : pts.get(0);
            //                    Point p2 = reverse ? pts.get(0) : pts.get(pts.size() - 1);
            //                    double dx = Math.abs(p2.x - p1.x);
            //
            //                    if (dx < 1) {
            //                        continue; // dx < 1 pixel, so the segment is vertical (angle is 90 degrees)
            //                    }
            //
            //                    double dy = Math.abs(p2.y - p1.y);
            //                    incidence = Math.atan(dy / dx);
            //                } else {
            //                    incidence = model.getAngle(reverse) - ((model.ccw() * PI) / 2);
            //                }
            //            } else if (model instanceof LineModel) {
            //                incidence = model.getAngle(reverse);
            //            }
            // Check incidence of last points before slur end
            List<Point> pts = slur.getSidePoints(reverse, params.tangentLength);
            Point p1 = reverse ? pts.get(pts.size() - 1) : pts.get(0);
            Point p2 = reverse ? pts.get(0) : pts.get(pts.size() - 1);
            double dx = Math.abs(p2.x - p1.x);

            if (dx < 1) {
                continue; // dx < 1 pixel, so the segment is vertical (angle is 90 degrees)
            }

            double dy = Math.abs(p2.y - p1.y);
            double incidence = Math.atan(dy / dx);

            // Check incidence
            if (abs(incidence) > params.maxIncidence) {
                continue;
            }

            if (debugArc) {
                logger.info("{} ending as staff line", slur);
            }

            toDelete.add(inter);
        }

        if (!toDelete.isEmpty()) {
            inters.removeAll(toDelete);
        }
    }

    //----------//
    // register //
    //----------//
    /**
     * Register the slurs of clump into their containing systems.
     * NOTA: This method is kept available only for debug manual action
     *
     * @param clump the clump of slurs
     */
    private void register (Set<SlurInter> clump)
    {
        for (SlurInter slur : clump) {
            pageSlurs.add(slur);
        }

        // Dispatch slurs
        Rectangle clumpBounds = getBounds(clump);
        SystemManager mgr = sheet.getSystemManager();

        for (SystemInfo system : mgr.getSystemsOf(clumpBounds, null)) {
            SIGraph sig = system.getSig();

            for (SlurInter slur : clump) {
                sig.addVertex(slur);
            }
        }
    }

    //-------------//
    // renderItems //
    //-------------//
    @Override
    public void renderItems (Graphics2D g)
    {
        final Rectangle clip = g.getClipBounds();

        // Render info attachments
        Stroke oldStroke = UIUtil.setAbsoluteStroke(g, 1f);

        for (SlurInfo info : pageInfos) {
            info.renderAttachments(g);
        }

        g.setStroke(oldStroke);

        // Render slurs points
        g.setColor(SLUR_POINTS);

        for (SlurInter slur : pageSlurs) {
            for (Point p : slur.getInfo().getPoints()) {
                g.fillRect(p.x, p.y, 1, 1);
            }
        }

        // Render slurs curves
        g.setColor(SLUR_CURVES);

        Stroke lineStroke = new BasicStroke(
                sheet.getScale().getFore(),
                BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND);
        g.setStroke(lineStroke);

        for (SlurInter slur : pageSlurs) {
            CubicCurve2D curve = slur.getCurve();

            if (curve != null) {
                if ((clip == null) || clip.intersects(curve.getBounds())) {
                    g.draw(curve);
                }
            }

            // Draw osculatory portions, if any
            SlurInfo info = slur.getInfo();

            if (info.getSideModel(true) != info.getSideModel(false)) {
                Color oldColor = g.getColor();
                g.setColor(SLUR_MODELS);

                for (boolean rev : new boolean[] { true, false }) {
                    Model sideModel = info.getSideModel(rev);

                    if (sideModel != null) {
                        g.draw(sideModel.getCurve());
                    }
                }

                g.setColor(oldColor);
            }
        }
    }

    //------//
    // weed //
    //------//
    @Override
    protected void weed (Set<Curve> clump)
    {
        // Compute grades
        List<SlurInter> inters = new ArrayList<>();

        for (Curve seq : clump) {
            SlurInfo slur = (SlurInfo) seq;
            GradeImpacts impacts = computeImpacts(slur, false);

            if (impacts != null) {
                try {
                    inters.add(new SlurInter(slur, impacts));
                } catch (Exception ex) {
                    logger.warn(ct.trans("could.not.create.slurinter.from", slur, ex), ex);
                }
            }
        }

        clump.clear();

        // In the provided clump, all candidates start from the same point.
        // If several candidates stop at the same point, keep the one with best grade.
        purgeIdenticalEndings(inters);

        // Discard candidates that end as a portion of staff line
        purgeStaffLines(inters);

        // Discard candidates that run along a staff line
        purgeAlongLines(inters);

        // Discard the ones with too short distance from one end to the other
        SlurInter longest = purgeShortests(inters);

        if (longest == null) {
            return;
        }

        // Discard those with grade lower than grade of longest candidate
        double longestGrade = longest.getGrade();

        for (Iterator<SlurInter> it = inters.iterator(); it.hasNext();) {
            if (it.next().getGrade() < longestGrade) {
                it.remove();
            }
        }

        for (SlurInter slur : inters) {
            clump.add(slur.getInfo());
        }
    }

    //~ Inner Classes ------------------------------------------------------------------------------

    //-----------//
    // Constants //
    //-----------//
    private static class Constants
            extends ConstantSet
    {
        private final Constant.Ratio similarRadiusRatio = new Constant.Ratio(
                0.25,
                "Maximum difference ratio between radius of similar circles");

        private final Constant.Double maxIncidence = new Constant.Double(
                "degree",
                15,
                "Maximum incidence angle (in degrees) for staff tangency");

        private final Scale.Fraction arcMinSeedLength = new Scale.Fraction(
                0.5,
                "Minimum arc length for starting a slur build");

        private final Scale.Fraction maxStaffLineDy = new Scale.Fraction(
                0.2,
                "Vertical distance to closest staff line to detect tangency");

        private final Scale.Fraction maxSlurDistance = new Scale.Fraction(
                0.1,
                "Maximum circle distance for private final slur");

        private final Scale.Fraction maxLongSlurDistance = new Scale.Fraction(
                0.15,
                "Maximum circle distance for a long slur");

        private final Scale.Fraction minLongSlurWidth = new Scale.Fraction(
                6.0,
                "Minimum width for a long slur");

        private final Constant.Ratio minLongSlurDistImpact = new Constant.Ratio(
                0.05,
                "Minimum distance impact for a long slur");

        private final Scale.Fraction maxExtDistance = new Scale.Fraction(
                0.45,
                "Maximum circle distance for extension arc");

        private final Scale.Fraction minGappedSlurWidth = new Scale.Fraction(
                8,
                "Minimum slur width to scan for a gap beyond a pivot point");

        private final Scale.Fraction minStraightSlurWidth = new Scale.Fraction(
                8,
                "Minimum slur width for a flat side window to ignore curvature direction");

        private final Scale.Fraction maxStraightSagitta = new Scale.Fraction(
                0.25,
                "Maximum bend of a side window, above which its curvature is meaningful");

        private final Scale.Fraction maxArcsDistance = new Scale.Fraction(
                0.15,
                "Maximum circle distance for intermediate arcs");

        private final Scale.Fraction arcCheckLength = new Scale.Fraction(
                2,
                "Length checked for extension arc");

        private final Scale.Fraction tangentLength = new Scale.Fraction(
                0.5,
                "Length for checking staff line tangency");

        private final Scale.Fraction sideModelLength = new Scale.Fraction(
                6,
                "Length for side osculatory model");

        private final Scale.Fraction minCircleRadius = new Scale.Fraction(
                0.4,
                "Minimum circle radius for a slur");

        private final Scale.Fraction minSeedCircleRadius = new Scale.Fraction(
                0.3,
                "Minimum circle radius for a slur seed");

        private final Scale.Fraction minSlurWidthLow = new Scale.Fraction(
                0.7,
                "Low minimum width for a slur");

        private final Scale.Fraction minSlurWidthHigh = new Scale.Fraction(
                1.5,
                "High minimum width for a slur");

        private final Scale.Fraction minSlurHeightLow = new Scale.Fraction(
                0.07,
                "Low minimum height for a slur");

        private final Scale.Fraction minSlurHeightHigh = new Scale.Fraction(
                1.0,
                "High minimum height for a slur");

        private final Constant.Double maxArcAngleHigh = new Constant.Double(
                "degree",
                190.0,
                "High maximum angle (in degrees) of slur arc");

        private final Constant.Double maxArcAngleLow = new Constant.Double(
                "degree",
                170.0,
                "Low maximum angle (in degrees) of slur arc");

        private final Constant.Double minAngleFromVerticalLow = new Constant.Double(
                "degree",
                10.0,
                "Low minimum angle (in degrees) between slur and vertical");

        private final Constant.Double minAngleFromVerticalHigh = new Constant.Double(
                "degree",
                25.0,
                "High minimum angle (in degrees) between slur and vertical");

        private final Constant.Ratio quorumRatio = new Constant.Ratio(
                0.5,
                "Minimum length expressed as ratio of longest in clump");

        private final Scale.Fraction minProjection = new Scale.Fraction(
                -1.0,
                "Minimum projection on curve for arc extension");

        private final Scale.Fraction maxRunDistance = new Scale.Fraction(
                0.25,
                "Maximum distance from any run end to curve points");

        private final Constant.Ratio minRunRatio = new Constant.Ratio(
                0.75,
                "Minimum runs count as ratio of slur width");
    }

    //------------//
    // Parameters //
    //------------//
    /**
     * All pre-scaled constants.
     */
    private static class Parameters
    {
        final double similarRadiusRatio;

        final int tangentLength;

        final int sideLength;

        final int arcCheckLength;

        final int arcMinSeedLength;

        final double maxStaffLineDy;

        final double maxIncidence;

        final double maxSlurDistance;

        final double maxLongSlurDistance;

        final int minLongSlurWidth;

        final double maxExtDistance;

        final double minGappedSlurWidth;

        final double minStraightSlurWidth;

        final double maxStraightSagitta;

        final double maxArcsDistance;

        final double minSeedCircleRadius;

        final double minCircleRadius;

        final double minSlurWidthLow;

        final double minSlurWidthHigh;

        final double minSlurHeightLow;

        final double minSlurHeightHigh;

        final double maxArcAngleLow;

        final double maxArcAngleHigh;

        final double minAngleFromVerticalLow;

        final double minAngleFromVerticalHigh;

        final double quorumRatio;

        final double minProjection;

        final double maxRunDistance;

        final double minRunRatio;

        /**
         * Creates a new Parameters object.
         *
         * @param scale the scaling factor
         */
        Parameters (Scale scale)
        {
            similarRadiusRatio = constants.similarRadiusRatio.getValue();
            tangentLength = scale.toPixels(constants.tangentLength);
            sideLength = scale.toPixels(constants.sideModelLength);
            arcCheckLength = scale.toPixels(constants.arcCheckLength);
            arcMinSeedLength = scale.toPixels(constants.arcMinSeedLength);
            maxStaffLineDy = scale.toPixelsDouble(constants.maxStaffLineDy);
            maxIncidence = toRadians(constants.maxIncidence.getValue());
            maxSlurDistance = scale.toPixelsDouble(constants.maxSlurDistance);
            maxLongSlurDistance = scale.toPixelsDouble(constants.maxLongSlurDistance);
            minLongSlurWidth = scale.toPixels(constants.minLongSlurWidth);
            maxExtDistance = scale.toPixelsDouble(constants.maxExtDistance);
            minGappedSlurWidth = scale.toPixelsDouble(constants.minGappedSlurWidth);
            minStraightSlurWidth = scale.toPixelsDouble(constants.minStraightSlurWidth);
            maxStraightSagitta = scale.toPixelsDouble(constants.maxStraightSagitta);
            maxArcsDistance = scale.toPixelsDouble(constants.maxArcsDistance);
            minSeedCircleRadius = scale.toPixelsDouble(constants.minSeedCircleRadius);
            minCircleRadius = scale.toPixelsDouble(constants.minCircleRadius);
            minSlurWidthLow = scale.toPixelsDouble(constants.minSlurWidthLow);
            minSlurWidthHigh = scale.toPixelsDouble(constants.minSlurWidthHigh);
            minSlurHeightLow = scale.toPixelsDouble(constants.minSlurHeightLow);
            minSlurHeightHigh = scale.toPixelsDouble(constants.minSlurHeightHigh);
            maxArcAngleHigh = toRadians(constants.maxArcAngleHigh.getValue());
            maxArcAngleLow = toRadians(constants.maxArcAngleLow.getValue());
            minAngleFromVerticalLow = toRadians(constants.minAngleFromVerticalLow.getValue());
            minAngleFromVerticalHigh = toRadians(constants.minAngleFromVerticalHigh.getValue());
            quorumRatio = constants.quorumRatio.getValue();
            minProjection = scale.toPixelsDouble(constants.minProjection);
            maxRunDistance = scale.toPixelsDouble(constants.maxRunDistance);
            minRunRatio = constants.minRunRatio.getValue();

            if (logger.isDebugEnabled()) {
                new Dumping().dump(this);
            }
        }
    }
}
