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

import de.elamx.draping.Body;
import de.elamx.draping.DrapingInput;
import de.elamx.draping.Fabric;
import de.elamx.draping.StartLine;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;

/** Eingabe einer Variante: Körper, Halbzeug und Startlinien */
final class VariantPanel extends JPanel {

    private final Variant variant;
    private final Runnable onChange;
    private final JComboBox<Body> body;
    private final JComboBox<Fabric> fabric;
    private final JComboBox<StartLine> startLine;
    private final JPanel dimensions = new JPanel(new GridBagLayout());
    private final List<SliderRow> dimensionRows = new ArrayList<>();
    private final SliderRow startU;
    private final SliderRow startV;
    private final SliderRow warp;
    private final SliderRow weave;
    private final SliderRow spacing;
    private boolean updating;

    /** @param onChange läuft nach jeder Änderung durch den Nutzer */
    VariantPanel(Variant variant, Runnable onChange) {
        super(new GridBagLayout());
        this.variant = variant;
        this.onChange = onChange;

        body = comboBox("body", Body.values(), "Body.", b -> {
            variant.setBody(b);
            update();
        });
        body.setMaximumRowCount(Body.values().length);
        fabric = comboBox("fabric", Fabric.values(), "Fabric.", f -> {
            variant.fabric = f;
            update();
        });
        startLine = comboBox("startLine", StartLine.values(), "StartLine.", s -> variant.startLine = s);

        JPanel bodyPanel = titled("VariantPanel.body");
        addWide(bodyPanel, 0, body);
        addWide(bodyPanel, 1, dimensions);

        JPanel fabricPanel = titled("VariantPanel.fabric");
        addLabelled(fabricPanel, 0, "fabricType", fabric);
        weave = row(fabricPanel, 1, "weaveAngle", DrapingInput.MIN_WEAVE_ANGLE, DrapingInput.MAX_WEAVE_ANGLE, 1.0, v -> variant.weaveAngle = v);
        spacing = row(fabricPanel, 2, "spacing", 0.1, 1000.0, 0.5, variant::setSpacing);

        JPanel startPanel = titled("VariantPanel.start");
        startU = row(startPanel, 0, "startU", -100.0, 100.0, 1.0, v -> variant.startU = v / 100.0);
        startV = row(startPanel, 1, "startV", -100.0, 100.0, 1.0, v -> variant.startV = v / 100.0);
        warp = row(startPanel, 2, "warpAngle", -90.0, 90.0, 1.0, v -> variant.warpAngle = v);
        addLabelled(startPanel, 3, "startLine", startLine);

        addWide(this, 0, bodyPanel);
        addWide(this, 1, startPanel);
        addWide(this, 2, fabricPanel);
        update();
    }

    private static JPanel titled(String key) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(Texts.get(key)));
        return panel;
    }

    private static void addWide(JPanel panel, int row, JComponent component) {
        panel.add(component, new GridBagConstraints(0, row, 3, 1, 1.0, 0.0, GridBagConstraints.LINE_START, GridBagConstraints.HORIZONTAL,
                new Insets(component instanceof JPanel ? 0 : 2, component instanceof JPanel ? 0 : 4, 0, component instanceof JPanel ? 0 : 4), 0, 0));
    }

    private static void addLabelled(JPanel panel, int row, String key, JComponent component) {
        JLabel label = new JLabel(Texts.get("VariantPanel." + key));
        label.setLabelFor(component);
        String tip = Texts.get("VariantPanel." + key + ".tip");
        label.setToolTipText(tip);
        component.setToolTipText(tip);
        Insets insets = new Insets(2, 4, 2, 4);
        panel.add(label, new GridBagConstraints(0, row, 1, 1, 0.0, 0.0, GridBagConstraints.LINE_START, GridBagConstraints.NONE, insets, 0, 0));
        panel.add(component, new GridBagConstraints(1, row, 2, 1, 1.0, 0.0, GridBagConstraints.LINE_START, GridBagConstraints.HORIZONTAL, insets, 0, 0));
    }

    private SliderRow row(JPanel panel, int row, String key, double minimum, double maximum, double step, DoubleConsumer action) {
        SliderRow r = new SliderRow(key, Texts.get("VariantPanel." + key), Texts.get("VariantPanel." + key + ".tip"), minimum, maximum, step,
                Math.clamp(0.0, minimum, maximum), v -> {
                    action.accept(v);
                    onChange.run();
                });
        r.addTo(panel, row);
        return r;
    }

    private <T> JComboBox<T> comboBox(String name, T[] values, String prefix, Consumer<T> action) {
        JComboBox<T> box = new JComboBox<>(values);
        box.setName(name);
        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, value == null ? "" : Texts.get(prefix + value), index, selected, focus);
            }
        });
        box.addActionListener(e -> {
            if (!updating) {
                action.accept(box.getItemAt(box.getSelectedIndex()));
                onChange.run();
            }
        });
        return box;
    }

    /** Zeigt die Werte der Variante, ohne eine Änderung zu melden. */
    void update() {
        updating = true;
        body.setSelectedItem(variant.getBody());
        fabric.setSelectedItem(variant.fabric);
        startLine.setSelectedItem(variant.startLine);
        updating = false;
        List<Body.Parameter> parameters = variant.getBody().getParameters();
        if (dimensions.getClientProperty("body") != variant.getBody()) {
            dimensions.putClientProperty("body", variant.getBody());
            dimensions.removeAll();
            dimensionRows.clear();
            for (int i = 0; i < parameters.size(); i++) {
                Body.Parameter p = parameters.get(i);
                int index = i;
                String key = "Dimension." + p.dimension().name();
                SliderRow r = new SliderRow(p.dimension().name(), Texts.get(key), Texts.get(key + ".tip"), p.minimum(), p.maximum(), 1.0, variant.getValue(i), v -> {
                    variant.setValue(index, v);
                    updateSpacing();
                    onChange.run();
                });
                r.addTo(dimensions, i);
                dimensionRows.add(r);
            }
            dimensions.revalidate();
        } else {
            for (int i = 0; i < parameters.size(); i++) {
                dimensionRows.get(i).setValue(variant.getValue(i));
            }
        }
        startU.setValue(Math.rint(1000.0 * variant.startU) / 10.0);
        startV.setValue(Math.rint(1000.0 * variant.startV) / 10.0);
        warp.setValue(variant.warpAngle);
        weave.setValue(variant.weaveAngle);
        weave.setVisible(variant.fabric == Fabric.WOVEN);
        updateSpacing();
    }

    /** Die Grenzen der Maschenweite hängen von der Größe des Körpers ab. */
    private void updateSpacing() {
        spacing.setRange(variant.getMinimumSpacing(), variant.getMaximumSpacing(), variant.getSpacing());
    }
}
