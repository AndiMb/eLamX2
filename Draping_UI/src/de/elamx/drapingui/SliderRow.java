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
import de.elamx.core.FormPanel;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.util.function.DoubleConsumer;
import javax.swing.JLabel;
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
        label = createLabel(text, toolTip);
        slider = new JSlider();
        slider.setName(name + ".slider");
        model = new SpinnerNumberModel(value, minimum, maximum, step);
        spinner = new JSpinner(model);
        spinner.setName(name);
        spinner.setEditor(new DecimalSpinnerEditor(spinner));
        ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField().setColumns(5);
        label.setLabelFor(spinner);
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

    void addTo(FormPanel panel) {
        panel.addRow(label, slider, spinner);
    }

    /** @return Beschriftung; alle sind gleich breit, damit die Schieber in allen Feldern an derselben Stelle beginnen */
    static JLabel createLabel(String text, String toolTip) {
        JLabel label = new JLabel(text);
        label.setToolTipText(toolTip == null || toolTip.isEmpty() ? null : toolTip);
        FontMetrics metrics = label.getFontMetrics(label.getFont());
        int width = metrics.stringWidth(Texts.get("DrapingTopComponent.lockingAngle"));
        for (String key : new String[]{"fabricType", "weaveAngle", "spacing", "startU", "startV", "warpAngle", "startLine"}) {
            width = Math.max(width, metrics.stringWidth(Texts.get("VariantPanel." + key)));
        }
        for (de.elamx.draping.Dimension dimension : de.elamx.draping.Dimension.values()) {
            width = Math.max(width, metrics.stringWidth(Texts.get("Dimension." + dimension)));
        }
        label.setPreferredSize(new Dimension(width + 2, label.getPreferredSize().height));
        return label;
    }
}
