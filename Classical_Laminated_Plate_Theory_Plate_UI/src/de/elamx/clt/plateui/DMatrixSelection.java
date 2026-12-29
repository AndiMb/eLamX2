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

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.calculation.dmatrix.DMatrixPanel;
import de.elamx.clt.plate.dmatrix.DMatrixService;
import de.elamx.laminate.Laminat;
import java.util.Collection;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.util.Lookup;

/** Auswahl und Anzeige der D-Matrix in den Eingaben einer Platte. */
public final class DMatrixSelection {

    private DMatrixSelection() {
    }

    public static void fill(JComboBox<DMatrixService> comboBox, DMatrixService selected) {
        Collection<? extends DMatrixService> services = Lookup.getDefault().lookupAll(DMatrixService.class);
        comboBox.setModel(new DefaultComboBoxModel<>(services.toArray(DMatrixService[]::new)));
        comboBox.setSelectedItem(selected);
    }

    public static void showSelected(JComboBox<DMatrixService> comboBox, Laminat laminat, String title) {
        DMatrixService service = comboBox.getItemAt(comboBox.getSelectedIndex());
        double[][] dmat = service.getDMatrix(laminat.getLookup().lookup(CLT_Laminate.class));
        DialogDisplayer.getDefault().notify(new NotifyDescriptor(
                new DMatrixPanel(dmat, service.getName(), service.getShortName()),
                title,
                NotifyDescriptor.DEFAULT_OPTION,
                NotifyDescriptor.PLAIN_MESSAGE,
                new Object[]{NotifyDescriptor.OK_OPTION},
                NotifyDescriptor.OK_OPTION));
    }
}
