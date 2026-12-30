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
package de.elamx.profileui;

import de.elamx.clt.calculation.InputCheck;
import de.elamx.clt.plate.Input;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plateui.buckling.BucklingModuleData;
import de.elamx.clt.plateui.deformation.DeformationModuleData;
import de.elamx.clt.plateui.stiffenerui.DefaultStiffenerProperties;
import de.elamx.clt.plateui.vibration.VibrationModuleData;
import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.InputForm;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.laminate.modules.eLamXModuleData;
import de.elamx.profile.ProfileResult;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.util.NbBundle;

/** Legt aus einem Profil eine Steife in einer Plattenberechnung an. Sie wird wie jede andere Steife gespeichert. */
final class StiffenerPanel extends FormPanel {

    private final JComboBox<Target> target;
    private final JComboBox<Integer> direction;
    private final JFormattedTextField position = new JFormattedTextField(new DefaultFormatterFactory(
            new NumberFormatter(GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_THICKNESS))), 0.0);
    private final JComboBox<Boolean> side;

    /** Plattenberechnung, die Steifen kennt */
    record Target(eLamXModuleData data, Input input) {

        @Override
        public String toString() {
            return data.getName() + " - " + data.getLaminat().getName();
        }
    }

    private StiffenerPanel(List<Target> targets) {
        target = InputForm.choice(targets.toArray(Target[]::new), targets.get(0), Target::toString, value -> {
        });
        direction = InputForm.choice(new Integer[]{StiffenerProperties.X_DIRECTION, StiffenerProperties.Y_DIRECTION}, StiffenerProperties.X_DIRECTION,
                value -> value == StiffenerProperties.X_DIRECTION ? "x" : "y", value -> {
                });
        side = InputForm.choice(new Boolean[]{true, false}, true, lower -> text("side." + lower), value -> {
        });
        position.setColumns(8);
        position.setHorizontalAlignment(SwingConstants.RIGHT);
        add("target", target);
        add("direction", direction);
        add("position", position);
        add("side", side);
        arrange();
        setPreferredSize(new Dimension(420, getPreferredSize().height));
    }

    private void add(String key, JComponent component) {
        JLabel label = new JLabel(text(key));
        label.setLabelFor(component);
        String tip = text(key + ".tip");
        label.setToolTipText(tip);
        component.setToolTipText(tip);
        component.setName(key);
        addWideRow(label, component);
    }

    private static String text(String key, Object... parameters) {
        return NbBundle.getMessage(StiffenerPanel.class, "StiffenerPanel." + key, parameters);
    }

    /** @return alle Plattenberechnungen des Projekts */
    static List<Target> getTargets() {
        List<Target> targets = new ArrayList<>();
        for (Laminat laminate : eLamXLookup.getDefault().lookupAll(Laminat.class)) {
            laminate.getLookup().lookupAll(BucklingModuleData.class).forEach(data -> targets.add(new Target(data, data.getBucklingInput())));
            laminate.getLookup().lookupAll(DeformationModuleData.class).forEach(data -> targets.add(new Target(data, data.getDeformationInput())));
            laminate.getLookup().lookupAll(VibrationModuleData.class).forEach(data -> targets.add(new Target(data, data.getVibrationInput())));
        }
        return targets;
    }

    static void show(ProfileModuleData data) {
        ProfileResult result = data.getResult();
        List<Target> targets = getTargets();
        if (targets.isEmpty()) {
            InputCheck.reject(text("noTarget"));
            return;
        }
        StiffenerPanel panel = new StiffenerPanel(targets);
        if (DialogDisplayer.getDefault().notify(new DialogDescriptor(panel, text("title"))) != DialogDescriptor.OK_OPTION) {
            return;
        }
        Target selected = panel.target.getItemAt(panel.target.getSelectedIndex());
        String error = add(result.stiffener(), data.getName(), selected.input(), panel.direction.getItemAt(panel.direction.getSelectedIndex()),
                ((Number) panel.position.getValue()).doubleValue(), panel.side.getItemAt(panel.side.getSelectedIndex()));
        if (error != null) {
            InputCheck.reject(error);
        }
    }

    /**
     * Legt die Steife an. Ihr Flächenmoment gilt um die Anschlussfläche, denn die Plattenrechnung verwendet keinen Hebelarm.
     *
     * @param position Abstand von der Plattenmitte
     * @param lower ob die Unterseite des Profils an der Platte liegt
     * @return Meldung, wenn das nicht geht, sonst {@code null}
     */
    static String add(ProfileResult.Stiffener stiffener, String name, Input plate, int direction, double position, boolean lower) {
        double limit = (direction == StiffenerProperties.X_DIRECTION ? plate.getWidth() : plate.getLength()) / 2.0;
        if (!(Math.abs(position) <= limit)) {
            return text("outside", limit);
        }
        plate.addStiffenerProperty(new DefaultStiffenerProperties(name, direction, position, stiffener.e(), stiffener.getI(lower), stiffener.g(), stiffener.j(),
                stiffener.getDistance(lower), stiffener.area(), stiffener.density()));
        return null;
    }
}
