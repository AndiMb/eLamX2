/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and
 *  numerical methods.
 *
 *  Further information can be found here:
 *  http://www.elamx.de
 *
 *  Copyright (C) 2026 Technische Universität Dresden - Andreas Hauffe
 *
 *  This file is part of eLamX².
 *
 *  eLamX² is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 3 of the License, or
 *  (at your option) any later version.
 *
 *  eLamX² is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with eLamX².  If not, see <http://www.gnu.org/licenses/>.
 */
package de.elamx.micromechanicsui;

import static de.elamx.micromechanicsui.PlyInput.text;

import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.InputForm;
import de.elamx.core.NotesLabel;
import de.elamx.micromechanics.PlyThickness;
import java.awt.BorderLayout;
import java.awt.Dimension;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import org.openide.util.WeakListeners;

/** Lagendicke, Faservolumenanteil und Dichte aus dem Flächengewicht. Gerechnet wird mit jeder Eingabe. */
final class PlyThicknessPanel extends JPanel {

    private final PlyInput input;
    private final InputForm<PlyQuantity> form;
    private final JLabel fraction = new JLabel();
    private final JLabel fractionValue = FormPanel.createValueLabel();
    private final JLabel thickness = FormPanel.createValueLabel();
    private final JLabel density = FormPanel.createValueLabel();
    private final NotesLabel notes;
    // Hält den Listener am Leben, solange es das Feld gibt
    private final java.beans.PropertyChangeListener listener = evt -> update();

    /** @param textWidth Breite der Hinweise */
    PlyThicknessPanel(PlyInput input, int textWidth) {
        super(new BorderLayout());
        this.input = input;
        notes = new NotesLabel(textWidth);
        form = new InputForm<>(PlyThicknessPanel.class, input, PlyQuantity.class);
        JComboBox<Boolean> mode = InputForm.choice(new Boolean[]{false, true}, input.isFromPhi(), phi -> text("mode." + phi), input::setFromPhi);
        form.add(PlyQuantity.AREAL_WEIGHT).add("mode", mode).add(PlyQuantity.RESIN_CONTENT, PlyQuantity.PHI, PlyQuantity.FIBRE_DENSITY, PlyQuantity.MATRIX_DENSITY).arranged();
        mode.setPreferredSize(new Dimension(155, mode.getPreferredSize().height));
        FormPanel result = new FormPanel();
        thickness.setName("thickness");
        result.addWideRow(fraction, fractionValue);
        result.addWideRow(new JLabel(text("thickness")), thickness);
        result.addWideRow(new JLabel(text("density")), density);
        result.addWide(notes);
        result.arrange();
        add(form, BorderLayout.NORTH);
        add(result, BorderLayout.CENTER);
        input.addPropertyChangeListener(WeakListeners.propertyChange(listener, input));
        update();
    }

    private void update() {
        PlyThickness ply = input.calculate();
        boolean phi = input.isFromPhi();
        form.setUsed(PlyQuantity.PHI, phi);
        form.setUsed(PlyQuantity.RESIN_CONTENT, !phi);
        fraction.setText(text(phi ? "resin" : "phi"));
        fractionValue.setText(ply == null ? " " : format(GlobalProperties.FORMAT_PERCENT, 100.0 * (phi ? ply.resinContent() : ply.phi()), "%"));
        thickness.setText(ply == null ? " " : format(GlobalProperties.FORMAT_DOUBLE, ply.thickness(), "mm"));
        density.setText(ply == null ? " " : format(GlobalProperties.FORMAT_DENSITY, ply.density(), "t/mm³"));
        notes.show(input.getNotes());
        revalidate();
    }

    private static String format(String format, double value, String unit) {
        return GlobalProperties.getDefault().getFormat(format).format(value) + " " + unit;
    }

    @Override
    public Dimension getMinimumSize() {
        return getPreferredSize();
    }
}
