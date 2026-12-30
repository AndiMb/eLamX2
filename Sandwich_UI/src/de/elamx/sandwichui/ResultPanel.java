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
package de.elamx.sandwichui;

import de.elamx.clt.plateui.View3DLegend;
import de.elamx.core.DecimalSpinnerEditor;
import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.laminate.Laminat;
import de.elamx.sandwich.Quantity;
import de.elamx.sandwich.Reserve;
import de.elamx.sandwich.SandwichInput;
import de.elamx.sandwich.SandwichResult;
import de.elamx.sandwich.Structure;
import de.view3d.View3D;
import java.awt.Dimension;
import java.awt.Insets;
import java.text.DecimalFormat;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JToolBar;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import org.openide.util.ImageUtilities;
import org.openide.util.NbBundle;
import org.openide.util.NbPreferences;

/** Zahlen und Nachweise, dazu die Auswahl der Darstellung; zeichnet die 3D-Ansicht. */
final class ResultPanel extends FormPanel {

    /** In dieser Breite brechen die Warnungen um. */
    private static final int TEXT_WIDTH = 285;

    private final SandwichModuleData data;
    private final View3D view3D;
    private final JLabel deflection = createValueLabel();
    private final JLabel critical = createValueLabel();
    private final JLabel warnings = new JLabel();
    private final ReserveTable reserves = new ReserveTable();
    private final JLabel place = createValueLabel();
    private final JLabel detail = createValueLabel();
    private final JComboBox<Object> field = new JComboBox<>();
    private final JSpinner factor = new JSpinner(new SpinnerNumberModel(1.0, 0.0, 50.0, 0.1));
    private final View3D.AdditionalGeometryButton forces;
    private boolean updating;

    ResultPanel(SandwichModuleData data, View3D view3D) {
        this.data = data;
        this.view3D = view3D;
        setBorder(BorderFactory.createTitledBorder(text("title")));
        factor.setEditor(new DecimalSpinnerEditor(factor));
        detail.setHorizontalAlignment(SwingConstants.LEADING);
        field.setName("field");
        // Ein langer Eintrag soll die Spalte nicht verbreitern
        field.setPreferredSize(new Dimension(120, field.getPreferredSize().height));
        reserves.getSelectionModel().addListSelectionListener(e -> showSelected());
        field.addActionListener(e -> draw());
        factor.addChangeListener(e -> draw());

        addWideRow(new JLabel(text("deflection")), deflection);
        addWideRow(new JLabel(text("critical")), critical);
        addWide(warnings);
        addWide(new JScrollPane(reserves));
        addWideRow(new JLabel(text("place")), place);
        addWide(detail);
        addWide(new JLabel(text("field")));
        addWide(field);
        addWide(new JLabel(text("factor")));
        addWide(factor);
        arrange();
        forces = createForcesButton(view3D);
        View3DLegend.addButton(view3D, "Sandwich.legendButton.selected");
        update();
    }

    private static View3D.AdditionalGeometryButton createForcesButton(View3D view3D) {
        String preference = "Sandwich.forcesButton.selected";
        View3D.AdditionalGeometryButton button = new View3D.AdditionalGeometryButton(view3D);
        button.setName("forces");
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setIcon(ImageUtilities.loadImageIcon("de/elamx/clt/plateui/resources/force.png", false));
        button.setToolTipText(text("forces.tip"));
        button.setSelected(NbPreferences.forModule(ResultPanel.class).getBoolean(preference, true));
        button.addActionListener(e -> NbPreferences.forModule(ResultPanel.class).putBoolean(preference, button.isSelected()));
        JToolBar bar = new JToolBar();
        bar.add(button);
        view3D.addAdditionalButtonBar(bar);
        return button;
    }

    private static String text(String key, Object... parameters) {
        return NbBundle.getMessage(ResultPanel.class, "ResultPanel." + key, parameters);
    }

    /** Eintrag für eine Beulform */
    private record Mode(int number, double factor) {
        @Override
        public String toString() {
            return text("mode", number + 1, GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_EIGENVALUE).format(factor));
        }
    }

    /** Nach einem neuen Ergebnis oder einer geänderten Eingabe */
    void update() {
        SandwichResult result = data.getResult();
        deflection.setText(result == null ? " " : GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_DISPLACEMENT).format(result.getDeflection()));
        critical.setText(result == null || result.getCriticalCheck() == null ? " "
                : ReserveTable.format(result.getReserves().get(result.getCriticalCheck()).value()));
        showWarnings(result);
        reserves.show(result);
        showSelected();

        updating = true;
        Object selected = field.getSelectedItem();
        DefaultComboBoxModel<Object> model = new DefaultComboBoxModel<>(new Object[]{ResultField.DEFLECTION, ResultField.FACE_TOP, ResultField.FACE_BOTTOM, ResultField.CORE});
        if (result != null) {
            double[] eigenvalues = result.getEigenvalues();
            for (int m = 0; m < eigenvalues.length; m++) {
                model.addElement(new Mode(m, eigenvalues[m]));
            }
        }
        field.setModel(model);
        if (selected instanceof ResultField) {
            field.setSelectedItem(selected);
        } else if (selected instanceof Mode mode && model.getSize() > 4 + mode.number()) {
            field.setSelectedIndex(4 + mode.number());
        }
        field.setEnabled(result != null);
        factor.setEnabled(result != null);
        updating = false;
        draw();
    }

    private void showWarnings(SandwichResult result) {
        warnings.setVisible(result != null && !result.getWarnings().isEmpty());
        if (warnings.isVisible()) {
            StringBuilder html = new StringBuilder("<html><table cellpadding=0 cellspacing=0 width=").append(TEXT_WIDTH).append('>');
            for (String warning : result.getWarnings()) {
                html.append("<tr><td>\u26a0 ").append(warning.replace("&", "&amp;").replace("<", "&lt;")).append("</td></tr>");
            }
            warnings.setText(html.append("</table></html>").toString());
        }
    }

    private void showSelected() {
        Reserve reserve = reserves.getSelected();
        place.setText(reserve == null ? " " : ReserveTable.getPlace(reserve));
        boolean empty = reserve == null || reserve.detail().isEmpty();
        detail.setText(empty ? " " : text("detail", reserve.detail()));
        detail.setToolTipText(empty ? null : reserve.detail());
    }

    private void draw() {
        if (updating) {
            return;
        }
        SandwichResult result = data.getResult();
        if (result == null) {
            SandwichShape shape = SandwichShape.undeformed(data.getInput(), getThickness(data.isMirrored() ? data.getUpperLaminate() : data.getLowerLaminate()),
                    getThickness(data.getUpperLaminate()));
            view3D.setShape3D(shape.getMeshes(), 1.0);
            forces.setGeo(shape.getForces(data.getInput()));
            view3D.setHUDImage(null);
            return;
        }
        Mode mode = field.getSelectedItem() instanceof Mode m ? m : null;
        ResultField shown = mode == null ? (ResultField) field.getSelectedItem() : ResultField.MODE;
        SandwichShape shape = SandwichShape.of(result, shown, mode == null ? 0 : mode.number(), ((Number) factor.getValue()).doubleValue());
        view3D.setShape3D(shape.getMeshes(), 1.0);
        forces.setGeo(shape.getForces(result.getInput()));
        View3DLegend.show(view3D, NbBundle.getMessage(ResultPanel.class, "SandwichModuleData.name"), getLegend(result.getInput(), shown, shape));
    }

    /** Ohne Laminat eine dünne Schicht, damit die Struktur trotzdem zu sehen ist */
    private double getThickness(Laminat laminate) {
        double thickness = laminate == null ? 0.0 : laminate.getThickness();
        return thickness > 0.0 ? thickness : 0.02 * data.getInput().get(Quantity.CORE_THICKNESS);
    }

    /** Eingabe und Grenzwerte der Farben */
    private String getLegend(SandwichInput input, ResultField shown, SandwichShape shape) {
        StringBuilder html = new StringBuilder();
        addLines(html, input, Quantity.LENGTH, Quantity.WIDTH, Quantity.CORE_THICKNESS);
        if (input.getStructure() == Structure.PLATE) {
            for (int e = 0; e < SandwichInput.EDGES; e++) {
                addLine(html, InputPanel.text("edge" + e), InputPanel.text("support." + input.getEdge(e)));
            }
            addLines(html, input, Quantity.PRESSURE, Quantity.NX, Quantity.NY, Quantity.NXY);
        } else {
            addLines(html, input, Quantity.SUPPORT_SPAN, Quantity.LOAD_SPAN, Quantity.FORCE);
        }
        addLine(html, text("field"), String.valueOf(field.getSelectedItem()));
        DecimalFormat format = GlobalProperties.getDefault().getFormat(shown.isReserve() ? GlobalProperties.FORMAT_RESERVE_FACTOR : GlobalProperties.FORMAT_DISPLACEMENT);
        // Bei Reservefaktoren ist der kleinste Wert rot
        addLine(html, text("minimum"), text(shown.isReserve() ? "red" : "blue", format(format, shape.getMinimum())));
        addLine(html, text("maximum"), text(shown.isReserve() ? "blue" : "red", format(format, shape.getMaximum())));
        return html.toString();
    }

    private static void addLines(StringBuilder html, SandwichInput input, Quantity... quantities) {
        for (Quantity quantity : quantities) {
            addLine(html, InputPanel.text(quantity.name()), QuantityField.getFormat(quantity).format(input.get(quantity)));
        }
    }

    private static void addLine(StringBuilder html, String label, String value) {
        html.append(label.replace("<html>", "").replace("</html>", "")).append(' ').append(value).append("<br>");
    }

    private static String format(DecimalFormat format, double value) {
        return Double.isNaN(value) ? "–" : Double.isInfinite(value) ? "∞" : format.format(value);
    }
}
