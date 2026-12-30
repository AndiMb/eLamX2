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
import de.elamx.coupontests.StrengthUnit;
import java.awt.Dimension;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import org.openide.util.NbBundle;

/** Zahlenliste, Einheit und Art der Streuung. */
final class CouponInputPanel extends FormPanel {

    CouponInputPanel(CouponTestData data) {
        JTextArea values = new JTextArea(data.getText(), 8, 10);
        values.setName("values");
        values.setLineWrap(true);
        values.setWrapStyleWord(true);
        values.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                data.setText(values.getText());
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                data.setText(values.getText());
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }
        });
        JComboBox<Object> unit = new JComboBox<>(StrengthUnit.values());
        if (StrengthUnit.find(data.getUnit()) == null) {
            // Unbekannte Einheit aus einer Datei: Die Auswertung stimmt, nur die Übernahme ins Material ist nicht möglich
            unit.addItem(data.getUnit());
            unit.setSelectedItem(data.getUnit());
        } else {
            unit.setSelectedItem(StrengthUnit.find(data.getUnit()));
        }
        unit.setName("unit");
        unit.addActionListener(e -> data.setUnit(unit.getSelectedItem().toString()));
        JCheckBox modified = new JCheckBox(text("modified"), data.isModifiedCv());
        modified.setName("modified");
        modified.setToolTipText(text("modified.tip"));
        modified.addActionListener(e -> data.setModifiedCv(modified.isSelected()));

        JLabel label = label("values", values);
        addWide(label);
        JScrollPane scroll = new JScrollPane(values);
        scroll.setPreferredSize(new Dimension(305, scroll.getPreferredSize().height));
        addWide(scroll);
        addWideRow(label("unit", unit), unit);
        addWide(modified);
        arrange();
    }

    private static JLabel label(String key, JComponent field) {
        JLabel label = new JLabel(text(key));
        label.setLabelFor(field);
        label.setToolTipText(text(key + ".tip"));
        field.setToolTipText(label.getToolTipText());
        return label;
    }

    private static String text(String key) {
        return NbBundle.getMessage(CouponInputPanel.class, "InputPanel." + key);
    }
}
