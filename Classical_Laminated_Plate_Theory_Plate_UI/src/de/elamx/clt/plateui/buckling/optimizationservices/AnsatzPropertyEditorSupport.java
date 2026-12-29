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
package de.elamx.clt.plateui.buckling.optimizationservices;

import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plateui.AnsatzComboBox;
import java.beans.PropertyEditorSupport;
import java.util.Arrays;

/** Auswahl der Ansatzfunktionen in den Eigenschaften einer Optimierungsbedingung. */
public class AnsatzPropertyEditorSupport extends PropertyEditorSupport {

    @Override
    public String[] getTags() {
        return Arrays.stream(Ansatz.values()).map(AnsatzComboBox::getName).toArray(String[]::new);
    }

    @Override
    public String getAsText() {
        return AnsatzComboBox.getName((Ansatz) getValue());
    }

    @Override
    public void setAsText(String text) {
        for (Ansatz ansatz : Ansatz.values()) {
            if (AnsatzComboBox.getName(ansatz).equals(text)) {
                setValue(ansatz);
                return;
            }
        }
        throw new IllegalArgumentException(text);
    }
}
