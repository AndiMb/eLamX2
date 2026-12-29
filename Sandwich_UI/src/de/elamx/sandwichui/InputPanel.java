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

import de.elamx.laminate.ELamXObject;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.sandwich.CoreTemplate;
import de.elamx.sandwich.EdgeSupport;
import de.elamx.sandwich.MeshQuality;
import de.elamx.sandwich.Quantity;
import de.elamx.sandwich.SandwichInput;
import de.elamx.sandwich.Structure;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import org.openide.util.Lookup;
import org.openide.util.LookupEvent;
import org.openide.util.LookupListener;
import org.openide.util.NbBundle;

/** Eingabe in drei Reitern: Aufbau, Kern, Lagerung und Lasten. */
final class InputPanel extends JTabbedPane implements LookupListener, PropertyChangeListener {

    private final SandwichModuleData data;
    private final SandwichInput input;
    private final Lookup.Result<Laminat> laminates = eLamXLookup.getDefault().lookupResult(Laminat.class);
    private final JComboBox<Laminat> upper = new JComboBox<>();
    private final JComboBox<Laminat> lower = new JComboBox<>();
    private final JCheckBox mirrored = new JCheckBox(text("mirrored"));
    private final JComboBox<Object> template = new JComboBox<>();
    private final JPanel loads = new JPanel(new CardLayout());
    /** Auswahllisten werden gerade gefüllt */
    private boolean updating;

    @SuppressWarnings("this-escape")
    InputPanel(SandwichModuleData data) {
        this.data = data;
        this.input = data.getInput();
        addTab(text("tab.structure"), createStructure());
        addTab(text("tab.core"), createCore());
        loads.add(createPlateLoads(), Structure.PLATE.name());
        loads.add(createBendingLoads(), Structure.BENDING.name());
        addTab(text("tab.loads"), loads);
        laminates.addLookupListener(this);
        data.addPropertyChangeListener(this);
        eLamXLookup.getDefault().addPropertyChangeListener(this);
        update();
    }

    void cleanup() {
        laminates.removeLookupListener(this);
        data.removePropertyChangeListener(this);
        eLamXLookup.getDefault().removePropertyChangeListener(this);
    }

    private static String text(String key) {
        return NbBundle.getMessage(InputPanel.class, "InputPanel." + key);
    }

    /** Zeilen aus Beschriftung und Feld */
    private static final class Form extends JPanel {

        private int row;

        Form() {
            super(new GridBagLayout());
        }

        void add(String key, JComponent field) {
            JLabel label = new JLabel(text(key));
            label.setLabelFor(field);
            String tip = NbBundle.getMessage(InputPanel.class, "InputPanel." + key + ".tip");
            label.setToolTipText(tip.isEmpty() ? null : tip);
            field.setToolTipText(tip.isEmpty() ? null : tip);
            add(label, new GridBagConstraints(0, row, 1, 1, 0.0, 0.0, GridBagConstraints.LINE_START, GridBagConstraints.NONE, new Insets(3, 8, 3, 8), 0, 0));
            add(field, new GridBagConstraints(1, row++, 1, 1, 1.0, 0.0, GridBagConstraints.LINE_START, GridBagConstraints.HORIZONTAL, new Insets(3, 0, 3, 8), 0, 0));
        }

        void addWide(JComponent component) {
            add(component, new GridBagConstraints(0, row++, 2, 1, 1.0, 0.0, GridBagConstraints.LINE_START, GridBagConstraints.HORIZONTAL, new Insets(3, 8, 3, 8), 0, 0));
        }

        Form fill() {
            add(new JLabel(), new GridBagConstraints(0, row, 2, 1, 1.0, 1.0, GridBagConstraints.CENTER, GridBagConstraints.BOTH, new Insets(0, 0, 0, 0), 0, 0));
            return this;
        }
    }

    private void addQuantities(Form form, Quantity... quantities) {
        for (Quantity quantity : quantities) {
            form.add(quantity.name(), new QuantityField(input, quantity));
        }
    }

    /** Auswahlliste mit übersetzten Einträgen */
    private static <T> JComboBox<T> comboBox(T[] values, T selected, Function<T, String> name, Consumer<T> action) {
        JComboBox<T> box = new JComboBox<>(values);
        box.setRenderer(renderer(name));
        box.setSelectedItem(selected);
        box.addActionListener(e -> action.accept(box.getItemAt(box.getSelectedIndex())));
        return box;
    }

    private static <T> DefaultListCellRenderer renderer(Function<T, String> name) {
        return new DefaultListCellRenderer() {
            @Override
            @SuppressWarnings("unchecked")
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, name.apply((T) value), index, selected, focus);
            }
        };
    }

    private JComponent createStructure() {
        Form form = new Form();
        form.add("structure", comboBox(Structure.values(), input.getStructure(), s -> text("structure." + s), input::setStructure));
        addQuantities(form, Quantity.LENGTH, Quantity.WIDTH);
        Function<Laminat, String> name = l -> l == null ? text("noLaminate") : l.getName();
        upper.setRenderer(renderer(name));
        lower.setRenderer(renderer(name));
        // Ein langer Name soll die Spalte nicht verbreitern
        upper.setPrototypeDisplayValue(null);
        upper.setName("upper");
        lower.setName("lower");
        upper.addActionListener(e -> select(data::setUpperLaminate, upper));
        lower.addActionListener(e -> select(data::setLowerLaminate, lower));
        mirrored.setName("mirrored");
        mirrored.setToolTipText(text("mirrored.tip"));
        mirrored.addActionListener(e -> data.setMirrored(mirrored.isSelected()));
        form.add("upper", upper);
        form.addWide(mirrored);
        form.add("lower", lower);
        addQuantities(form, Quantity.CORE_THICKNESS);
        form.add("mesh", comboBox(MeshQuality.values(), input.getMesh(), m -> text("mesh." + m), input::setMesh));
        return form.fill();
    }

    private void select(Consumer<Laminat> target, JComboBox<Laminat> box) {
        if (!updating) {
            target.accept(box.getItemAt(box.getSelectedIndex()));
        }
    }

    private JComponent createCore() {
        Form form = new Form();
        template.setName("template");
        template.addActionListener(e -> {
            if (!updating && template.getSelectedItem() instanceof CoreTemplate selected) {
                selected.getValues().forEach(input::set);
            }
        });
        form.add("template", template);
        for (Quantity quantity : Quantity.values()) {
            if (quantity.isCoreProperty()) {
                addQuantities(form, quantity);
            }
        }
        addQuantities(form, Quantity.CORE_ANGLE);
        return form.fill();
    }

    private JComponent createPlateLoads() {
        Form form = new Form();
        for (int e = 0; e < SandwichInput.EDGES; e++) {
            int edge = e;
            JComboBox<EdgeSupport> box = comboBox(EdgeSupport.values(), input.getEdge(e), s -> text("support." + s), s -> input.setEdge(edge, s));
            box.setName("edge" + e);
            form.add("edge" + e, box);
        }
        addQuantities(form, Quantity.PRESSURE, Quantity.NX, Quantity.NY, Quantity.NXY);
        return form.fill();
    }

    private JComponent createBendingLoads() {
        Form form = new Form();
        addQuantities(form, Quantity.SUPPORT_SPAN, Quantity.LOAD_SPAN, Quantity.FORCE, Quantity.PAD_WIDTH);
        return form.fill();
    }

    private void update() {
        updating = true;
        try {
            List<Laminat> all = laminates.allInstances().stream().map(Laminat.class::cast)
                    .sorted(java.util.Comparator.comparing(ELamXObject::getName, String.CASE_INSENSITIVE_ORDER)).toList();
            fill(upper, all, data.getUpperLaminate());
            fill(lower, all, data.isMirrored() ? data.getUpperLaminate() : data.getLowerLaminate());
            mirrored.setSelected(data.isMirrored());
            lower.setEnabled(!data.isMirrored());

            CoreTemplate found = CoreTemplate.find(input);
            DefaultComboBoxModel<Object> model = new DefaultComboBoxModel<>(CoreTemplate.values());
            if (found == null) {
                model.insertElementAt(text("template.own"), 0);
            }
            template.setModel(model);
            template.setSelectedItem(found == null ? model.getElementAt(0) : found);
            ((CardLayout) loads.getLayout()).show(loads, input.getStructure().name());
        } finally {
            updating = false;
        }
    }

    private static void fill(JComboBox<Laminat> box, List<Laminat> all, Laminat selected) {
        DefaultComboBoxModel<Laminat> model = new DefaultComboBoxModel<>();
        if (selected == null) {
            model.addElement(null);
        }
        all.forEach(model::addElement);
        box.setModel(model);
        box.setSelectedItem(selected);
    }

    @Override
    public void resultChanged(LookupEvent ev) {
        update();
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        boolean renamed = evt.getSource() instanceof Laminat && ELamXObject.PROP_NAME.equals(evt.getPropertyName());
        if (SandwichModuleData.PROP_INPUT.equals(evt.getPropertyName()) || renamed) {
            update();
        }
    }
}
