//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                  T e s s e r a c t O r d e r                                   //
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

import org.audiveris.omr.WellKnowns;
import org.audiveris.omr.constant.Constant;
import org.audiveris.omr.constant.ConstantSet;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.text.FontInfo;
import org.audiveris.omr.text.OcrUtil;
import org.audiveris.omr.text.TextChar;
import org.audiveris.omr.text.TextLine;
import org.audiveris.omr.text.TextWord;
import static org.audiveris.omr.text.tesseract.TesseractOCR.LANGUAGE_FILE_EXT;
import static org.audiveris.omr.util.StringUtil.EXTENSION_CHAR;
import static org.audiveris.omr.util.StringUtil.HYPHEN_STRING;
import org.audiveris.omr.util.Translator;

import org.bytedeco.javacpp.BoolPointer;
import org.bytedeco.javacpp.BytePointer;
import org.bytedeco.javacpp.IntPointer;
import org.bytedeco.leptonica.PIX;
import static org.bytedeco.leptonica.global.leptonica.pixDestroy;
import static org.bytedeco.leptonica.global.leptonica.pixReadMemTiff;
import org.bytedeco.tesseract.ResultIterator;
import org.bytedeco.tesseract.TessBaseAPI;
import static org.bytedeco.tesseract.global.tesseract.OEM_LSTM_ONLY;
import static org.bytedeco.tesseract.global.tesseract.OEM_TESSERACT_ONLY;
import static org.bytedeco.tesseract.global.tesseract.RIL_SYMBOL;
import static org.bytedeco.tesseract.global.tesseract.RIL_TEXTLINE;
import static org.bytedeco.tesseract.global.tesseract.RIL_WORD;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.awt.Rectangle;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import javax.imageio.ImageIO;
import javax.imageio.ImageWriter;
import javax.imageio.spi.IIORegistry;
import javax.imageio.stream.ImageOutputStream;

/**
 * Class <code>TesseractOrder</code> carries a processing order submitted to Tesseract OCR
 * library.
 *
 * @author Hervé Bitteur
 */
public class TesseractOrder
{
    //~ Static fields/initializers -----------------------------------------------------------------

    private static final Constants constants = new Constants();

    private static final Logger logger = LoggerFactory.getLogger(TesseractOrder.class);

    private static final Translator ct = new Translator();

    /** To specify UTF-8 encoding. */
    private static final String UTF8 = "UTF-8";

    /** Tesseract variable name for white list. */
    private static final String WHITE_LIST_NAME = "tessedit_char_whitelist";

    /** Tesseract variable name for black list. */
    private static final String BLACK_LIST_NAME = "tessedit_char_blacklist";

    /** To avoid repetitive warnings if OCR binding failed. */
    private static volatile boolean userWarned;

    static {
        IIORegistry registry = IIORegistry.getDefaultInstance();
        registry.registerServiceProvider(
                new com.github.jaiimageio.impl.plugins.tiff.TIFFImageWriterSpi());
        registry.registerServiceProvider(
                new com.github.jaiimageio.impl.plugins.tiff.TIFFImageReaderSpi());
    }

    //~ Instance fields ----------------------------------------------------------------------------

    /** Containing sheet. */
    private final Sheet sheet;

    /** Serial number for this order. */
    private final int serial;

    /** Image label. */
    private final String label;

    /** Should we keep a disk copy of the image?. */
    private final boolean saveImage;

    /** Language(s) specification. */
    private final String langSpec;

    /** Desired handling of layout. */
    private final int segMode;

    /** The dedicated API. */
    private TessBaseAPI api;

    /** The image being processed. */
    private final PIX image;

    //~ Constructors -------------------------------------------------------------------------------

    /**
     * Creates a new TesseractOrder object.
     *
     * @param sheet         the containing sheet
     * @param label         A debugging label (such as sheet name or glyph id)
     * @param serial        A unique id for this order instance
     * @param saveImage     True to keep a disk copy of the image
     * @param langSpec      The language(s) specification
     * @param segMode       The desired page segmentation mode
     * @param bufferedImage The image to process
     * @throws UnsatisfiedLinkError When bridge to C++ could not be loaded
     * @throws IOException          When temporary Tiff buffer failed
     * @throws RuntimeException     When PIX image failed
     */
    public TesseractOrder (Sheet sheet,
                           String label,
                           int serial,
                           boolean saveImage,
                           String langSpec,
                           int segMode,
                           BufferedImage bufferedImage)
            throws UnsatisfiedLinkError, IOException
    {
        this.sheet = sheet;
        this.label = label;
        this.serial = serial;
        this.saveImage = saveImage;
        this.langSpec = langSpec;
        this.segMode = segMode;

        // Build a PIX from the image provided
        final ByteBuffer buf = toTiffBuffer(bufferedImage);
        buf.position(0);
        image = pixReadMemTiff(buf, buf.capacity(), 0);

        if (image == null) {
            logger.warn(ct.trans("invalid.image", label));
            throw new RuntimeException("Invalid image");
        }
    }

    //~ Methods ------------------------------------------------------------------------------------

    //--------//
    // finish //
    //--------//
    /**
     * Convenient way to cleanup Tesseract resources while ending the current processing
     *
     * @param lines the lines found, if any
     * @return the lines found, if nay
     */
    private List<TextLine> finish (List<TextLine> lines)
    {
        if (image != null) {
            pixDestroy(image);
        }

        if (api != null) {
            api.End();
        }

        return lines;
    }

    //-------------//
    // getBaseline //
    //-------------//
    /**
     * Report the baseline of the provided OCR'd item.
     *
     * @param rit   iterator on results structure
     * @param level desired level (word)
     * @return item baseline as a Line2D or null
     */
    private Line2D getBaseline (ResultIterator rit,
                                int level)
    {
        final IntPointer x1 = new IntPointer(0);
        final IntPointer y1 = new IntPointer(0);
        final IntPointer x2 = new IntPointer(0);
        final IntPointer y2 = new IntPointer(0);

        if (rit.Baseline(level, x1, y1, x2, y2)) {
            return new Line2D.Double(x1.get(), y1.get(), x2.get(), y2.get());
        }

        return null;
    }

    //----------------//
    // getBoundingBox //
    //----------------//
    /**
     * Report the bounding box of the provided OCR'd item.
     *
     * @param it    iterator on results structure
     * @param level desired level (word or char/symbol)
     * @return item bounding box as a Rectangle or null
     */
    private Rectangle getBoundingBox (ResultIterator it,
                                      int level)
    {
        final IntPointer left = new IntPointer(0);
        final IntPointer top = new IntPointer(0);
        final IntPointer right = new IntPointer(0);
        final IntPointer bottom = new IntPointer(0);

        if (it.BoundingBox(level, left, top, right, bottom)) {
            return new Rectangle(
                    left.get(),
                    top.get(),
                    right.get() - left.get(),
                    bottom.get() - top.get());
        }

        return null;
    }

    //----------------//
    // lstmConfidence //
    //----------------//
    /**
     * LSTM: the confidence of a word, from the engine's word confidence and the mean of its
     * symbols' confidences.
     * <p>
     * The LSTM word confidence is often near 0 for a word read right ("mich", "der", a
     * syllable "sa"), while its symbols are all near 1. The symbol mean, though, stays high
     * for marks read as text ("MC" for a scan border: 0.89), so it is rescaled from
     * {@code lstmSymbolFloor}, and the word keeps the better of the two.
     * A word of dashes only (a hyphen, an extension line) takes its symbol mean as such:
     * the engine is never sure of them, and their geometry is checked later.
     *
     * @param word       the word, with the engine's word confidence
     * @param symbolMean the mean confidence of its symbols
     * @return the confidence to use
     */
    static double lstmConfidence (TextWord word,
                                  double symbolMean)
    {
        if (word.getValue().matches("[-_=.\u00b7\u2013\u2014\u2012]+")) {
            return symbolMean;
        }

        final double floor = Math.min(constants.lstmSymbolFloor.getValue(), 0.99);
        final double rescaled = Math.max(0, (symbolMean - floor) / (1 - floor));

        return Math.max(word.getConfidence(), rescaled);
    }

    //------------------------//
    // dotLeadersToExtensions //
    //------------------------//
    /**
     * LSTM: read a run of dots that ends a word as an extension line.
     * <p>
     * Some editions print the extension line of a melisma as dots ("love . . . . ."), which
     * the LSTM engine reads into the word ("love....."): the word then reaches far beyond
     * its syllable. A trailing run of at least four dots and hyphens, two dots or more,
     * becomes the extension character, which the lyrics split from the syllable.
     *
     * @param line the line to process
     */
    static void dotLeadersToExtensions (TextLine line)
    {
        for (TextWord word : line.getWords()) {
            final List<TextChar> chars = word.getChars();
            int start = chars.size();
            int dots = 0;

            while (start > 0) {
                final String val = chars.get(start - 1).getValue();

                if (val.equals(".") || val.equals("\u00b7")) {
                    dots++;
                } else if (!val.equals(HYPHEN_STRING)) {
                    break;
                }

                start--;
            }

            // At least 4 chars, so that an ellipsis ("rit...") stays as it is
            if ((dots >= constants.lstmExtensionMinDots.getValue())
                    && (chars.size() - start >= constants.lstmExtensionMinLength.getValue())) {
                for (TextChar ch : chars.subList(start, chars.size())) {
                    ch.setValue(String.valueOf(EXTENSION_CHAR));
                }

                word.checkValue();
            }
        }
    }

    //-------------------//
    // flatDotsToHyphens //
    //-------------------//
    /**
     * LSTM: read as a hyphen a dot that is clearly wider than tall.
     * <p>
     * The LSTM engine reads the short hyphens printed between syllables of lyrics as dots
     * ("co.sa", "sen.za" or a word "." alone), where legacy read them as hyphens. A period
     * is about as tall as wide, a hyphen is a flat dash, and the LSTM engine boxes a lone
     * dot well enough to tell them apart.
     *
     * @param line the line to process
     */
    static void flatDotsToHyphens (TextLine line)
    {
        final double ratio = constants.lstmDashRatio.getValue();

        for (TextWord word : line.getWords()) {
            boolean modified = false;

            for (TextChar ch : word.getChars()) {
                final String val = ch.getValue();

                if (val.equals(".") || val.equals("\u00b7")) {
                    final Rectangle box = ch.getBounds();

                    if ((box != null) && (box.height > 0) && (box.width >= ratio * box.height)) {
                        ch.setValue(HYPHEN_STRING);
                        modified = true;
                    }
                }
            }

            if (modified) {
                word.checkValue();
            }
        }
    }

    //-----------------//
    // splitAtWideGaps //
    //-----------------//
    /**
     * LSTM: split a word where the gap between two of its chars is clearly wider than the
     * gaps between its other chars.
     * <p>
     * The LSTM engine joins words set close together, as lyrics syllables often are under
     * close notes ("wie ei" read "wieei"), where legacy split them.
     * A gap is a split when it is at least {@code lstmSplitGapFont} times the font size and
     * {@code lstmSplitGapRatio} times the word's median char gap.
     *
     * @param line the line to process
     */
    private void splitAtWideGaps (TextLine line)
    {
        final List<TextWord> toAdd = new ArrayList<>();
        final List<TextWord> toRemove = new ArrayList<>();

        for (TextWord word : line.getWords()) {
            final List<TextChar> chars = word.getChars();

            if ((chars.size() < constants.lstmSplitMinLength.getValue())
                    || chars.stream().anyMatch(ch -> ch.getBounds() == null)) {
                continue;
            }

            final int[] gaps = new int[chars.size() - 1];

            for (int i = 0; i < gaps.length; i++) {
                final Rectangle b1 = chars.get(i).getBounds();
                final Rectangle b2 = chars.get(i + 1).getBounds();
                gaps[i] = b2.x - (b1.x + b1.width);
            }

            final int[] sorted = gaps.clone();
            Arrays.sort(sorted);

            final int median = Math.max(sorted[sorted.length / 2], 1);
            final double minGap = Math.max(
                    constants.lstmSplitGapFont.getValue() * word.getFontInfo().pointSize,
                    constants.lstmSplitGapRatio.getValue() * median);
            int start = 0;
            final List<List<TextChar>> parts = new ArrayList<>();

            for (int i = 0; i < gaps.length; i++) {
                if ((gaps[i] >= minGap) && hasLetter(chars.subList(start, i + 1))
                        && hasLetter(chars.subList(i + 1, chars.size()))) {
                    parts.add(chars.subList(start, i + 1));
                    start = i + 1;
                }
            }

            if (parts.isEmpty()) {
                continue;
            }

            parts.add(chars.subList(start, chars.size()));
            toRemove.add(word);

            final int added = toAdd.size();

            final Line2D base = word.getBaseline();

            for (List<TextChar> part : parts) {
                final StringBuilder sb = new StringBuilder();
                part.forEach(ch -> sb.append(ch.getValue()));

                final Rectangle box = TextChar.boundsOf(part);
                final TextWord sub = new TextWord(
                        sheet,
                        new Line2D.Double(
                                box.x,
                                yAt(base, box.x),
                                box.x + box.width,
                                yAt(base, box.x + box.width)),
                        sb.toString(),
                        word.getFontInfo(),
                        word.getConfidence(),
                        new ArrayList<>(part),
                        line);
                toAdd.add(sub);
            }

            logger.debug(
                    "{} Split {} into {}",
                    label,
                    word.getValue(),
                    toAdd.subList(added, toAdd.size()));
        }

        if (!toRemove.isEmpty()) {
            line.addWords(toAdd);
            line.removeWords(toRemove);
        }
    }

    private static boolean hasLetter (List<TextChar> chars)
    {
        return chars.stream().anyMatch(ch -> ch.getValue().codePoints().anyMatch(Character::isLetter));
    }

    private static double yAt (Line2D line,
                               double x)
    {
        final double dx = line.getX2() - line.getX1();

        if (dx == 0) {
            return line.getY1();
        }

        return line.getY1() + ((x - line.getX1()) * (line.getY2() - line.getY1()) / dx);
    }

    //-----------------//
    // uniformFontSize //
    //-----------------//
    /**
     * LSTM: give every word of the line the median size of its words of two letters or
     * more, each fitted to its height.
     * <p>
     * LSTM boxes are loose: a word box may take in a stem or a beam, or the space beyond the
     * word, and a hyphen box is often as tall as the line, so a size per word would make
     * some words huge and their line invalid.
     *
     * @param line the line to process
     */
    static void uniformFontSize (TextLine line)
    {
        final List<Integer> sizes = new ArrayList<>();

        for (TextWord w : line.getWords()) {
            final long letters = w.getValue().codePoints().filter(Character::isLetter).count();

            if (letters >= constants.lstmFontMinLetters.getValue()) {
                final int size = w.getHeightFontSize();

                if (size > 0) {
                    sizes.add(size);
                }
            }
        }

        if (sizes.isEmpty()) {
            return;
        }

        Collections.sort(sizes);
        final int median = sizes.get(sizes.size() / 2);
        line.getWords().forEach(w -> w.setFontSize(median));
    }

    //---------//
    // useLstm //
    //---------//
    /**
     * Report whether Tesseract runs its LSTM engine rather than legacy.
     *
     * @return true for LSTM
     */
    public static boolean useLstm ()
    {
        return constants.useLstm.isSet();
    }

    //---------//
    // getFont //
    //---------//
    /**
     * Map Tesseract3 font attributes to our own FontInfo class.
     *
     * @param rit ResultIterator to query for font attributes out of OCR
     * @return our FontInfo structure, or null
     */
    private FontInfo getFont (ResultIterator rit)
    {
        final BoolPointer is_bold = new BoolPointer(0);
        final BoolPointer is_italic = new BoolPointer(0);
        final BoolPointer is_underlined = new BoolPointer(0);
        final BoolPointer is_monospace = new BoolPointer(0);
        final BoolPointer is_serif = new BoolPointer(0);
        final BoolPointer is_smallcaps = new BoolPointer(0);
        final IntPointer pointSize = new IntPointer(0);
        final IntPointer font_id = new IntPointer(0);

        final BytePointer bp = rit.WordFontAttributes(
                is_bold,
                is_italic,
                is_underlined,
                is_monospace,
                is_serif,
                is_smallcaps,
                pointSize,
                font_id);

        if (bp == null) {
            return null;
        }

        // WARNING: The retrieved fontName is not reliable enough
        final String fontName = bp.getString();

        if (fontName == null) {
            return null;
        }

        return new FontInfo(
                is_bold.get(),
                is_italic.get(),
                is_underlined.get(),
                is_monospace.get(),
                is_serif.get(),
                is_smallcaps.get(),
                pointSize.get(),
                null); // No fontName is provided at this time
    }

    //----------//
    // getLines //
    //----------//
    /**
     * Build the hierarchy of TextLine / TextWord / TextChar instances out of the raw
     * results of OCR recognition.
     *
     * @return the sequence of lines
     */
    private List<TextLine> getLines ()
    {
        final ResultIterator it = api.GetIterator();
        final List<TextLine> lines = new ArrayList<>(); // All lines built so far
        TextLine line = null; // The line being built
        TextWord word = null; // The word being built
        final boolean lstm = constants.useLstm.isSet();
        double symbolConfs = 0; // LSTM: sum of the word's symbol confidences
        int symbols = 0;
        int nextLevel;

        try {
            do {
                nextLevel = RIL_SYMBOL;

                // Skip empty stuff
                if (it.Empty(RIL_SYMBOL)) {
                    continue;
                }

                // Start of line?
                if (it.IsAtBeginningOf(RIL_TEXTLINE)) {
                    line = new TextLine(sheet);
                    logger.debug("{} Beginning a line", label);
                    lines.add(line);
                }

                // Start of word?
                if (it.IsAtBeginningOf(RIL_WORD)) {
                    FontInfo fontInfo = lstm ? null : getFont(it);

                    if (lstm) {
                        // Audiveris handles horizontal text only: the LSTM engine also
                        // reports vertical lines (a stamp, a margin), which legacy did not
                        final Rectangle box = getBoundingBox(it, RIL_WORD);
                        final Line2D base = getBaseline(it, RIL_WORD);

                        if ((box == null) || (box.width <= 0) || (box.height <= 0)
                                || (base == null)
                                || (Math.abs(base.getY2() - base.getY1()) > Math.abs(
                                        base.getX2() - base.getX1()))) {
                            logger.debug("{} Skipping non-horizontal word at {}", label, box);
                            nextLevel = RIL_WORD;

                            continue;
                        }

                        // The LSTM engine gives no reliable font attributes: a first size
                        // from the word height, made uniform per line at the end
                        fontInfo = new FontInfo(
                                false,
                                false,
                                (int) Math.round(box.height * constants.lstmSizeRatio.getValue()),
                                "Serif");
                    }

                    if (fontInfo == null) {
                        final String val = it.GetUTF8Text(RIL_WORD).getString(UTF8);
                        final Rectangle box = getBoundingBox(it, RIL_WORD);
                        logger.debug("{} No font info for \"{}\" at (shifted) {}", label, val, box);
                        nextLevel = RIL_WORD; // skip words without font info

                        continue;
                    }

                    if (lstm && word != null && symbols > 0) {
                        word.setConfidence(lstmConfidence(word, symbolConfs / symbols / 100.0));
                    }
                    symbolConfs = 0;
                    symbols = 0;

                    word = new TextWord(
                            sheet,
                            getBoundingBox(it, RIL_WORD),
                            it.GetUTF8Text(RIL_WORD).getString(UTF8),
                            getBaseline(it, RIL_WORD),
                            it.Confidence(RIL_WORD) / 100.0,
                            fontInfo,
                            line);
                    logger.debug("   {}", word);
                    line.appendWord(word);
                }

                // Char/symbol to be processed
                if (lstm) {
                    symbolConfs += it.Confidence(RIL_SYMBOL);
                    symbols++;
                }
                wordAddChars(
                        word,
                        getBoundingBox(it, RIL_SYMBOL),
                        it.GetUTF8Text(RIL_SYMBOL).getString(UTF8));
            } while (it.Next(nextLevel));

            if (lstm && word != null && symbols > 0) {
                word.setConfidence(lstmConfidence(word, symbolConfs / symbols / 100.0));
            }

            if (lstm) {
                lines.forEach(TesseractOrder::dotLeadersToExtensions);
                lines.forEach(TesseractOrder::flatDotsToHyphens);
                lines.forEach(this::splitAtWideGaps);
                lines.forEach(TesseractOrder::uniformFontSize);
            }

            lines.removeIf(l -> l.getValue().isBlank());

            return lines;
        } catch (UnsupportedEncodingException ex) {
            logger.warn(ct.trans("error.decoding.tesseract.output", ex), ex);

            return null;
        } finally {
            it.deallocate();
        }
    }

    //---------//
    // process //
    //---------//
    /**
     * Actually allocate a Tesseract API and recognize the image.
     *
     * @return the sequence of lines found
     */
    public List<TextLine> process ()
    {
        if (!OcrUtil.getOcr().isAvailable()) {
            return Collections.emptyList();
        }

        try {
            api = new TessBaseAPI();

            // Init API with proper language
            final Path ocrFolder = TesseractOCR.getInstance().getOcrFolder();

            if (logger.isDebugEnabled()) {
                logger.info("ocrFolder: {}", ocrFolder);
                final File langsDir = ocrFolder.toFile();
                for (File file : langsDir.listFiles()) {
                    if (file.toString().endsWith(LANGUAGE_FILE_EXT)) {
                        logger.info("Lang file: {} bytes: {}", file, file.length());
                    }
                }
            }

            final boolean lstm = constants.useLstm.isSet();

            // Say which language file cannot serve the engine asked for
            final List<String> lacking = TrainedData.lacking(ocrFolder, langSpec, lstm);

            if (!lacking.isEmpty()) {
                logger.warn(
                        "The language file of {} holds no {} engine. {}",
                        String.join(", ", lacking),
                        lstm ? "LSTM" : "legacy",
                        lstm ? "Unset useLstm for this language."
                                : "Set useLstm, or install the file from tessdata.");
            }

            if (api.Init(ocrFolder.toString(), langSpec, lstm ? OEM_LSTM_ONLY : OEM_TESSERACT_ONLY) != 0) {
                logger.warn(
                        "TesseractOrder. Could not initialize TessBaseAPI languages: {} in {} mode",
                        langSpec,
                        lstm ? "LSTM" : "legacy");

                return finish(null);
            }

            // Set character white list?
            if (!constants.whiteList.getValue().isBlank()) {
                if (!api.SetVariable(WHITE_LIST_NAME, constants.whiteList.getValue())) {
                    logger.error(ct.trans("error.setting.tesseract.variable"), WHITE_LIST_NAME);
                }
            }

            // Set character black list?
            if (!constants.blackList.getValue().isBlank()) {
                if (!api.SetVariable(BLACK_LIST_NAME, constants.blackList.getValue())) {
                    logger.error(ct.trans("error.setting.tesseract.variable"), BLACK_LIST_NAME);
                }
            }

            // Set API image
            api.SetImage(image);

            // Specify image resolution (experimental)
            if (constants.typicalImageResolution.getValue() != -1) {
                api.SetSourceResolution(constants.typicalImageResolution.getValue());
            }

            // Perform layout analysis according to segmentation mode
            api.SetPageSegMode(segMode);
            api.AnalyseLayout();

            // Perform image recognition
            final int recognizeResult = api.Recognize(null);

            if (recognizeResult != 0) {
                logger.warn(ct.trans("error.in.tesseract.recognize", recognizeResult));

                return finish(null);
            }

            // Extract lines
            return finish(getLines());
        } catch (UnsatisfiedLinkError ex) {
            if (!userWarned) {
                logger.warn("Could not link Tesseract engine", ex);
                logger.warn("java.library.path=" + System.getProperty("java.library.path"));
                userWarned = true;
            }

            throw new RuntimeException(ex);
        }
    }

    //--------------//
    // toTiffBuffer //
    //--------------//
    /**
     * Convert the given image into a TIFF-formatted ByteBuffer for passing it directly
     * to Tesseract.
     * <p>
     * A copy of the tiff buffer can be saved on disk, if so desired.
     *
     * @param image the input image
     * @return a buffer in TIFF format
     */
    private ByteBuffer toTiffBuffer (BufferedImage image)
        throws IOException
    {
        final ByteArrayOutputStream baos = new ByteArrayOutputStream();

        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            final ImageWriter writer = ImageIO.getImageWritersByFormatName("tiff").next();
            writer.setOutput(ios);
            writer.write(image);
        } catch (IOException ex) {
            logger.warn(ct.trans("could.not.write.image", ex), ex);
        }

        final ByteBuffer buf = ByteBuffer.allocate(baos.size());
        final byte[] bytes = baos.toByteArray();
        buf.put(bytes);

        // Should we keep a local copy of this buffer on disk?
        if (saveImage) {
            final Path dirPath = WellKnowns.TEMP_FOLDER.resolve(label);

            // Make sure the target directory exists
            if (!Files.exists(dirPath)) {
                Files.createDirectories(dirPath);
            }

            final String name = String.format("text-%03d.tif", serial);
            final Path path = dirPath.resolve(name);
            try (FileOutputStream fos = new FileOutputStream(path.toFile())) {
                fos.write(bytes);
            } catch (IOException ex) {
                logger.warn(ct.trans("could.not.write.to", path, ex), ex);
            }
        }

        return buf;
    }

    /**
     * Add TextChar(s) to the provided word.
     * <p>
     * Beware, the 'value' may be longer than 1, for example: "sz" as symbol value
     *
     * @param word   the word to populate
     * @param bounds the char/symbol bounds
     * @param value  the char/symbol value
     */
    private void wordAddChars (TextWord word,
                               Rectangle bounds,
                               String value)
    {
        final int len = value.length();

        if (len == 1) {
            word.addChar(new TextChar(bounds, value)); // Normal case
        } else {
            final double meanCharWidth = (double) bounds.width / len;

            for (int i = 0; i < len; i++) {
                Rectangle cb = new Rectangle2D.Double(
                        bounds.x + (i * meanCharWidth),
                        bounds.y,
                        meanCharWidth,
                        bounds.height).getBounds();
                word.addChar(new TextChar(cb, value.substring(i, i + 1)));
            }
        }
    }

    //~ Inner Classes ------------------------------------------------------------------------------

    //-----------//
    // Constants //
    //-----------//
    private static class Constants
            extends ConstantSet
    {
        private final Constant.Boolean useLstm = new Constant.Boolean(
                false,
                "Should Tesseract run its LSTM engine (tessdata_best, tessdata_fast) rather than legacy?");

        private final Constant.Ratio lstmDashRatio = new Constant.Ratio(
                1.6,
                "LSTM: minimum width over height for a dot to be read as a hyphen");

        private final Constant.Ratio lstmSplitGapFont = new Constant.Ratio(
                0.25,
                "LSTM: minimum gap within a word, against the font size, to split it");

        private final Constant.Ratio lstmSplitGapRatio = new Constant.Ratio(
                2.5,
                "LSTM: minimum gap within a word, against its median char gap, to split it");

        private final Constant.Ratio lstmSymbolFloor = new Constant.Ratio(
                0.82,
                "LSTM: mean symbol confidence taken as no confidence at all");

        private final Constant.Ratio lstmSizeRatio = new Constant.Ratio(
                1.1,
                "LSTM: a word's font size in points against its height in pixels");

        private final Constant.Integer lstmExtensionMinDots = new Constant.Integer(
                "chars",
                2,
                "LSTM: minimum number of dots in a trailing run read as an extension");

        private final Constant.Integer lstmExtensionMinLength = new Constant.Integer(
                "chars",
                4,
                "LSTM: minimum length of a trailing run of dots and hyphens read as an extension");

        private final Constant.Integer lstmSplitMinLength = new Constant.Integer(
                "chars",
                4,
                "LSTM: minimum length of a word for it to be split at wide gaps");

        private final Constant.Integer lstmFontMinLetters = new Constant.Integer(
                "letters",
                2,
                "LSTM: minimum number of letters for a word to count in its line font size");

        private final Constant.Integer typicalImageResolution = new Constant.Integer(
                "dpi",
                70,
                "Typical image resolution in DPI (disabled when set to -1)");

        private final Constant.String blackList = new Constant.String(
                "",
                "Character black list (disabled when empty)");

        private final Constant.String whiteList = new Constant.String(
                "", // abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_.,'",
                "Character white list (disabled when empty)");
    }
}
