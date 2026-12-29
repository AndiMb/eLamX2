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

import de.elamx.core.DecimalSpinnerEditor;
import de.elamx.core.GlobalProperties;
import de.elamx.laminate.Laminat;
import de.elamx.sandwich.Quantity;
import de.elamx.sandwich.SandwichResult;
import de.view3d.View3D;
import de.view3d.scene.ColorRGBA;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.text.DecimalFormat;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import org.openide.util.NbBundle;

/** Auswahl der Darstellung; zeichnet die 3D-Ansicht. */
final class ResultView extends JPanel {

    private final SandwichModuleData data;
    private final View3D view3D;
    private final JComboBox<Object> field = new JComboBox<>();
    private final JSpinner factor = new JSpinner(new SpinnerNumberModel(1.0, 0.0, 50.0, 0.5));
    private boolean updating;

    ResultView(SandwichModuleData data, View3D view3D) {
        super(new GridBagLayout());
        this.data = data;
        this.view3D = view3D;
        setBorder(BorderFactory.createTitledBorder(NbBundle.getMessage(ResultView.class, "ResultView.title")));
        factor.setEditor(new DecimalSpinnerEditor(factor));
        field.setName("field");
        addRow(0, "ResultView.field", field);
        addRow(1, "ResultView.factor", factor);
        field.addActionListener(e -> draw());
        factor.addChangeListener(e -> draw());
        view3D.setShowHud(true);
        update();
    }

    private void addRow(int row, String key, JComponent component) {
        Insets insets = new Insets(3, 4, 3, 4);
        add(new JLabel(NbBundle.getMessage(ResultView.class, key)), new GridBagConstraints(0, row, 1, 1, 0.0, 0.0,
                GridBagConstraints.LINE_START, GridBagConstraints.NONE, insets, 0, 0));
        add(component, new GridBagConstraints(1, row, 1, 1, 1.0, 0.0,
                GridBagConstraints.LINE_START, GridBagConstraints.HORIZONTAL, insets, 0, 0));
    }

    /** Eintrag für eine Beulform */
    private record Mode(int number, double factor) {
        @Override
        public String toString() {
            return NbBundle.getMessage(ResultView.class, "ResultView.mode", number + 1,
                    GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_EIGENVALUE).format(factor));
        }
    }

    /** Nach einem neuen Ergebnis oder einer geänderten Eingabe */
    void update() {
        SandwichResult result = data.getResult();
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

    private void draw() {
        if (updating) {
            return;
        }
        SandwichResult result = data.getResult();
        if (result == null) {
            view3D.setShape3D(SandwichShape.undeformed(data.getInput(), getThickness(data.isMirrored() ? data.getUpperLaminate() : data.getLowerLaminate()),
                    getThickness(data.getUpperLaminate())), 1.0);
            view3D.setHUDImage(null);
            return;
        }
        Mode mode = field.getSelectedItem() instanceof Mode m ? m : null;
        ResultField shown = mode == null ? (ResultField) field.getSelectedItem() : ResultField.MODE;
        SandwichShape shape = SandwichShape.of(result, shown, mode == null ? 0 : mode.number(), ((Number) factor.getValue()).doubleValue());
        view3D.setShape3D(shape.getMeshes(), 1.0);
        view3D.setHUDImage(createLegend(String.valueOf(field.getSelectedItem()), shown, shape));
    }

    /** Ohne Laminat eine dünne Schicht, damit die Struktur trotzdem zu sehen ist */
    private double getThickness(Laminat laminate) {
        double thickness = laminate == null ? 0.0 : laminate.getThickness();
        return thickness > 0.0 ? thickness : 0.02 * data.getInput().get(Quantity.CORE_THICKNESS);
    }

    /** Farbskala mit den Grenzwerten. Der Hintergrund der 3D-Ansicht ist auch im dunklen Design hell. */
    private BufferedImage createLegend(String title, ResultField shown, SandwichShape shape) {
        DecimalFormat format = GlobalProperties.getDefault().getFormat(shown.isReserve() ? GlobalProperties.FORMAT_RESERVE_FACTOR : GlobalProperties.FORMAT_DISPLACEMENT);
        // Bei Reservefaktoren steht der kleinste Wert bei Rot
        String red = format(format, shown.isReserve() ? shape.getMinimum() : shape.getMaximum());
        String blue = format(format, shown.isReserve() ? shape.getMaximum() : shape.getMinimum());
        Font font = getFont();
        FontMetrics metrics = getFontMetrics(font);
        int line = metrics.getHeight();
        int bar = 8 * line;
        int width = Math.max(metrics.stringWidth(title), 24 + Math.max(metrics.stringWidth(red), metrics.stringWidth(blue))) + 20;
        BufferedImage image = new BufferedImage(width, bar + 2 * line + 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(font);
        g.setColor(Color.BLACK);
        g.drawString(title, 10, 8 + metrics.getAscent());
        int top = 16 + line;
        for (int i = 0; i < bar; i++) {
            ColorRGBA c = SandwichShape.rainbow(1.0 - (double) i / (bar - 1));
            g.setColor(new Color(c.red(), c.green(), c.blue()));
            g.fillRect(10, top + i, 16, 1);
        }
        g.setColor(Color.BLACK);
        g.drawRect(10, top, 16, bar);
        g.drawString(red, 34, top + metrics.getAscent());
        g.drawString(blue, 34, top + bar - metrics.getDescent());
        g.dispose();
        return image;
    }

    private static String format(DecimalFormat format, double value) {
        return Double.isNaN(value) ? "–" : Double.isInfinite(value) ? "∞" : format.format(value);
    }
}
