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
package de.elamx.coupontestsui;

import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.InputForm;
import de.elamx.core.NotesLabel;
import de.elamx.coupontests.StrengthBasis;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.eLamXLookup;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.util.NbBundle;

/** Auswahl, welcher Versuchswert in welche Festigkeit übernommen wird. */
final class TakeOverPanel extends FormPanel {

    private final CouponTestData data;
    private final JComboBox<DefaultMaterial> material;
    private final JComboBox<StrengthTarget> target = new JComboBox<>();
    private final JComboBox<StrengthBasis> basis;
    private final JSpinner factor = new JSpinner(new SpinnerNumberModel(1.0, 0.001, 1.0, 0.05));
    private final JLabel oldValue = createValueLabel();
    private final JLabel newValue = createValueLabel();
    private final JLabel name = new JLabel(" ");
    private final NotesLabel notes = new NotesLabel(400);
    private Runnable listener = () -> {
    };

    TakeOverPanel(CouponTestData data) {
        this.data = data;
        List<DefaultMaterial> materials = new ArrayList<>(eLamXLookup.getDefault().lookupAll(DefaultMaterial.class));
        materials.sort(Comparator.comparing(DefaultMaterial::getName, String.CASE_INSENSITIVE_ORDER));
        material = InputForm.choice(materials.toArray(new DefaultMaterial[0]), materials.isEmpty() ? null : materials.get(0), DefaultMaterial::getName, m -> showTargets());
        basis = InputForm.choice(StrengthBasis.values(), StrengthBasis.B, TakeOver::getName, b -> update());
        target.addActionListener(e -> update());
        factor.setLocale(GlobalProperties.getDefault().getActualLocale());
        factor.setEditor(new JSpinner.NumberEditor(factor, "0.0##"));
        factor.addChangeListener(e -> update());
        add("material", material);
        add("target", target);
        add("basis", basis);
        add("factor", factor);
        add("old", oldValue);
        add("new", newValue);
        add("name", name);
        addWide(notes);
        arrange();
        showTargets();
    }

    private void add(String key, JComponent component) {
        component.setName(key);
        component.setPreferredSize(new Dimension(300, component.getPreferredSize().height));
        JLabel label = new JLabel(text(key));
        label.setLabelFor(component);
        label.setToolTipText(text(key + ".tip"));
        component.setToolTipText(label.getToolTipText());
        addWideRow(label, component);
    }

    private static String text(String key) {
        return NbBundle.getMessage(TakeOverPanel.class, "TakeOverPanel." + key);
    }

    private void showTargets() {
        DefaultMaterial selected = getSelected(material);
        int index = Math.max(0, target.getSelectedIndex());
        List<StrengthTarget> targets = selected == null ? List.of() : StrengthTarget.of(selected);
        target.setModel(new DefaultComboBoxModel<>(targets.toArray(new StrengthTarget[0])));
        if (!targets.isEmpty()) {
            target.setSelectedIndex(Math.min(index, targets.size() - 1));
        }
        update();
    }

    private static <T> T getSelected(JComboBox<T> box) {
        return box.getItemAt(box.getSelectedIndex());
    }

    TakeOver getTakeOver() {
        return new TakeOver(data, getSelected(material), getSelected(target), getSelected(basis), ((Number) factor.getValue()).doubleValue());
    }

    private void update() {
        TakeOver takeOver = getTakeOver();
        String error = takeOver.getError();
        boolean known = takeOver.material() != null && takeOver.target() != null;
        oldValue.setText(known ? format(takeOver.target().getter().applyAsDouble(takeOver.material())) : " ");
        newValue.setText(error == null ? format(takeOver.getValue()) : " ");
        name.setText(error == null ? takeOver.getName() : " ");
        name.setToolTipText(name.getText());
        notes.show(error != null ? List.of(error) : data.getResult().raw().notes());
        listener.run();
    }

    private static String format(double value) {
        return GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_STRESS).format(value) + " MPa";
    }

    /** Fragt nach der Übernahme und führt sie aus. */
    static void show(CouponTestData data) {
        TakeOverPanel panel = new TakeOverPanel(data);
        DialogDescriptor dialog = new DialogDescriptor(panel, text("title"));
        panel.listener = () -> dialog.setValid(panel.getTakeOver().getError() == null);
        panel.listener.run();
        if (DialogDisplayer.getDefault().notify(dialog) == NotifyDescriptor.OK_OPTION) {
            panel.getTakeOver().apply();
        }
    }
}
