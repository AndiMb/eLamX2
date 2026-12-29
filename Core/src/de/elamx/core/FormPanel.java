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
package de.elamx.core;

import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import javax.swing.GroupLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.LayoutStyle;
import javax.swing.SwingConstants;

/**
 * Eingabe- oder Ergebnisfeld der Bedienspalte in der Aufteilung, die auch die
 * mit dem Formulareditor gebauten Fenster haben: Beschriftungen links,
 * Zahlenfelder gleich breit und rechtsbündig, Abstände der Plattform.
 * Nach dem Hinzufügen der Zeilen ist {@link #arrange()} aufzurufen.
 */
public class FormPanel extends JPanel {

    /** Eine Zeile; ohne Beschriftung geht das Feld über die ganze Breite */
    private record Row(JLabel label, JComponent slider, JComponent field, boolean wide) {
    }

    private final List<Row> rows = new ArrayList<>();

    /** Zahlenfeld oder gleich breite Auswahl am rechten Rand */
    public void addRow(JLabel label, JComponent field) {
        rows.add(new Row(label, null, field, false));
    }

    /** Schieber, daneben das Zahlenfeld für denselben Wert */
    public void addRow(JLabel label, JComponent slider, JComponent field) {
        rows.add(new Row(label, slider, field, false));
    }

    /** Auswahl oder Ergebnis, das den Platz neben der Beschriftung füllt */
    public void addWideRow(JLabel label, JComponent field) {
        rows.add(new Row(label, null, field, true));
    }

    /** Element über die ganze Breite */
    public void addWide(JComponent component) {
        rows.add(new Row(null, null, component, true));
    }

    /** Entfernt alle Zeilen. */
    public void clear() {
        rows.clear();
        removeAll();
    }

    /**
     * @return Beschriftung für ein Ergebnis, rechtsbündig. Ihre Breite hängt nicht vom Text ab, damit ein langer Text die Spalte nicht
     * verbreitert.
     */
    public static JLabel createValueLabel() {
        JLabel label = new JLabel(" ", SwingConstants.RIGHT);
        label.setPreferredSize(new Dimension(50, label.getPreferredSize().height));
        return label;
    }

    /** Ordnet die Zeilen an. */
    public final void arrange() {
        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        GroupLayout.ParallelGroup labels = layout.createParallelGroup(GroupLayout.Alignment.LEADING, false);
        GroupLayout.ParallelGroup sliders = layout.createParallelGroup(GroupLayout.Alignment.LEADING);
        GroupLayout.ParallelGroup fields = layout.createParallelGroup(GroupLayout.Alignment.LEADING, false);
        GroupLayout.ParallelGroup right = layout.createParallelGroup(GroupLayout.Alignment.LEADING);
        GroupLayout.ParallelGroup all = layout.createParallelGroup(GroupLayout.Alignment.LEADING);
        GroupLayout.SequentialGroup vertical = layout.createSequentialGroup().addContainerGap();
        boolean first = true;
        for (Row row : rows) {
            GroupLayout.ParallelGroup line = layout.createParallelGroup(GroupLayout.Alignment.CENTER);
            if (row.label != null) {
                labels.addComponent(row.label, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE);
                line.addComponent(row.label, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE);
            }
            if (row.slider != null) {
                sliders.addComponent(row.slider, GroupLayout.DEFAULT_SIZE, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE);
                line.addComponent(row.slider, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE);
            }
            (row.label == null ? all : row.wide ? right : fields).addComponent(row.field, 0, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE);
            line.addComponent(row.field, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE);
            if (!first) {
                vertical.addPreferredGap(LayoutStyle.ComponentPlacement.RELATED);
            }
            vertical.addGroup(line);
            first = false;
        }
        // Ohne Schieber rückt der freie Platz die Zahlenfelder nach rechts
        sliders.addGap(0, 0, Short.MAX_VALUE);
        right.addGroup(layout.createSequentialGroup()
                .addGroup(sliders)
                .addPreferredGap(LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(fields));
        all.addGroup(layout.createSequentialGroup()
                .addGroup(labels)
                .addPreferredGap(LayoutStyle.ComponentPlacement.UNRELATED)
                .addGroup(right));
        layout.setHorizontalGroup(layout.createSequentialGroup().addContainerGap().addGroup(all).addContainerGap());
        layout.setVerticalGroup(vertical.addContainerGap(GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE));
    }
}
