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
package de.elamx.laminateditor;

import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.NotesLabel;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.failure.Criterion;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JTextField;
import org.openide.util.NbBundle;
import org.openide.util.lookup.Lookups;

/** Eingabe von zwei Versagenskriterien mit ihrem Lastniveau. */
final class CriteriaPanel extends FormPanel {

    /** Auswahl mit einem Eintrag für kein Kriterium */
    record Choice(Criterion criterion) {

        @Override
        public String toString() {
            return criterion == null ? text("none") : criterion.getDisplayName();
        }
    }

    private final JComboBox<Choice> first;
    private final JComboBox<Choice> second;
    private final JFormattedTextField firstLevel;
    private final JFormattedTextField secondLevel;
    private final JCheckBox allLayers = new JCheckBox(text("allLayers"), true);

    CriteriaPanel(DataLayer layer) {
        first = createChoice("criterion", layer.getCriterion(), false);
        second = createChoice("criterion2", layer.getSecondCriterion(), true);
        firstLevel = createLevel("level", layer.getCriterionLevel());
        secondLevel = createLevel("level2", layer.getSecondCriterionLevel());
        allLayers.setName("allLayers");

        addWideRow(new JLabel(text("first")), first);
        addRow(createLevelLabel(), firstLevel);
        addWideRow(new JLabel(text("second")), second);
        addRow(createLevelLabel(), secondLevel);
        addWide(allLayers);
        NotesLabel notes = new NotesLabel(380);
        addWide(notes);
        arrange();
        second.addActionListener(e -> update(notes));
        update(notes);
    }

    private void update(NotesLabel notes) {
        secondLevel.setEnabled(getSelected(second) != null);
        notes.show(List.of(text("levels"), text("olderVersions")));
    }

    static String text(String key) {
        return NbBundle.getMessage(CriteriaPanel.class, "CriteriaPanel." + key);
    }

    /** @return Kriterien nach Namen, davor auf Wunsch der Eintrag für keines */
    static List<Choice> getChoices(boolean withNone) {
        Collection<? extends Criterion> criteria = Lookups.forPath("elamx/failurecriteria").lookupAll(Criterion.class);
        List<Choice> choices = new ArrayList<>(criteria.stream().map(Choice::new).sorted(Comparator.comparing(Choice::toString, String.CASE_INSENSITIVE_ORDER)).toList());
        if (withNone) {
            choices.add(0, new Choice(null));
        }
        return choices;
    }

    private static JComboBox<Choice> createChoice(String name, Criterion selected, boolean withNone) {
        JComboBox<Choice> box = new JComboBox<>(getChoices(withNone).toArray(new Choice[0]));
        box.setName(name);
        box.setSelectedItem(new Choice(selected));
        return box;
    }

    private static JLabel createLevelLabel() {
        JLabel label = new JLabel(text("level"));
        label.setToolTipText(text("level.tip"));
        return label;
    }

    private static JFormattedTextField createLevel(String name, double level) {
        JFormattedTextField field = new JFormattedTextField(GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_DOUBLE));
        field.setName(name);
        field.setColumns(8);
        field.setHorizontalAlignment(JTextField.RIGHT);
        field.setToolTipText(text("level.tip"));
        field.setValue(level);
        return field;
    }

    private static Criterion getSelected(JComboBox<Choice> box) {
        return ((Choice) box.getSelectedItem()).criterion();
    }

    private static double getLevel(JFormattedTextField field) throws ParseException {
        field.commitEdit();
        double level = ((Number) field.getValue()).doubleValue();
        if (level > 0.0 && level <= DataLayer.MAX_LEVEL) {
            return level;
        }
        throw new ParseException(field.getText(), 0);
    }

    boolean isForAllLayers() {
        return allLayers.isSelected();
    }

    /** @throws ParseException wenn ein Lastniveau ungültig ist; dann bleiben alle Lagen unverändert */
    void apply(List<DataLayer> layers) throws ParseException {
        double level = getLevel(firstLevel);
        double level2 = getSelected(second) == null ? 1.0 : getLevel(secondLevel);
        for (DataLayer layer : layers) {
            layer.setCriterion(getSelected(first));
            layer.setCriterionLevel(level);
            layer.setSecondCriterion(getSelected(second));
            layer.setSecondCriterionLevel(level2);
        }
    }
}
