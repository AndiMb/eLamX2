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
package de.elamx.drapingui;

import de.elamx.core.DecimalSpinnerEditor;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.Insets;
import java.util.function.DoubleConsumer;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;

/** Eine Zeile aus Beschriftung, Schieber und Zahlenfeld für denselben Wert */
final class SliderRow {

    private final JLabel label;
    private final JSlider slider;
    private final JSpinner spinner;
    private final SpinnerNumberModel model;
    /** Schrittweite des Schiebers */
    private final double step;
    private final DoubleConsumer action;
    private boolean updating;

    /**
     * @param name Name der Bedienelemente, für Tests
     * @param tip Tooltip, kann leer sein
     * @param action übernimmt jeden vom Nutzer gewählten Wert, auch während des Ziehens
     */
    SliderRow(String name, String text, String tip, double minimum, double maximum, double step, double value, DoubleConsumer action) {
        // Leerer Text im Bundle: kein Tooltip
        String toolTip = tip.isEmpty() ? null : tip;
        this.step = step;
        this.action = action;
        label = new JLabel(text);
        slider = new JSlider();
        slider.setName(name + ".slider");
        model = new SpinnerNumberModel(value, minimum, maximum, step);
        spinner = new JSpinner(model);
        spinner.setName(name);
        spinner.setEditor(new DecimalSpinnerEditor(spinner));
        ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setColumns(5);
        label.setLabelFor(spinner);
        label.setToolTipText(toolTip);
        slider.setToolTipText(toolTip);
        spinner.setToolTipText(toolTip);
        slider.setPreferredSize(new Dimension(110, slider.getPreferredSize().height));
        slider.setMinimumSize(new Dimension(60, slider.getPreferredSize().height));
        slider.setMinimum((int) Math.ceil(minimum / step - 1.0e-9));
        slider.setMaximum((int) Math.floor(maximum / step + 1.0e-9));
        setValue(value);
        slider.addChangeListener(e -> {
            if (!updating) {
                accept(Math.clamp(this.step * slider.getValue(), limit(model.getMinimum()), limit(model.getMaximum())), false);
            }
        });
        spinner.addChangeListener(e -> {
            if (!updating) {
                accept(((Number) spinner.getValue()).doubleValue(), true);
            }
        });
    }

    private static double limit(Comparable<?> value) {
        return ((Number) value).doubleValue();
    }

    private void accept(double value, boolean typed) {
        updating = true;
        if (typed) {
            slider.setValue((int) Math.round(value / step));
        } else {
            spinner.setValue(value);
        }
        updating = false;
        action.accept(value);
    }

    /** Neue Grenzen und neuer Wert, ohne die Aktion auszulösen */
    void setRange(double minimum, double maximum, double value) {
        if (limit(model.getMinimum()) == minimum && limit(model.getMaximum()) == maximum) {
            setValue(value);
            return;
        }
        updating = true;
        model.setMinimum(minimum);
        model.setMaximum(maximum);
        // Der Formatierer prüft gegen eigene Grenzen
        spinner.setEditor(new DecimalSpinnerEditor(spinner));
        ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setColumns(5);
        spinner.setValue(value);
        slider.setMinimum((int) Math.ceil(minimum / step - 1.0e-9));
        slider.setMaximum((int) Math.floor(maximum / step + 1.0e-9));
        slider.setValue((int) Math.round(value / step));
        updating = false;
    }

    void setValue(double value) {
        updating = true;
        spinner.setValue(value);
        slider.setValue((int) Math.round(value / step));
        updating = false;
    }

    void setVisible(boolean visible) {
        label.setVisible(visible);
        slider.setVisible(visible);
        spinner.setVisible(visible);
    }

    void addTo(JPanel panel, int row) {
        Insets insets = new Insets(1, 4, 1, 4);
        panel.add(label, new GridBagConstraints(0, row, 1, 1, 0.0, 0.0, GridBagConstraints.LINE_START, GridBagConstraints.NONE, insets, 0, 0));
        panel.add(slider, new GridBagConstraints(1, row, 1, 1, 1.0, 0.0, GridBagConstraints.LINE_START, GridBagConstraints.HORIZONTAL, insets, 0, 0));
        panel.add(spinner, new GridBagConstraints(2, row, 1, 1, 0.0, 0.0, GridBagConstraints.LINE_END, GridBagConstraints.HORIZONTAL, insets, 0, 0));
    }
}
