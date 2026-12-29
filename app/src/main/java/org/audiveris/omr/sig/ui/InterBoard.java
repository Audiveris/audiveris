//------------------------------------------------------------------------------------------------//
//                                                                                                //
//                                       I n t e r B o a r d                                      //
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
package org.audiveris.omr.sig.ui;

import org.audiveris.omr.constant.Constant;
import org.audiveris.omr.constant.ConstantSet;
import org.audiveris.omr.glyph.Shape;
import org.audiveris.omr.score.TimeRational;
import org.audiveris.omr.sheet.Sheet;
import org.audiveris.omr.sheet.SheetStub;
import org.audiveris.omr.sheet.rhythm.Voice;
import org.audiveris.omr.sig.inter.AbstractChordInter;
import org.audiveris.omr.sig.inter.AbstractNoteInter;
import org.audiveris.omr.sig.inter.AbstractNumberInter;
import org.audiveris.omr.sig.inter.BeatUnitInter;
import org.audiveris.omr.sig.inter.BeatUnitInter.Note;
import org.audiveris.omr.sig.inter.ChordNameInter;
import org.audiveris.omr.sig.inter.DynamicsInter;
import org.audiveris.omr.sig.inter.HeadChordInter;
import org.audiveris.omr.sig.inter.Inter;
import org.audiveris.omr.sig.inter.LyricItemInter;
import org.audiveris.omr.sig.inter.LyricLineInter;
import org.audiveris.omr.sig.inter.MetronomeInter;
import org.audiveris.omr.sig.inter.OrnamentInter;
import org.audiveris.omr.sig.inter.SentenceInter;
import org.audiveris.omr.sig.inter.SlurInter;
import org.audiveris.omr.sig.inter.TimeCustomInter;
import org.audiveris.omr.sig.inter.WordInter;
import org.audiveris.omr.text.FontAttributes;
import org.audiveris.omr.text.FontInfo;
import org.audiveris.omr.text.TextRole;
import org.audiveris.omr.ui.EntityBoard;
import org.audiveris.omr.ui.PixelCount;
import org.audiveris.omr.ui.field.LCheckBox;
import org.audiveris.omr.ui.field.LComboBox;
import org.audiveris.omr.ui.field.LIntegerField;
import org.audiveris.omr.ui.field.LLabel;
import org.audiveris.omr.ui.field.LTextField;
import org.audiveris.omr.ui.field.MusicPane;
import org.audiveris.omr.ui.selection.EntityListEvent;
import org.audiveris.omr.ui.selection.SelectionHint;
import org.audiveris.omr.ui.symbol.MusicFamily;
import org.audiveris.omr.ui.symbol.ShapeSymbol;
import org.audiveris.omr.ui.symbol.TextFamily;
import org.audiveris.omr.ui.util.Panel;
import org.audiveris.omr.ui.util.SeparablePopupMenu;
import static org.audiveris.omr.ui.util.UIPredicates.isContextWanted;

import org.jdesktop.application.Application;
import org.jdesktop.application.ResourceMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.jgoodies.forms.layout.CellConstraints;
import com.jgoodies.forms.layout.FormLayout;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

/**
 * Class <code>InterBoard</code> defines a UI board for {@link Inter} information.
 *
 * @author Hervé Bitteur
 */

public class InterBoard
        extends EntityBoard<Inter>
{
    //~ Static fields/initializers -----------------------------------------------------------------

    private static final Constants constants = new Constants();

    private static final Logger logger = LoggerFactory.getLogger(InterBoard.class);

    private static final ResourceMap resources = Application.getInstance().getContext()
            .getResourceMap(InterBoard.class);

    private static final String customNumberTip = resources.getString("customNumber.toolTipText");

    private static final String customTimeTip = resources.getString("customTime.toolTipText");

    //~ Instance fields ----------------------------------------------------------------------------

    /** Related sheet. */
    private final Sheet sheet;

    /** Output: shape icon. */
    private final JLabel shapeIcon = new JLabel();

    /** Output: grade (intrinsic/contextual). */
    private final LTextField grade = new LTextField(false, "grade");

    /** Output: implicit / manual. */
    private final JLabel specific = new JLabel("");

    /** Output: shape. */
    private final LLabel shapeName = new LLabel("shapeName");

    /** Output: lyric verse. */
    private final LIntegerField verse = new LIntegerField(false, "verse");

    /** Output: voice. */
    private final LIntegerField voice = new LIntegerField(false, "voice");

    /** Output: lyrics above or below related note line. */
    private final JLabel aboveBelow = new JLabel();

    /** To delete/de-assign. */
    private final DeassignAction deassignAction = new DeassignAction();

    /** To select ensemble. */
    private final BoardToEnsembleAction toEnsAction = new BoardToEnsembleAction();

    /** To set into Edit mode. */
    private final LCheckBox edit = new LCheckBox("edit");

    /** To set a wavy line after a trill sign. */
    private final LCheckBox wavyLine = new LCheckBox("wavyLine");

    /** ID of the last note under the wavy line. */
    private final LTextField wavyLineEnd = new LTextField(true, "wavyLineEnd");

    /** To set Tie aspect for a slur. */
    private final LCheckBox tie = new LCheckBox("tie");

    /** To set parentheses around a dynamics. */
    private final LCheckBox parentheses = new LCheckBox("parentheses");

    /** Value or Numerator/Denominator of custom count or time. */
    private final LTextField custom = new LTextField(true, "custom");

    /** Font attributes for word. */
    private final LTextField fontAttributes = new LTextField(true, "fontAttributes");

    /** ComboBox for sentence role. */
    private final LComboBox<TextRole> roleCombo = new LComboBox<>("roleCombo", TextRole.values());

    /** Input/Output: textual content. */
    private final LTextField textField = new LTextField(true, "textField");

    /** Input/Output: mixed music & text content. */
    private final MusicPane musicPane;

    /** Handling of entered / selected values. */
    private final Action paramAction;

    /** To avoid unwanted events. */
    private boolean selfUpdatingText;

    //~ Constructors -------------------------------------------------------------------------------

    /**
     * Creates a new InterBoard object, pre-selected by default.
     *
     * @param sheet the related sheet
     */
    public InterBoard (Sheet sheet)
    {
        this(sheet, true);
    }

    /**
     * Creates a new InterBoard object.
     *
     * @param sheet    the related sheet
     * @param selected true for pre-selected, false for collapsed
     */
    public InterBoard (Sheet sheet,
                       boolean selected)
    {
        super(BoardDesc.INTER, sheet.getInterIndex().getEntityService(), selected);
        this.sheet = sheet;

        paramAction = new ParamAction();

        aboveBelow.setToolTipText(resources.getString("aboveBelow.toolTipText"));

        // Initial status
        grade.setEnabled(false);
        specific.setEnabled(false);
        edit.setEnabled(false);
        wavyLine.setEnabled(false);
        tie.setEnabled(false);
        parentheses.setEnabled(false);

        voice.setVisible(false);
        verse.setVisible(false);
        aboveBelow.setVisible(false);
        custom.setVisible(false);

        // Trick for alteration signs
        adjustFontForAlterations();

        // MusicPane with sheet music family
        final SheetStub stub = sheet.getStub();
        musicPane = new MusicPane(
                true,
                resources.getString("musicPane.toolTipText"),
                stub.getMusicFamily(),
                stub.getTextFamily());
        musicPane.addMouseListener(new MusicMouseAdapter());

        defineLayout();

        edit.addActionListener(this);
        wavyLine.addActionListener(this);
        tie.addActionListener(this);
        parentheses.addActionListener(this);
    }

    //~ Methods ------------------------------------------------------------------------------------

    //-----------------//
    // actionPerformed //
    //-----------------//
    /**
     * Triggered by Edit check box, by VIP check box, by Tie check box, by dump button)
     *
     * @param e the event that triggered this action
     */
    @Override
    public void actionPerformed (ActionEvent e)
    {
        if (edit.getField() == e.getSource()) {
            final Inter inter = getSelectedEntity();

            if (edit.getField().isSelected()) {
                sheet.getSheetEditor().openEditMode(inter);
            } else {
                sheet.getSheetEditor().closeEditMode();
            }
        } else if (wavyLine.getField() == e.getSource()) {
            wavyLineActionPerformed(e);
        } else if ((tie.getField() == e.getSource())) {
            tieActionPerformed(e);
        } else if (parentheses.getField() == e.getSource()) {
            parenthesesActionPerformed(e);
        } else {
            super.actionPerformed(e); // VIP or DUMP
        }
    }

    //--------------------------//
    // adjustFontForAlterations //
    //--------------------------//
    /**
     * Text items 'shapeName' and 'textField' need to display alteration signs: {@link
     * ChordNameInter#FLAT} , {@link ChordNameInter#SHARP} and perhaps {@link
     * ChordNameInter#NATURAL}, so they may need a font different from default.
     */
    private void adjustFontForAlterations ()
    {
        final String specificFontName = constants.fontForAlterations.getValue();

        for (JComponent comp : Arrays.asList(shapeName.getField(), textField.getField())) {
            final Font oldFont = comp.getFont(); // To keep style and size
            comp.setFont(new Font(specificFontName, oldFont.getStyle(), oldFont.getSize()));
        }
    }

    //--------------//
    // defineLayout //
    //--------------//
    /** Define the layout for InterBoard specific fields. */
    private void defineLayout ()
    {
        int r = 1; //-----------------------------

        // Shape Icon (start, spans several rows) + grade + Deassign button
        builder.addRaw(shapeIcon).xywh(1, r, 1, 7, CellConstraints.CENTER, CellConstraints.CENTER);

        // Grade
        builder.addRaw(grade.getLabel()).xy(5, r);
        builder.addRaw(grade.getField()).xy(7, r);

        // Deassign
        final JButton deassignButton = new JButton(deassignAction);
        deassignButton.setHorizontalTextPosition(SwingConstants.LEFT);
        deassignButton.setHorizontalAlignment(SwingConstants.RIGHT);
        deassignAction.setEnabled(false);
        builder.addRaw(deassignButton).xyw(9, r, 3);

        r += 2; // --------------------------------

        // Edit
        final JPanel editPane = new JPanel(new BorderLayout());
        edit.getLabel().setHorizontalAlignment(SwingConstants.CENTER);
        editPane.add(edit.getLabel(), BorderLayout.CENTER);
        editPane.add(edit.getField(), BorderLayout.EAST);
        builder.addRaw(editPane).xyw(3, r, 1);

        // Specific (MANUAL or IMPLICIT) if any
        builder.addRaw(specific).xyw(5, r, 4);

        // To ensemble
        final JButton toEnsButton = new JButton(toEnsAction);
        toEnsButton.setHorizontalTextPosition(SwingConstants.LEFT);
        toEnsButton.setHorizontalAlignment(SwingConstants.RIGHT);
        toEnsAction.setEnabled(false);
        builder.addRaw(toEnsButton).xyw(9, r, 3);
        builder.addRaw(toEnsButton).xyw(9, r, 3);

        r += 2; // --------------------------------

        // Font attributes (for a word or a sentence)
        fontAttributes.getLabel().setHorizontalTextPosition(SwingConstants.LEFT);
        fontAttributes.getLabel().setHorizontalAlignment(SwingConstants.LEFT);
        fontAttributes.getField().addActionListener(paramAction);
        builder.addRaw(fontAttributes.getLabel()).xyw(2, r, 2);
        builder.addRaw(fontAttributes.getField()).xyw(4, r, 2);
        fontAttributes.setEnabled(true);
        fontAttributes.setVisible(false);

        // Wavy line (for a trill OrnamentInter only)
        final JPanel wavyLinePane = new JPanel(new BorderLayout());
        wavyLine.getLabel().setHorizontalAlignment(SwingConstants.CENTER);
        wavyLinePane.add(wavyLine.getLabel(), BorderLayout.CENTER);
        wavyLinePane.add(wavyLine.getField(), BorderLayout.EAST);
        wavyLine.setVisible(false);
        wavyLineEnd.getField().addActionListener(paramAction);
        wavyLineEnd.setVisible(false);
        builder.addRaw(wavyLinePane).xyw(3, r, 1);

        // Tie (for a SlurInter only)
        final JPanel tiePane = new JPanel(new BorderLayout());
        tie.getLabel().setHorizontalAlignment(SwingConstants.CENTER);
        tiePane.add(tie.getLabel(), BorderLayout.CENTER);
        tiePane.add(tie.getField(), BorderLayout.EAST);
        tie.setVisible(false);
        builder.addRaw(tiePane).xyw(3, r, 1);

        // Parentheses (for a DynamicsInter only)
        final JPanel parenthesesPane = new JPanel(new BorderLayout());
        parentheses.getLabel().setHorizontalAlignment(SwingConstants.CENTER);
        parenthesesPane.add(parentheses.getLabel(), BorderLayout.CENTER);
        parenthesesPane.add(parentheses.getField(), BorderLayout.EAST);
        parentheses.setVisible(false);
        builder.addRaw(parenthesesPane).xyw(3, r, 1);

        // Shape name
        builder.addRaw(shapeName.getField()).xyw(5, r, 7);

        r += 2; // --------------------------------

        // Text field (exclusive of musicPane & insertNoteButton)
        textField.getField().setHorizontalAlignment(JTextField.LEFT);
        textField.setVisible(false);
        builder.addRaw(textField.getField()).xyw(3, r, 9);

        // Music pane (exclusive of textField)
        musicPane.setVisible(false);
        builder.addRaw(musicPane).xyw(3, r, 9);

        // Custom time
        custom.setVisible(false);
        builder.addRaw(custom.getLabel()).xyw(1, r, 1);
        builder.addRaw(custom.getField()).xyw(3, r, 1);

        // Last note under the wavy line (exclusive of custom)
        builder.addRaw(wavyLineEnd.getLabel()).xyw(1, r, 1);
        builder.addRaw(wavyLineEnd.getField()).xyw(3, r, 1);

        r += 2; // --------------------------------

        // Role (for a SentenceInter only)
        roleCombo.getField().setMaximumRowCount(TextRole.values().length);
        roleCombo.addActionListener(paramAction);
        roleCombo.setVisible(false);
        roleCombo.getField().setRenderer(new RoleRenderer());
        builder.addRaw(roleCombo.getField()).xyw(3, r, 4);

        r += 2; // --------------------------------

        // Voice, Verse, Above
        builder.addRaw(voice.getLabel()).xyw(1, r, 1);
        builder.addRaw(voice.getField()).xyw(3, r, 1);

        builder.addRaw(verse.getLabel()).xyw(5, r, 1);
        builder.addRaw(verse.getField()).xyw(7, r, 1);

        builder.addRaw(aboveBelow).xyw(9, r, 3);

        // Needed to process user input when RETURN/ENTER is pressed
        getComponent().getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(
                KeyStroke.getKeyStroke("ENTER"),
                "TextAction");
        getComponent().getActionMap().put("TextAction", paramAction);

        // Needed to exit from musicPane when RETURN/ENTER is pressed
        musicPane.getInputMap(JComponent.WHEN_FOCUSED).put(
                KeyStroke.getKeyStroke("ENTER"),
                "MusicAction");
        musicPane.getActionMap().put("MusicAction", paramAction);

        // Resources injection
        resources.injectComponents(getComponent());
    }

    //---------------------//
    // dumpActionPerformed //
    //---------------------//
    @Override
    protected void dumpActionPerformed (ActionEvent e)
    {
        final Inter inter = getSelectedEntity();

        // Compute contextual grade
        if ((inter.getSig() != null) && !inter.isRemoved()) {
            inter.getSig().computeContextualGrade(inter);
        }

        super.dumpActionPerformed(e);
    }

    //---------------//
    // getFormLayout //
    //---------------//
    @Override
    protected FormLayout getFormLayout ()
    {
        return Panel.makeFormLayout(6, 3);
    }

    //---------------//
    // getTinySymbol //
    //---------------//
    protected ShapeSymbol getTinySymbol (Inter inter)
    {
        if (inter == null) {
            return null;
        }

        final MusicFamily family = sheet.getStub().getMusicFamily();
        final ShapeSymbol symbol = inter.getShapeSymbol(family);

        return (symbol != null) ? symbol.getTinyVersion() : null;
    }

    //-----------------------//
    // handleEntityListEvent //
    //-----------------------//
    /**
     * Interest in InterList for shape, icon, text, role, etc... fields
     *
     * @param interListEvent the inter list event
     */
    @Override
    protected void handleEntityListEvent (EntityListEvent<Inter> interListEvent)
    {
        super.handleEntityListEvent(interListEvent);

        final Inter inter = interListEvent.getEntity();

        // Shape text and icon
        shapeName.setText((inter != null) ? inter.getShapeString() : "");
        shapeIcon.setIcon(getTinySymbol(inter));

        // Inter characteristics
        textField.setVisible(false);
        textField.setEnabled(false);
        roleCombo.setVisible(false);
        fontAttributes.setVisible(false);
        musicPane.setVisible(false);
        verse.setVisible(false);
        aboveBelow.setVisible(false);
        voice.setVisible(false);
        custom.setVisible(false);
        wavyLine.setVisible(false);
        wavyLineEnd.setVisible(false);
        tie.setVisible(false);
        parentheses.setVisible(false);

        if (inter != null) {
            final Double cp = inter.getContextualGrade();

            if (cp != null) {
                grade.setText(String.format("%.2f/%.2f", inter.getGrade(), cp));
            } else {
                grade.setText(String.format("%.2f", inter.getGrade()));
            }

            specific.setText(inter.isImplicit() ? "IMPLICIT" : (inter.isManual() ? "MANUAL" : ""));

            deassignAction.putValue(
                    Action.NAME,
                    inter.isRemoved() ? resources.getString("deassign.Action.deleted")
                            : resources.getString("deassign.Action.text"));

            switch (inter) {
                case BeatUnitInter beatUnit -> {
                    selfUpdatingText = true;

                    // The text field is replaced by a JTextPane
                    musicPane.setText(beatUnit.getValue());
                    musicPane.setVisible(true);
                    musicPane.setEnabled(true);

                    selfUpdatingText = false;
                }

                case WordInter word -> {
                    selfUpdatingText = true;

                    textField.setText(word.getValue());
                    textField.setEnabled(true);
                    textField.setVisible(true);

                    fontAttributes.setText(word.getFontInfo().getAttributesSpec());
                    fontAttributes.setVisible(true);

                    selfUpdatingText = false;
                }

                case MetronomeInter metronome -> {
                    selfUpdatingText = true;

                    // The text field is replaced by a JTextPane
                    musicPane.setText(metronome.getDisplayValue());
                    musicPane.setVisible(true);
                    musicPane.setEnabled(true);

                    selfUpdatingText = false;
                }

                case SentenceInter sentence -> {
                    selfUpdatingText = true;

                    textField.setText(sentence.getValue());
                    textField.setVisible(true);

                    roleCombo.setSelectedItem(sentence.getRole());
                    roleCombo.setVisible(true);
                    roleCombo.setEnabled(true);

                    fontAttributes.setText(sentence.getMeanFont().getAttributesSpec());
                    fontAttributes.setVisible(true);

                    if (sentence instanceof LyricLineInter lyric) {
                        verse.setVisible(true);
                        verse.setValue(lyric.getNumber());

                        final boolean isAbove = lyric.getStaff().isPointAbove(inter.getCenter());
                        aboveBelow.setText(resources.getString(isAbove ? "above" : "below"));
                        aboveBelow.setVisible(true);

                        final LyricItemInter firstNormalItem = lyric.getFirstNormalItem();

                        if (firstNormalItem != null) {
                            final HeadChordInter firstChord = firstNormalItem.getHeadChord();

                            if (firstChord != null) {
                                final Voice theVoice = firstChord.getVoice();

                                if (theVoice != null) {
                                    voice.setVisible(true);
                                    voice.setValue(theVoice.getId());
                                }
                            }
                        }
                    }

                    selfUpdatingText = false;
                }

                case AbstractNumberInter number -> {
                    if (number.getShape() == Shape.NUMBER_CUSTOM) {
                        selfUpdatingText = true;

                        custom.setText(number.getValue().toString());
                        custom.setEnabled(true);
                        custom.setVisible(true);
                        custom.getField().setToolTipText(customNumberTip);

                        selfUpdatingText = false;
                    }
                }

                case TimeCustomInter timeCustomInter -> {
                    selfUpdatingText = true;

                    custom.setText(timeCustomInter.getTimeRational().toString());
                    custom.setEnabled(true);
                    custom.setVisible(true);
                    custom.getField().setToolTipText(customTimeTip);

                    selfUpdatingText = false;
                }

                case OrnamentInter ornament when ornament.getShape() == Shape.TR -> {
                    wavyLine.getField().setSelected(ornament.hasWavyLine());
                    wavyLine.setEnabled(true);
                    wavyLine.setVisible(true);

                    final Inter end = ornament.getWavyLineEnd();
                    wavyLineEnd.setText((end != null) ? ("" + end.getId()) : "");
                    wavyLineEnd.setEnabled(true);
                    wavyLineEnd.setVisible(ornament.hasWavyLine());
                }

                case SlurInter slur -> {
                    tie.getField().setSelected(slur.isTie());
                    tie.setEnabled(true);
                    tie.setVisible(true);
                }

                case DynamicsInter dynamics -> {
                    parentheses.getField().setSelected(dynamics.hasParentheses());
                    parentheses.setEnabled(true);
                    parentheses.setVisible(true);
                }

                default -> {}
            }

            edit.getField().setSelected(sheet.getSheetEditor().isEditing(inter));
        } else {
            grade.setText("");
            specific.setText("");
            deassignAction.putValue(Action.NAME, " ");
            edit.getField().setSelected(false);
        }

        deassignAction.setEnabled((inter != null) && !inter.isRemoved());
        grade.setEnabled(inter != null);
        shapeName.setEnabled(inter != null);
        edit.setEnabled((inter != null) && !inter.isRemoved() && inter.isEditable());
        toEnsAction.setEnabled(
                (inter != null) && !inter.isRemoved() && (inter.getSig() != null) //
                        && (inter.getEnsemble() != null));
    }

    //----------------------------//
    // parenthesesActionPerformed //
    //----------------------------//
    protected void parenthesesActionPerformed (ActionEvent e)
    {
        final Inter inter = getSelectedEntity();

        if (!inter.isRemoved()) {
            sheet.getInterController().toggleParentheses((DynamicsInter) inter);
        }
    }

    //--------------------//
    // tieActionPerformed //
    //--------------------//
    protected void tieActionPerformed (ActionEvent e)
    {
        final Inter inter = getSelectedEntity();

        if (!inter.isRemoved()) {
            final SlurInter slur = (SlurInter) inter;
            sheet.getInterController().toggleTie(slur);
        }
    }

    //--------//
    // update //
    //--------//
    @Override
    public void update ()
    {
        final MusicFamily musicFamily = sheet.getStub().getMusicFamily();
        final TextFamily textFamily = sheet.getStub().getTextFamily();

        if (musicFamily != cachedMusicFamily || textFamily != cachedTextFamily) {
            shapeIcon.setIcon(getTinySymbol(getSelectedEntity()));
            musicPane.setFamilies(musicFamily, textFamily);

            cachedMusicFamily = musicFamily;
            cachedTextFamily = textFamily;
        }
    }

    //-----------------------//
    // BoardToEnsembleAction //
    //-----------------------//
    private class BoardToEnsembleAction
            extends AbstractAction
    {
        public BoardToEnsembleAction ()
        {
            super(resources.getString("ToEnsembleAction.text"));
            putValue(
                    Action.SHORT_DESCRIPTION,
                    resources.getString("ToEnsembleAction.shortDescription"));
        }

        @Override
        public void actionPerformed (ActionEvent e)
        {
            // Select the containing ensemble of current inter
            final Inter inter = InterBoard.this.getSelectedEntity();
            inter.getSig().publish(inter.getEnsemble(), SelectionHint.ENTITY_INIT);
        }
    }

    //-------------------------//
    // wavyLineActionPerformed //
    //-------------------------//
    protected void wavyLineActionPerformed (ActionEvent e)
    {
        final Inter inter = getSelectedEntity();

        if (!inter.isRemoved()) {
            sheet.getInterController().changeWavyLine(
                    (OrnamentInter) inter,
                    wavyLine.getField().isSelected(),
                    null);
        }
    }

    //~ Inner Classes ------------------------------------------------------------------------------

    //-----------//
    // Constants //
    //-----------//
    private static class Constants
            extends ConstantSet
    {
        private final Constant.String fontForAlterations = new Constant.String(
                "Lucida Sans Unicode",
                "Name of font able to display alteration signs");

        private final PixelCount shapeIconHeight = new PixelCount(
                70,
                "Exact pixel height for the shape icon field");

        private final PixelCount shapeIconWidth = new PixelCount(
                50,
                "Exact pixel width for the shape icon field");
    }

    //----------------//
    // DeassignAction //
    //----------------//
    private class DeassignAction
            extends AbstractAction
    {
        public DeassignAction ()
        {
            super(resources.getString("deassign.Action.text"));
            this.putValue(
                    Action.SHORT_DESCRIPTION,
                    resources.getString("deassign.Action.shortDescription"));
        }

        @Override
        public void actionPerformed (ActionEvent e)
        {
            // Delete the inter
            final Inter inter = InterBoard.this.getSelectedEntity();
            sheet.getInterController().removeInters(Arrays.asList(inter));
        }
    }

    //-------------//
    // ParamAction //
    //-------------//
    private class ParamAction
            extends AbstractAction
    {
        /**
         * Method run whenever the user presses RETURN/ENTER in one of the parameter fields.
         *
         * @param e semantic event
         */
        @Override
        public void actionPerformed (ActionEvent e)
        {
            // Discard irrelevant action events
            if (selfUpdatingText) {
                return;
            }

            // Current inter
            final Inter inter = getSelectedEntity();

            if (e.getSource() == fontAttributes.getField()) {
                if (inter instanceof WordInter word) {
                    // Modification of word font attributes?
                    final FontAttributes oldAttrs = word.getFontInfo().getAttributes();

                    try {
                        final FontAttributes newAttrs = FontAttributes.decode(
                                fontAttributes.getField().getText().trim().toUpperCase());

                        if (!newAttrs.equals(oldAttrs)) {
                            logger.debug("new FontAttributes=\"{}\"", newAttrs.getSpec());
                            sheet.getInterController().changeWordAttributes(
                                    word,
                                    newAttrs.getSpec());
                        } else {
                            // To normalize the attributes display
                            fontAttributes.setText(oldAttrs.getSpec());
                        }
                    } catch (IllegalArgumentException ex) {
                        logger.warn("{}", ex.getMessage());
                    }

                    return;
                } else if (inter instanceof SentenceInter sentence) {
                    // Modification of whole sentence font attributes?
                    final FontInfo oldFontInfo = sentence.getMeanFont();
                    final FontAttributes oldAttrs = (oldFontInfo != null) ? oldFontInfo
                            .getAttributes() : null;

                    try {
                        final FontAttributes newAttrs = FontAttributes.decode(
                                fontAttributes.getField().getText().trim().toUpperCase());

                        if (!newAttrs.equals(oldAttrs)) {
                            logger.debug("new GlobalAttributes=\"{}\"", newAttrs.getSpec());
                            sheet.getInterController().changeSentenceAttributes(
                                    sentence,
                                    newAttrs.getSpec());
                        } else {
                            // To normalize the attributes display
                            fontAttributes.setText((oldAttrs != null) ? oldAttrs.getSpec() : "");
                        }
                    } catch (IllegalArgumentException ex) {
                        logger.warn("{}", ex.getMessage());
                    }

                    return;
                }
            }

            switch (inter) {
                case null -> {}

                case BeatUnitInter beatUnit -> {
                    // Any change, including note symbol insertion
                    final String newValue = musicPane.getText().trim();

                    if (!beatUnit.getValue().equals(newValue)) {
                        logger.debug("beatUnit newValue=\"{}\"", newValue);
                        sheet.getInterController().changeWord(beatUnit, newValue);
                    }
                }

                case WordInter word -> {
                    // Change text value?
                    final String newValue = textField.getText().trim();

                    if (!newValue.equals(word.getValue())) {
                        logger.debug("Word=\"{}\"", newValue);
                        sheet.getInterController().changeWord(word, newValue);
                    }
                }

                case MetronomeInter metro -> {
                    // Any change, including note symbol insertion
                    final String newValue = musicPane.getText().trim();

                    if (!metro.getValue().equals(newValue)) {
                        logger.debug("metro newValue=\"{}\"", newValue);
                        final List<WordInter> newWords = metro.setValue(newValue);
                        if (newWords != null) {
                            sheet.getInterController().changeMetronome(metro, newWords);
                        }
                    }
                }

                case SentenceInter sentence -> {
                    // Change sentence role?
                    final TextRole newRole = roleCombo.getSelectedItem();

                    if (newRole != sentence.getRole()) {
                        logger.debug(
                                "Sentence=\"{}\" Role={}",
                                textField.getText().trim(),
                                newRole);
                        sheet.getInterController().changeSentence(sentence, newRole);
                    }
                }

                case AbstractNumberInter number -> {
                    if (number.getShape() == Shape.NUMBER_CUSTOM) {
                        try {
                            // Change custom value?
                            Integer newValue = Integer.decode(custom.getText());

                            if (!newValue.equals(number.getValue())) {
                                logger.debug("Custom={}", newValue);

                                sheet.getInterController().changeNumber(number, newValue);
                            }
                        } catch (NumberFormatException ex) {
                            logger.warn("Illegal integer value {}", ex.toString());
                            custom.getField().requestFocusInWindow();
                        }
                    }
                }

                case TimeCustomInter timeCustom -> {
                    try {
                        // Change custom time?
                        TimeRational newTime = TimeRational.decode(custom.getText());

                        if (!newTime.equals(timeCustom.getTimeRational())) {
                            logger.debug("Custom={}", newTime);
                            sheet.getInterController().changeTime(timeCustom, newTime);
                        }
                    } catch (Exception ex) {
                        logger.warn("Illegal time combo value {}", ex.toString());
                        custom.getField().requestFocusInWindow();
                    }
                }

                case OrnamentInter ornament when ornament.hasWavyLine() -> {
                    // Change the end of wavy line?
                    try {
                        final String text = wavyLineEnd.getText().trim();
                        AbstractChordInter end = null;

                        if (!text.isEmpty()) {
                            final Inter target = sheet.getInterIndex().getEntity(
                                    Integer.parseInt(text));
                            end = (target instanceof AbstractNoteInter note) ? note.getChord()
                                    : ((target instanceof AbstractChordInter ch) ? ch : null);

                            if (!ornament.isWavyLineEnd(end)) {
                                throw new IllegalArgumentException("no later note in this part");
                            }
                        }

                        if (end != ornament.getWavyLineEnd()) {
                            sheet.getInterController().changeWavyLine(ornament, true, end);
                        }
                    } catch (IllegalArgumentException ex) {
                        logger.warn("Illegal end of wavy line. {}", ex.getMessage());
                        wavyLineEnd.getField().requestFocusInWindow();
                    }
                }

                default -> {}
            }
        }
    }

    //-------------------//
    // MusicMouseAdapter //
    //-------------------//
    /** Sub-classed to offer mouse interaction to insert music text. */
    private class MusicMouseAdapter
            extends MouseAdapter
    {
        /** Insert in musicPane the music text that corresponds to the selected beat unit. */
        private final ActionListener shapeListener = (ActionEvent e) -> {
            final JMenuItem source = (JMenuItem) e.getSource();
            Note note = Note.valueOf(source.getText());
            logger.debug("shapeListener. note:{}", note);

            final MusicFamily musicFamily = sheet.getStub().getMusicFamily();
            final int[] codes = musicFamily.getSymbols().getCode(note.toShape());
            final String str = new String(codes, 0, codes.length);

            musicPane.insertMusic(str);
        };

        /**
         * Triggered when mouse is pressed.
         * On a right-click, we display a popup menu with all beat unit symbols to pick from.
         *
         * @param e mouse event
         */
        @Override
        public void mousePressed (MouseEvent e)
        {
            if (isContextWanted(e)) {
                final JPopupMenu popup = new SeparablePopupMenu();

                // A title for this menu
                final JMenuItem title = new JMenuItem(resources.getString("insertNote.text"));
                title.setToolTipText(resources.getString("insertNote.shortDescription"));
                title.setHorizontalAlignment(SwingConstants.CENTER);
                title.setEnabled(false);
                popup.add(title);
                popup.addSeparator();

                // Populate menu with all possible notes
                final MusicFamily musicFamily = sheet.getStub().getMusicFamily();
                for (Note note : Note.values()) {
                    final JMenuItem item = new JMenuItem(
                            note.name(),
                            note.toShape().getDecoratedSymbol(musicFamily));
                    item.addActionListener(shapeListener);
                    popup.add(item);
                }

                popup.show(getBody(), e.getX(), e.getY() + musicPane.getHeight());
            }
        }
    }

    private static class RoleRenderer
            extends DefaultListCellRenderer
    {

        public RoleRenderer ()
        {
        }

        @Override
        public Component getListCellRendererComponent (JList list,
                                                       Object value,
                                                       int index,
                                                       boolean isSelected,
                                                       boolean cellHasFocus)
        {
            JComponent c = (JComponent) super.getListCellRendererComponent(
                    list,
                    value,
                    index,
                    isSelected,
                    cellHasFocus);

            if (value instanceof TextRole && isSelected) {
                list.setToolTipText(((TextRole) value).getTip());
            } else if (!(value instanceof TextRole) && isSelected) {
                list.setToolTipText("");
            }

            return c;
        }
    }
}
