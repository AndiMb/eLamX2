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
package de.elamx.clt.plateui;

import de.elamx.clt.plate.Boundary.Ansatz;
import java.awt.Component;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import org.openide.util.NbBundle;

/** Auswahl der Ansatzfunktionen einer Platte. */
public class AnsatzComboBox extends JComboBox<Ansatz> {

    @SuppressWarnings("this-escape")
    public AnsatzComboBox() {
        super(Ansatz.values());
        setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                return super.getListCellRendererComponent(list, value == null ? "" : AnsatzComboBox.getName((Ansatz) value), index, isSelected, cellHasFocus);
            }
        });
        setToolTipText(NbBundle.getMessage(AnsatzComboBox.class, "Ansatz.toolTip"));
    }

    public static String getLabel() {
        return NbBundle.getMessage(AnsatzComboBox.class, "Ansatz.label");
    }

    /** Name in der Sprache des Programms. */
    public static String getName(Ansatz ansatz) {
        return NbBundle.getMessage(AnsatzComboBox.class, "Ansatz." + ansatz.name());
    }

    /** Zeile für die Angaben neben einem Bild; ohne die Balken-Eigenformen, damit deren Ausgaben bleiben. */
    public static String getHtmlLine(Ansatz ansatz) {
        return ansatz == Ansatz.BEAM ? "" : getLabel() + " " + getName(ansatz) + "<br>";
    }

    public Ansatz getAnsatz() {
        return getItemAt(getSelectedIndex());
    }

    /** Begrenzt die Eingabe der Terme auf das, was die Ansatzfunktionen zulassen. */
    public void limitTerms(JSpinner... spinners) {
        for (JSpinner spinner : spinners) {
            SpinnerNumberModel model = (SpinnerNumberModel) spinner.getModel();
            int maximum = getAnsatz().getMaxInputTerms();
            model.setMaximum(maximum);
            if (model.getNumber().intValue() > maximum) {
                model.setValue(maximum);
            }
        }
    }
}
