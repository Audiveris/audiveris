//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                     T e x t B u i l d e r                                      //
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

import org.audiveris.omr.constant.Constant;
import org.audiveris.omr.constant.ConstantSet;
import org.audiveris.omr.glyph.Glyph;
import org.audiveris.omr.glyph.GlyphIndex;
import org.audiveris.omr.glyph.Shape;
import org.audiveris.omr.glyph.dynamic.CompoundFactory;
import org.audiveris.omr.glyph.dynamic.CompoundFactory.CompoundConstructor;
import org.audiveris.omr.glyph.dynamic.SectionCompound;
import org.audiveris.omr.lag.JunctionRatioPolicy;
import org.audiveris.omr.lag.Section;
import org.audiveris.omr.lag.SectionFactory;
import org.audiveris.omr.math.GeoUtil;
import static org.audiveris.omr.run.Orientation.VERTICAL;
import org.audiveris.omr.sheet.Part;
import org.audiveris.omr.sheet.ProcessingSwitch;
import org.audiveris.omr.sheet.ProcessingSwitches;
import org.audiveris.omr.sheet.Scale;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.sheet.Skew;
import org.audiveris.omr.sheet.Staff;
import org.audiveris.omr.sheet.SystemInfo;
import org.audiveris.omr.sheet.SystemManager;
import org.audiveris.omr.sheet.grid.LineInfo;
import org.audiveris.omr.sig.SIGraph;
import org.audiveris.omr.sig.inter.BeatUnitInter;
import org.audiveris.omr.sig.inter.ChordNameInter;
import org.audiveris.omr.sig.inter.LyricItemInter;
import org.audiveris.omr.sig.inter.LyricLineInter;
import org.audiveris.omr.sig.inter.MetronomeInter;
import org.audiveris.omr.sig.inter.SentenceInter;
import org.audiveris.omr.sig.inter.WordInter;
import static org.audiveris.omr.text.TextRole.ChordName;
import static org.audiveris.omr.text.TextRole.Lyrics;
import static org.audiveris.omr.text.TextRole.Metronome;
import org.audiveris.omr.text.tesseract.TesseractOCR;
import org.audiveris.omr.util.Navigable;
import org.audiveris.omr.util.Pair;
import org.audiveris.omr.util.StopWatch;
import org.audiveris.omr.util.Translator;
import org.audiveris.omr.util.VerticalSide;
import static org.audiveris.omr.util.VerticalSide.BOTTOM;
import static org.audiveris.omr.util.VerticalSide.TOP;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ij.process.ByteProcessor;

import java.awt.Point;
import java.awt.Rectangle;
import java.awt.geom.Area;
import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;

/**
 * Class <code>TextBuilder</code> works at system level, providing features to check, build
 * and reorganize text items, including interacting with the OCR engine.
 * <p>
 * This builder can operate in 4 different modes:
 * <ol>
 * <li><b>Free mode</b>: Engine mode, text role can be any role, determined by heuristics.
 * <br>
 * <code>shape == null;</code>
 * <li><b>Manual as lyrics</b>: Manual mode, for which text role is imposed as lyrics.
 * <br>
 * <code>shape == LYRICS</code>
 * <li><b>Manual as metronome</b>: Manual mode, for which text role is imposed as metronome.
 * <br>
 * <code>shape == METRONOME</code>
 * <li><b>Manual as plain text</b>: Manual mode, for which text role can be anything, except lyrics
 * and metronome.
 * <br>
 * <code>shape == TEXT</code>
 * </ol>
 *
 * @author Hervé Bitteur
 */
public class TextBuilder
{
    //~ Static fields/initializers -----------------------------------------------------------------

    private static final Constants constants = new Constants();

    private static final Logger logger = LoggerFactory.getLogger(TextBuilder.class);

    private static final Translator ct = new Translator();

    //~ Instance fields ----------------------------------------------------------------------------

    /** Related system. */
    @Navigable(false)
    private final SystemInfo system;

    /** Related sheet. */
    @Navigable(false)
    private final Sheet sheet;

    /** Global scale. */
    private final Scale scale;

    /** Global skew. */
    private final Skew skew;

    /** Set of text lines. */
    private final Set<TextLine> textLines = new LinkedHashSet<>();

    /** Shape specification. */
    private final Shape shape;

    /** Maximum acceptable vertical shift between line chunks. */
    private final int maxLineDy;

    /** Map with key as staff pair and value as lines partition. */
    private final Map<Pair<Staff>, Pair<List<TextLine>>> gutterMap = new HashMap<>();

    //~ Constructors -------------------------------------------------------------------------------

    /**
     * Creates a new TextBuilder object, in either engine or manual mode.
     *
     * @param system the related system
     * @param shape  null for any role (engine) or specifically TEXT, LYRICS, METRONOME (manual)
     */
    public TextBuilder (SystemInfo system,
                        Shape shape)
    {
        this.system = system;
        this.shape = shape;

        sheet = system.getSheet();
        scale = sheet.getScale();
        skew = sheet.getSkew();
        maxLineDy = scale.toPixels(constants.maxLineDy);
    }

    //~ Methods ------------------------------------------------------------------------------------

    //    //----------------//
    //    // adjustFontSize //
    //    //----------------//
    //    private void adjustFontSize (List<TextLine> lines)
    //    {
    //        for (Iterator<TextLine> it = lines.iterator(); it.hasNext();) {
    //            TextLine line = it.next();
    //
    //            for (Iterator<TextWord> itw = line.getWords().iterator(); itw.hasNext();) {
    //                TextWord word = itw.next();
    //
    //                if (!word.isDashed()) {
    //                    boolean ok = word.adjustFontSize();
    //
    //                    if (!ok) {
    //                        itw.remove();
    //                    }
    //                }
    //            }
    //
    //            if (line.getWords().isEmpty()) {
    //                it.remove();
    //            }
    //        }
    //    }

    //-------------//
    // adjustLines //
    //-------------//
    private void adjustLines (List<TextLine> lines)
    {
        for (TextLine line : lines) {
            for (TextWord word : line.getWords()) {
                word.adjust(scale);
            }
        }
    }

    //-----------------//
    // createMetronome //
    //-----------------//
    /**
     * Create a metronome mark out of the provided line.
     * <p>
     * In engine mode, a line with no beat unit recognized, such as "Coda: 2 fois", is not a
     * metronome mark and is thus kept as a mere direction.
     *
     * @param line         the provided text line, its role may get modified
     * @param createdWords (output) the words created for a metronome mark
     * @return the created sentence
     */
    private SentenceInter createMetronome (TextLine line,
                                           List<WordInter> createdWords)
    {
        final MetronomeInter metro = MetronomeInter.create(line, system, false, createdWords);

        if (isManual() || createdWords.stream().anyMatch(w -> w instanceof BeatUnitInter)) {
            return metro;
        }

        createdWords.clear();
        line.setRole(TextRole.Direction);

        return SentenceInter.create(line);
    }

    //--------------------//
    // createSystemInters //
    //--------------------//
    /**
     * Allocate corresponding inters based on the role for each text line.
     */
    private void createSystemInters ()
    {
        final SIGraph sig = system.getSig();

        for (TextLine line : textLines) {
            final List<WordInter> createdWords = new ArrayList<>();

            if (line.getRole() == null) {
                line.setRole(TextRole.UnknownRole); // Role guess failed or gave nothing
            }

            final SentenceInter sentence = switch (line.getRole()) {
                case Lyrics -> LyricLineInter.create(line);
                case ChordName -> ChordNameInter.create(line);
                case Metronome -> createMetronome(line, createdWords);
                default -> SentenceInter.create(line);
            };
            final TextRole role = line.getRole();

            // Related staff (can still be modified later)
            Staff staff = line.getStaff();

            if (staff != null) {
                sentence.setStaff(staff);
            } else {
                staff = sentence.assignStaff(system, line.getLocation());
            }

            if (staff != null) {
                // Create word inters
                for (TextWord word : line.getWords()) {
                    switch (role) {
                        case Lyrics -> {
                            final WordInter prev = createdWords.isEmpty() ? null
                                    : createdWords.get(createdWords.size() - 1);
                            final List<LyricItemInter> ws = LyricItemInter.createValid(word, prev);
                            for (WordInter w : ws) {
                                createdWords.add(w);
                            }
                        }
                        case ChordName -> {
                            final WordInter w = ChordNameInter.createValid(word);
                            if (w != null) {
                                createdWords.add(w);
                            }
                        }
                        case Metronome -> {} // Already performed at MetronomeInter creation
                        default -> {
                            final WordInter w = new WordInter(word);
                            createdWords.add(w);
                        }
                    }
                }

                // Populate sig
                sig.addVertex(sentence);
                createdWords.forEach(w -> {
                    w.setStaff(sentence.getStaff());
                    sig.addVertex(w);
                    sentence.addMember(w);
                });
            }
        }
    }

    //------//
    // dump //
    //------//
    private void dump (String title,
                       List<TextLine> lines,
                       boolean withWords)
    {
        TextLine.dump("System#" + system.getId() + " --- " + title, lines, withWords);
    }

    //----------------------//
    // extractDynamicsLines //
    //----------------------//
    /**
     * Extract from the provided long lines the words that describe a change in dynamics,
     * and that would get lost otherwise.
     * <p>
     * These are words such as "cresc." in a line considered as lyrics, and, whatever the line role,
     * words printed as separate syllables, as in "cre - scen - do".
     *
     * @param longLines (input/output) the long lines, with their role
     * @return the extracted lines, with Direction role
     */
    private List<TextLine> extractDynamicsLines (List<TextLine> longLines)
    {
        final List<TextLine> extracted = new ArrayList<>();

        for (Iterator<TextLine> it = longLines.iterator(); it.hasNext();) {
            final TextLine line = it.next();
            final List<TextWord> others = new ArrayList<>(line.getWords());
            final List<List<TextWord>> found = new ArrayList<>();

            for (int i = 0; i < others.size(); i++) {
                final List<TextWord> words = getDynamicsWords(line, others, i);

                if (words != null) {
                    found.add(new ArrayList<>(words));
                    i = others.indexOf(words.get(0)) - 1;
                    words.clear(); // This removes them from others
                }
            }

            // With several other words, these are actual lyrics, perhaps about a crescendo
            if (found.isEmpty() || (line.isLyrics() && (others.stream().filter(
                    w -> DynamicsWord.lettersOf(w.getValue()).length() > 2)
                    .count() > constants.maxOtherWords.getValue()))) {
                continue;
            }

            for (List<TextWord> words : found) {
                line.removeWords(words);

                final TextLine dynamicsLine = new TextLine(sheet, words);
                dynamicsLine.setRole(TextRole.Direction);
                dynamicsLine.recutStandardWords();
                extracted.add(dynamicsLine);
                logger.debug("Dynamics {}", dynamicsLine);
            }

            // Signs such as "mf" are left to the symbols step
            if (line.getWords().stream().allMatch(w -> DynamicsWord.isSign(w.getValue()))) {
                it.remove();
            } else {
                guessRole(line);
            }
        }

        return extracted;
    }

    //-----------//
    // findBreak //
    //-----------//
    /**
     * Find the index of the breaking line, if any, between upper and lower systems.
     *
     * @param line1 last line of upper staff
     * @param dy1   ordinate extension of core music items in upper system
     * @param line2 first line of lower staff
     * @param dy2   ordinate extension of core music items in lower system
     * @param lines the sequence of gutter lines to check
     * @return the index of breaking line or -1 if not found
     */
    private int findBreak (LineInfo line1,
                           int dy1,
                           LineInfo line2,
                           int dy2,
                           List<TextLine> lines)
    {
        if (lines.isEmpty()) {
            return -1;
        }

        // Compute the sequence of vertical gaps
        final double[] gaps = new double[lines.size() + 1];
        Point2D prevBottom = null;
        int i;

        for (i = 0; i < lines.size(); i++) {
            TextLine line = lines.get(i);
            Point2D top = line.getDeskewedExtremum(TOP, skew);
            Point2D bottom = line.getDeskewedExtremum(BOTTOM, skew);

            if (i == 0) {
                // Gap from upper system core limit
                Point2D p1 = skew.skewed(top);
                gaps[i] = p1.getY() - (line1.yAt(p1.getX()) + dy1);
            } else {
                // Gap from previous sentence
                gaps[i] = top.getY() - prevBottom.getY();
            }

            prevBottom = bottom;
        }

        // Gap to lower system core limit
        Point2D p2 = skew.skewed(prevBottom);
        gaps[i] = line2.yAt(p2.getX()) - dy2 - p2.getY();

        // Now pickup the largest gap
        double breakDy = Double.MIN_VALUE;
        int breakIndex = -1;

        for (i = 0; i < gaps.length; i++) {
            double dy = gaps[i];

            if (breakDy <= dy) {
                breakDy = dy;
                breakIndex = i;
            }
        }

        logger.trace("gaps:{} breakIndex:{}", gaps, breakIndex);

        return breakIndex;
    }

    //------------------//
    // getDynamicsWords //
    //------------------//
    /**
     * Report the words, if any, that make a dynamics word starting at the provided index,
     * together with the close words that go with it, as in "poco a poco cresc.".
     *
     * @param line  the line which contains the words
     * @param words the words to browse
     * @param first index of the first word to use
     * @return the live sub-list of words found, or null
     */
    private List<TextWord> getDynamicsWords (TextLine line,
                                             List<TextWord> words,
                                             int first)
    {
        // Longest sequence that makes a dynamics word
        final StringBuilder sb = new StringBuilder();
        int end = -1;

        for (int i = first; i < words.size(); i++) {
            final String letters = DynamicsWord.lettersOf(words.get(i).getValue());

            if (letters.isEmpty() && (i == first)) {
                return null;
            }

            sb.append(letters);

            if (sb.length() > DynamicsWord.MAX_LENGTH) {
                break;
            }

            if (!letters.isEmpty() && (DynamicsWord.of(sb.toString()) != null)) {
                end = i + 1;
            }
        }

        // The other roles are correct for a word not split into syllables
        if ((end == -1) || ((end == first + 1) && !line.isLyrics())) {
            return null;
        }

        // Include the close words on both sides, but not a dynamics sign such as "mf"
        final int maxGap = line.selectWordGap(scale);
        int start = first;
        int stop = end;

        while ((start > 0) && !DynamicsWord.isSign(words.get(start - 1).getValue())
                && (GeoUtil.xGap(
                        words.get(start - 1).getBounds(),
                        words.get(start).getBounds()) <= maxGap)) {
            start--;
        }

        while ((stop < words.size()) && !DynamicsWord.isSign(words.get(stop).getValue())
                && (GeoUtil.xGap(
                        words.get(stop - 1).getBounds(),
                        words.get(stop).getBounds()) <= maxGap)) {
            stop++;
        }

        final boolean isMusical = DynamicsWord.areModifiers(words.subList(start, first))
                && DynamicsWord.areModifiers(words.subList(end, stop));

        return isMusical ? words.subList(start, stop) : null;
    }

    //----------------//
    // getGutterLines //
    //----------------//
    /**
     * Among the provided lines, retrieve the ones that are located in gutter area.
     *
     * @param lines  the provided lines
     * @param gutter the gutter area
     * @return the lines in gutter
     */
    private List<TextLine> getGutterLines (List<TextLine> lines,
                                           Area gutter)
    {
        final List<TextLine> found = new ArrayList<>();

        for (TextLine line : lines) {
            final Point2D center = line.getCenter2D();

            if (gutter.contains(center)) {
                found.add(line);
            }
        }

        return found;
    }

    //-------------//
    // getSections //
    //-------------//
    /**
     * Build all the system sections that could be part of OCR'd items.
     *
     * @param buffer the pixel buffer used by OCR
     * @param lines  the text lines kept
     * @return the collection of candidate sections
     */
    private List<Section> getSections (ByteProcessor buffer,
                                       List<TextLine> lines)
    {
        SectionFactory factory = new SectionFactory(VERTICAL, JunctionRatioPolicy.DEFAULT);
        List<Section> allSections = new ArrayList<>();

        for (TextLine line : lines) {
            for (TextWord word : line.getWords()) {
                Rectangle roi = word.getBounds();
                List<Section> wordSections = factory.createSections(buffer, roi);
                allSections.addAll(wordSections);
            }
        }

        return allSections;
    }

    //---------------------//
    // getSystemValidLines //
    //---------------------//
    /**
     * Among the lines OCR'd from whole sheet, select the ones that could belong to our
     * system and considered as valid.
     * <p>
     * Sheet lines are deep-copied to system lines.
     *
     * @param sheetLines sheet collection of raw OCR'd lines
     * @return the relevant system lines, duly validated
     */
    private List<TextLine> getSystemValidLines (List<TextLine> sheetLines)
    {
        final List<TextLine> systemLines = new ArrayList<>();
        final Area area = system.getArea();
        final Rectangle areaBounds = area.getBounds();

        for (TextLine sheetLine : sheetLines) {
            if (areaBounds.intersects(sheetLine.getBounds())) {
                final TextLine line = new TextLine(sheet);

                for (TextWord sheetWord : sheetLine.getWords()) {
                    final Rectangle wordBox = sheetWord.getBounds();

                    if (area.contains(wordBox)) {
                        line.appendWord(sheetWord.copy()); // Deep copy
                    }
                }

                if (!line.getWords().isEmpty()) {
                    systemLines.add(line);
                }
            }
        }

        adjustLines(systemLines);
        purgeInvalidLines(systemLines);
        Collections.sort(systemLines, TextLine.byOrdinate(skew));

        return systemLines;
    }

    //----------------//
    // guessLongRoles //
    //----------------//
    /**
     * Assign suitable TextRole to each of the provided long lines.
     *
     * @param longLines the long lines to process
     */
    private void guessLongRoles (List<TextLine> longLines)
    {
        for (TextLine line : longLines) {
            guessRole(line);

            if (logger.isTraceEnabled()) {
                logger.info(String.format("long %16s %s", line.getRole(), line));
            }
        }
    }

    //-----------//
    // guessRole //
    //-----------//
    /**
     * Try to assign a role to the provided line.
     *
     * @param line the line to check
     */
    private void guessRole (TextLine line)
    {
        try {
            line.setRole(switch (shape) {
                case null -> TextRole.guess(line, system, true, true); // Engine mode
                case LYRICS -> TextRole.Lyrics;
                case METRONOME -> TextRole.Metronome;
                case TEXT -> TextRole.guess(line, system, false, false);
                default -> null; // To keep the compiler happy.
            });
        } catch (Exception ex) {
            logger.warn(ct.trans("error.in.for", "guessRole", line, ex), ex);
        }
    }

    //----------//
    // isManual //
    //----------//
    /**
     * Report whether TextBuilder is working in manual mode.
     *
     * @return true if manual mode
     */
    private boolean isManual ()
    {
        return shape != null;
    }

    //-----------------//
    // lookupLyricLine //
    //-----------------//
    /**
     * Look for an existing lyric line that a lyric item at provided baseline location
     * should join.
     * <p>
     * This method is called in manual mode only.
     *
     * @param baseLocation baseline location for a new text line
     * @return the lyric line to join, if any
     */
    public LyricLineInter lookupLyricLine (Point2D baseLocation)
    {
        final double newY = skew.deskewed(baseLocation).getY();
        final List<LyricLineInter> lines = system.getLyricLines();

        // Find closest line, ordinatewise
        double bestDy = Double.MAX_VALUE;
        LyricLineInter bestLine = null;

        for (LyricLineInter line : lines) {
            final double y = skew.deskewed(line.getLocation()).getY();
            final double dy = Math.abs(y - newY);

            if (bestDy > dy) {
                bestDy = dy;
                bestLine = line;
            }
        }

        // Check we are compatible with this closest line
        if (bestDy <= maxLineDy) {
            return bestLine;
        }

        return null;
    }

    //-----------//
    // mapGlyphs //
    //-----------//
    /**
     * By searching through the provided sections, build one glyph for each word and
     * one sentence for each line.
     * Build also one glyph per word char, to allow manual re-assignment. TODO: still useful?
     *
     * @param lines       the (relative) lines (and contained words) to be mapped
     * @param allSections the population of (relative) sections to browse
     * @param offset      offset to be applied on sections
     */
    private void mapGlyphs (List<TextLine> lines,
                            Collection<Section> allSections,
                            Point offset)
    {
        logger.trace("mapGlyphs");

        final int dx = (offset != null) ? offset.x : 0;
        final int dy = (offset != null) ? offset.y : 0;
        final GlyphIndex glyphIndex = sheet.getGlyphIndex();
        final int interline = sheet.getInterline();
        final CompoundConstructor constructor = new SectionCompound.Constructor(interline);

        for (TextLine line : lines) {
            logger.trace("  mapping {}", line);

            // Browse all words, starting by shorter ones
            List<TextWord> toRemove = new ArrayList<>();
            List<TextWord> sortedWords = new ArrayList<>(line.getWords());
            Collections.sort(sortedWords, TextWord.bySize);

            for (TextWord word : sortedWords) {
                // Isolate proper word glyph from its enclosed sections
                SortedSet<Section> wordSections = retrieveSections(
                        word.getChars(),
                        allSections,
                        offset);

                if (!wordSections.isEmpty()) {
                    SectionCompound compound = CompoundFactory.buildCompound(
                            wordSections,
                            constructor);
                    Glyph rel = compound.toGlyph(null);
                    Glyph wordGlyph = glyphIndex.registerOriginal(
                            new Glyph(rel.getLeft() + dx, rel.getTop() + dy, rel.getRunTable()));

                    // Link TextWord -> Glyph
                    word.setGlyph(wordGlyph);

                    if (word.isVip()) {
                        line.setVip(true);
                    }

                    if (word.isVip()) {
                        logger.info("    mapped {}", word);
                    } else {
                        logger.trace("    mapped {}", word);
                    }
                } else if (!word.isAdjusted()) {
                    logger.trace("No section found for {}", word);
                    toRemove.add(word);
                }
            }

            // Purge words if any
            line.removeWords(toRemove);

            if (!line.getWords().isEmpty()) {
                textLines.add(line);
            }
        }
    }

    //---------------//
    // mapLyricLines //
    //---------------//
    /**
     * Map each lyric line to proper staff.
     *
     * @param longLines the long lines (both lyric and standard)
     */
    private void mapLyricLines (List<TextLine> longLines)
    {
        final ProcessingSwitches switches = sheet.getStub().getProcessingSwitches();
        final boolean aboveAllowed = switches.getValue(ProcessingSwitch.lyricsAboveStaff);

        for (TextLine line : longLines) {
            if (line.getRole() != TextRole.Lyrics) {
                continue;
            }

            final Point2D center = line.getCenter2D();
            Staff staff = null;

            final Staff staffAbove = system.getStaffAtOrAbove(center);
            final Staff staffBelow = system.getStaffAtOrBelow(center);

            if (staffAbove == null) {
                staff = staffBelow;
            }

            if (staffBelow == null) {
                staff = staffAbove;
            }

            if ((staffAbove != null) && (staffBelow != null)) {
                if (!aboveAllowed || (staffAbove.getPart() == staffBelow.getPart())) {
                    staff = staffAbove;
                } else {
                    // Use partition of the gutter between the 2 parts
                    final Pair<Staff> staffPair = new Pair<>(staffAbove, staffBelow);
                    final Pair<List<TextLine>> linePartition = gutterMap.get(staffPair);

                    if (linePartition.two.contains(line)) {
                        staff = staffBelow;
                    } else {
                        staff = staffAbove;
                    }
                }
            }

            line.setStaff(staff);
        }
    }

    //-------------//
    // mergeChunks //
    //-------------//
    /**
     * Merge line chunks horizontally
     *
     * @param chunks the (sub) lines to merge
     * @return the resulting merged line
     */
    private TextLine mergeChunks (List<TextLine> chunks)
    {
        TextLine line;
        Collections.sort(chunks, TextLine.byAbscissa(skew));

        if (chunks.size() == 1) {
            line = chunks.get(0);
        } else {
            if (logger.isTraceEnabled()) {
                for (TextLine chunk : chunks) {
                    logger.trace("   chunk {}", chunk);
                }
            }

            line = mergeLines(chunks);

            if (line.isVip() || logger.isTraceEnabled()) {
                logger.info("      merge result {}", line);
            }
        }

        return line;
    }

    //------------//
    // mergeLines //
    //------------//
    /**
     * Merge a sequence of TextLine instances into a single instance.
     *
     * @param lines the lines to merge
     * @return a single TextLine
     */
    private TextLine mergeLines (List<TextLine> lines)
    {
        List<TextWord> words = new ArrayList<>();

        for (TextLine line : lines) {
            line.setProcessed(true);
            words.addAll(line.getWords());
        }

        Collections.sort(words, TextWord.byAbscissa);

        return new TextLine(sheet, words);
    }

    //---------------//
    // mergeRawLines //
    //---------------//
    /**
     * Gather the provided raw lines into long lines, based on their ordinate.
     *
     * @param rawLines collection of raw OCR'd lines
     * @return resulting long lines
     */
    private List<TextLine> mergeRawLines (List<TextLine> rawLines)
    {
        final List<TextLine> longLines = new ArrayList<>();
        Collections.sort(rawLines, TextLine.byOrdinate(skew));

        final List<TextLine> chunks = new ArrayList<>();
        double lastY = 0;

        for (TextLine line : rawLines) {
            double y = line.getDskOrigin(skew).getY();

            if (chunks.isEmpty()) {
                chunks.add(line);
            } else if ((y - lastY) <= maxLineDy) {
                // Compatible line
                chunks.add(line);
            } else {
                // Non compatible line

                // Complete pending chunks, if any
                if (!chunks.isEmpty()) {
                    longLines.add(mergeChunks(chunks));
                }

                // Start a new collection of chunks
                chunks.clear();
                chunks.add(line);
            }

            lastY = y;
        }

        // Complete pending chunks, if any
        if (!chunks.isEmpty()) {
            longLines.add(mergeChunks(chunks));
        }

        return longLines;
    }

    //--------------------//
    // mergeStandardLines //
    //--------------------//
    /**
     * For standard lines, separate lines with similar ordinate and small abscissa gap
     * trigger a line merge.
     *
     * @param oldStandards collection of standard candidates
     * @return resulting standard lines
     */
    private List<TextLine> mergeStandardLines (List<TextLine> oldStandards)
    {
        logger.trace("mergeStandardLines");
        Collections.sort(oldStandards, TextLine.byOrdinate(skew));

        for (TextLine current : oldStandards) {
            current.setProcessed(false);

            TextLine candidate = current;

            CandidateLoop:
            while (true) {
                final Rectangle candidateBounds = candidate.getDeskewedCore(skew);

                final Rectangle candidateFatBox = new Rectangle(candidateBounds);
                candidateFatBox.grow(candidate.selectWordGap(scale), maxLineDy);

                TrunksLoop:
                for (TextLine trunk : oldStandards) {
                    if (trunk == current) {
                        break CandidateLoop;
                    }

                    if ((trunk != candidate) && !trunk.isProcessed()) {
                        Rectangle trunkBounds = trunk.getDeskewedCore(skew);

                        if (trunkBounds.intersects(candidateFatBox)) {
                            // Check actual dx between trunk & candidate (trunk may be a chordName)
                            int gap = GeoUtil.xGap(trunkBounds, candidateBounds);

                            if (gap > trunk.selectWordGap(scale)) {
                                continue;
                            }

                            if (candidate.isVip() || trunk.isVip() || logger.isTraceEnabled()) {
                                logger.info("  merging {} into {}", candidate, trunk);
                            }

                            trunk.addWords(candidate.getWords());
                            guessRole(trunk);
                            candidate.setProcessed(true);
                            candidate = trunk;

                            break;
                        }
                    }
                }
            }
        }

        // Remove unavailable lines
        List<TextLine> newStandards = new ArrayList<>();

        for (TextLine line : oldStandards) {
            if (!line.isProcessed()) {
                guessRole(line);
                newStandards.add(line);
            }
        }

        return newStandards;
    }

    //----------------//
    // partitionLines //
    //----------------//
    /**
     * Given two consecutive staves, partition the provided list of lines between those
     * that relate to upper staff and those that relate to lower staff.
     *
     * @param staff1 upper staff
     * @param staff2 lower staff
     * @param lines  list of lines to partition
     * @return the 2 sub-lists
     */
    private Pair<List<TextLine>> partitionLines (Staff staff1,
                                                 Staff staff2,
                                                 List<TextLine> lines)
    {
        final LineInfo staffLine1 = staff1.getLastLine();
        final LineInfo staffLine2 = staff2.getFirstLine();
        final List<TextLine> gutterLines = new ArrayList<>();

        // Pick up only the lines located below upper staff and above lower staff
        for (TextLine line : lines) {
            Point2D center = line.getCenter2D();
            double y1 = staffLine1.yAt(center.getX());

            if (y1 > center.getY()) {
                continue;
            }

            double y2 = staffLine2.yAt(center.getX());

            if (y2 < center.getY()) {
                continue;
            }

            gutterLines.add(line);
        }

        final int margin1 = staff1.getPart().getCoreMargin(BOTTOM);
        final int margin2 = staff2.getPart().getCoreMargin(TOP);
        int bi = findBreak(staffLine1, margin1, staffLine2, margin2, gutterLines);

        if (bi == -1) {
            return null;
        }

        return new Pair<>(gutterLines.subList(0, bi), gutterLines.subList(bi, gutterLines.size()));
    }

    //--------------------//
    // partitionPartLines //
    //--------------------//
    /**
     * Partition lines for all inter-part gutters in the system
     *
     * @param longLines the lines to partition
     */
    private void partitionPartLines (List<TextLine> longLines)
    {
        final List<Part> parts = system.getParts();

        for (int ip = 1; ip < parts.size(); ip++) {
            final Part part1 = parts.get(ip - 1);
            final Staff staff1 = part1.getLastStaff();

            final Part part2 = parts.get(ip);
            final Staff staff2 = part2.getFirstStaff();

            final Pair<Staff> staffPair = new Pair<>(staff1, staff2);
            final Pair<List<TextLine>> linePartitions = partitionLines(staff1, staff2, longLines);

            gutterMap.put(staffPair, linePartitions);
        }
    }

    //---------------//
    // processBuffer //
    //---------------//
    /**
     * Process the (relative) lines OCR'd from the provided buffer,
     * mapping them to the underlying glyphs and translating them to absolute coordinates.
     * <p>
     * The instance 'shape' element is not null and is LYRICS, METRONOME or TEXT.
     *
     * @param buffer      the pixel buffer
     * @param bufferLines the raw OCR'd lines, relative to buffer origin
     * @param offset      buffer top left corner (with respect to sheet origin)
     * @return the final absolute text lines, ready to be inserted in sig
     */
    public List<TextLine> processBuffer (ByteProcessor buffer,
                                         List<TextLine> bufferLines,
                                         Point offset)
    {
        // Pre-assign text role as lyrics?
        if (shape == Shape.LYRICS) {
            for (TextLine line : bufferLines) {
                line.setRole(TextRole.Lyrics); // Here, lyrics role is certain!
            }
        }

        final List<Section> relativeSections = getSections(buffer, bufferLines);
        mapGlyphs(bufferLines, relativeSections, offset);

        // Translate to absolute coordinates
        for (TextLine glyphLine : bufferLines) {
            glyphLine.translate(offset.x, offset.y);
        }

        bufferLines = recomposeLines(bufferLines);

        return bufferLines;
    }

    //---------------//
    // processSystem //
    //---------------//
    /**
     * Retrieve the system-relevant lines, among all the lines OCR'd at sheet level.
     * <p>
     * We may have lines that belong to the system above and lines that belong to the system below.
     * We try to filter them out immediately.
     *
     * @param buffer     the (sheet) pixel buffer
     * @param sheetLines the sheet raw OCR'd lines
     */
    public void processSystem (ByteProcessor buffer,
                               List<TextLine> sheetLines)
    {
        logger.trace("processSystem #{}", system.getId());

        final StopWatch watch = new StopWatch("Texts processSystem #" + system.getId());
        watch.start("retrieveRawLines");

        final List<TextLine> validLines = getSystemValidLines(sheetLines);

        // Gather rawLines into long lines
        watch.start("longLines");

        final List<TextLine> longLines = mergeRawLines(validLines);

        if (logger.isTraceEnabled()) {
            dump("longLines", longLines, false);
        }

        // Discard lines that pertain to a system above or to a system below
        purgeExternalLines(longLines);

        // Partition lines between parts of the system
        partitionPartLines(longLines);

        // Assign a role to each long line
        guessLongRoles(longLines);

        // Set apart dynamics words, such as "cresc." or "cre - scen - do"
        final List<TextLine> dynamicsLines = extractDynamicsLines(longLines);

        // Assign each lyric line to proper staff
        mapLyricLines(longLines);

        // Separate additional work on lyric lines and on standard lines
        watch.start("recomposeLines");

        final List<TextLine> lines = recomposeLines(longLines);
        lines.addAll(dynamicsLines);

        // Retrieve candidate sections (not the usual horizontal or vertical sheet sections)
        watch.start("getSections");

        final List<Section> relSections = getSections(buffer, lines);

        // Map words to section-based glyphs
        watch.start("mapGlyphs");
        mapGlyphs(lines, relSections, null);

        // Allocate corresponding inters based on role
        // - Sentences of Words (or of one ChordName)
        // - LyricLines of LyricItems
        watch.start("createInters");
        createSystemInters();

        watch.start("numberLyricLines()");
        system.numberLyricLines();

        if (constants.printWatch.isSet()) {
            watch.print();
        }

        if (logger.isDebugEnabled()) {
            dump("Retrieved lines", lines, true);
        }
    }

    //--------------------//
    // purgeExternalLines //
    //--------------------//
    /**
     * Purge the provided sequence of long lines of the lines that pertain to system(s)
     * above or system(s) below the current system.
     *
     * @param lines the list of lines to purge
     */
    private void purgeExternalLines (List<TextLine> lines)
    {
        final SystemManager systemMgr = sheet.getSystemManager();

        for (VerticalSide side : VerticalSide.values()) {
            for (SystemInfo alien : systemMgr.verticalNeighbors(system, side)) {
                purgeGutter(
                        lines,
                        side,
                        (side == TOP) ? alien : system, // Upper
                        (side == TOP) ? system : alien); // Lower
            }
        }
    }

    //-------------//
    // purgeGutter //
    //-------------//
    /**
     * Purge the gutter area located between provided upper system1 and lower system2,
     * of the external lines on provided side.
     *
     * @param lines   the lines to purge
     * @param side    TOP to purge above, BOTTOM to purge below
     * @param system1 upper system
     * @param system2 lower system
     */
    private void purgeGutter (List<TextLine> lines,
                              VerticalSide side,
                              SystemInfo system1,
                              SystemInfo system2)
    {
        // Retrieve lines located in the gutter area
        final Area gutter = new Area(system1.getArea());
        gutter.intersect(system2.getArea());

        final List<TextLine> gutterLines = getGutterLines(lines, gutter);

        final Staff staff1 = system1.getLastStaff();
        final Staff staff2 = system2.getFirstStaff();

        final Pair<List<TextLine>> linesPair = partitionLines(staff1, staff2, gutterLines);

        if (linesPair != null) {
            final List<TextLine> toRemove = (side == TOP) ? linesPair.one : linesPair.two;

            if (logger.isTraceEnabled()) {
                dump("Purged " + side, toRemove, false);
            }

            lines.removeAll(toRemove);
        }
    }

    //-------------------//
    // purgeInvalidLines //
    //-------------------//
    /**
     * Purge lines whose validity is not confirmed.
     *
     * @param lines the lines to purge
     */
    private void purgeInvalidLines (List<TextLine> lines)
    {
        for (Iterator<TextLine> it = lines.iterator(); it.hasNext();) {
            final TextLine line = it.next();
            final Point2D origin = line.getBaseline().getP1();
            boolean inSheetHeader = (system.getId() == 1) //
                    && (origin.getY() < system.getFirstStaff().getFirstLine().yAt(origin.getX()));

            String reason = line.checkValidity(inSheetHeader);

            if (reason != null) {
                line.setProcessed(true);

                if (logger.isTraceEnabled()) {
                    logger.info("  {} {}", reason, line);

                    for (TextWord word : line.getWords()) {
                        logger.trace("    {}", word);
                    }
                }

                it.remove();
            }
        }
    }

    //----------------//
    // recomposeLines //
    //----------------//
    /**
     * Check and modify the provided raw TextLine instances for correct composition.
     * <ul>
     * <li>Except for lyrics line, a too large inter-word gap triggers a line split</li>
     * <li>A too large inter-char gap triggers a word split</li>
     * <li>A too small inter-word gap triggers a word merge</li>
     * <li>For lyrics, a separation character triggers a word split into syllables</li>
     * </ul>
     * If this TextBuilder operates with a null or TEXT shape, the role of each line is guessed.
     *
     * @param longLines the lines to process
     * @return the sequence of re-composed lines
     */
    private List<TextLine> recomposeLines (Collection<TextLine> longLines)
    {
        logger.trace("System#{} recomposeLines", system.getId());

        // Separate lyrics and standard (perhaps long) lines, based on their roles
        List<TextLine> standards = new ArrayList<>();
        final List<TextLine> lyrics = new ArrayList<>();
        separatePopulations(longLines, standards, lyrics);

        // Process lyrics
        if (!lyrics.isEmpty()) {
            if (!isManual()) {
                purgeInvalidLines(lyrics);
            }

            logger.trace("splitWords for lyrics");

            for (TextLine line : lyrics) {
                line.splitWords();
            }
        }

        // Process standards
        if (!standards.isEmpty()) {
            standards = splitStandardLines(standards);

            // Reject invalid standard lines
            if (!isManual()) {
                purgeInvalidLines(standards);
            }

            // Recut standard lines
            standards = mergeStandardLines(standards);
            standards = splitStandardLines(standards);

            // Recut standard words
            logger.trace("recutStandardWords");

            for (TextLine line : standards) {
                line.recutStandardWords();
            }
        }

        // Gather and sort all lines (standard & lyrics)
        List<TextLine> allLines = new ArrayList<>();
        allLines.addAll(lyrics);
        allLines.addAll(standards);
        Collections.sort(allLines, TextLine.byOrdinate(skew));

        // Precisely adjust font size for words (dashes excepted)
        ///adjustFontSize(allLines);

        return allLines;
    }

    //------------------//
    // retrieveSections //
    //------------------//
    /**
     * Report the set of sections that relate to the provided collection of TextChar instances.
     *
     * @param chars       the OCR char descriptors
     * @param allSections the candidate sections
     * @param offset      offset to apply to char glyphs before being registered
     * @return the corresponding set of sections
     */
    private SortedSet<Section> retrieveSections (List<TextChar> chars,
                                                 Collection<Section> allSections,
                                                 Point offset)
    {
        final SortedSet<Section> wordSections = new TreeSet<>(Section.byFullAbscissa);
        final CompoundConstructor constructor = new SectionCompound.Constructor(
                sheet.getInterline());

        final int dx = (offset != null) ? offset.x : 0;
        final int dy = (offset != null) ? offset.y : 0;

        for (TextChar charDesc : chars) {
            final Rectangle charBox = charDesc.getBounds();
            final SortedSet<Section> charSections = new TreeSet<>(Section.byFullAbscissa);

            for (Iterator<Section> it = allSections.iterator(); it.hasNext();) {
                // Do we contain a section not (yet) assigned?
                Section section = it.next();

                if (charBox.contains(section.getBounds())) {
                    charSections.add(section);
                    it.remove();
                }
            }

            if (!charSections.isEmpty()) {
                wordSections.addAll(charSections);

                // Register char underlying glyph
                SectionCompound compound = CompoundFactory.buildCompound(charSections, constructor);
                Glyph relGlyph = compound.toGlyph(null);
                Glyph absGlyph = new Glyph(
                        relGlyph.getLeft() + dx,
                        relGlyph.getTop() + dy,
                        relGlyph.getRunTable());
                Glyph charGlyph = sheet.getGlyphIndex().registerOriginal(absGlyph);
                system.addFreeGlyph(charGlyph);
            }
        }

        return wordSections;
    }

    //---------------------//
    // separatePopulations //
    //---------------------//
    /**
     * Separate the provided lines into lyrics lines and standard (non-lyrics) lines.
     *
     * @param lines     (input) the global population
     * @param standards (output) the non-lyrics population
     * @param lyrics    (output) the lyrics population
     */
    private void separatePopulations (Collection<TextLine> lines,
                                      List<TextLine> standards,
                                      List<TextLine> lyrics)
    {
        for (TextLine line : lines) {
            if (line.getValue().trim().isEmpty()) {
                logger.trace("Empty line {}", line);
                line.setProcessed(true);
            } else {
                line.setProcessed(false);

                if (line.getRole() == null) {
                    guessRole(line);
                }

                if (line.isLyrics()) {
                    lyrics.add(line);
                } else {
                    standards.add(line);
                }

                if (logger.isTraceEnabled()) {
                    logger.trace("  raw {}", line);

                    for (TextWord word : line.getWords()) {
                        logger.trace("    {}", word);
                    }
                }
            }
        }
    }

    //--------------------//
    // splitStandardLines //
    //--------------------//
    /**
     * For standard (non-lyrics) lines, a really wide gap between two words indicate
     * the need to split the line in two.
     *
     * @param oldStandards collection of initial standard lines
     * @return resulting standard lines
     */
    private List<TextLine> splitStandardLines (List<TextLine> oldStandards)
    {
        logger.trace("splitStandardLines");
        Collections.sort(oldStandards, TextLine.byOrdinate(skew));

        final List<TextLine> newStandards = new ArrayList<>();

        for (TextLine line : oldStandards) {
            final int maxAbscissaGap = line.selectWordGap(scale); // TODO: should gap depend on font size?
            List<TextWord> words = line.getWords();
            boolean splitting = true;

            while (splitting) {
                splitting = false;

                // Look for huge inter-word gap
                Integer stop = null; // Abscissa at end of previous word

                for (TextWord word : words) {
                    Rectangle bounds = word.getBounds();

                    if (stop != null) {
                        int gap = bounds.x - stop;

                        if (gap > maxAbscissaGap) {
                            int splitPos = words.indexOf(word);
                            List<TextWord> lineWords = words.subList(0, splitPos);
                            TextLine newLine = new TextLine(sheet, lineWords);
                            guessRole(newLine);

                            if (line.isVip() || logger.isTraceEnabled()) {
                                logger.info("  subLine {}", newLine);
                            }

                            newStandards.add(newLine);

                            words = words.subList(splitPos, words.size());
                            splitting = true;

                            break;
                        }
                    }

                    stop = bounds.x + bounds.width;
                }
            }

            // Pending words?
            if (words.size() < line.getWords().size()) {
                TextLine newLine = new TextLine(sheet, words);
                guessRole(newLine);

                if (line.isVip() || logger.isTraceEnabled()) {
                    logger.info("  subLine {}", newLine);
                }

                newStandards.add(newLine);
            } else {
                newStandards.add(line);
            }
        }

        return newStandards;
    }

    //~ Static Methods -----------------------------------------------------------------------------

    //----------------//
    // isMainlyItalic //
    //----------------//
    /**
     * Check whether the (majority of) line is in italic font.
     *
     * @param line the line to check
     * @return true if mainly italics
     */
    public static boolean isMainlyItalic (TextLine line)
    {
        final double minConfidence = TesseractOCR.getInstance().getMinConfidence();
        int reliableWords = 0;
        int italicWords = 0;

        for (TextWord word : line.getWords()) {
            if ((word.getConfidence() >= minConfidence) && (word.getLength() > 1)) {
                reliableWords++;

                if (word.getFontInfo().isItalic) {
                    italicWords++;
                }
            }
        }

        // Check for majority among reliable words
        if (reliableWords != 0) {
            return (italicWords * 2) >= reliableWords;
        } else {
            return false;
        }
    }

    //~ Inner Classes ------------------------------------------------------------------------------

    //-----------//
    // Constants //
    //-----------//
    private static class Constants
            extends ConstantSet
    {
        private final Constant.Boolean printWatch = new Constant.Boolean(
                false,
                "Should we print out the stop watch?");

        private final Scale.Fraction maxLineDy = new Scale.Fraction(
                1.0,
                "Max vertical gap between two line chunks");

        private final Constant.Integer maxOtherWords = new Constant.Integer(
                "words",
                3,
                "Max number of other words in a lyrics line with a dynamics word");
    }
}
