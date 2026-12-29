/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.failureview3d;

import de.elamx.fileview.nodes.DefaultMaterialNode;
import de.elamx.laminate.DefaultMaterial;
import java.beans.PropertyChangeEvent;
import java.util.Set;
import org.openide.nodes.Sheet;

/** Zeigt von einem Material nur die Werte, die in der Kriterienansicht einstellbar sind. */
class StrengthNode extends DefaultMaterialNode {

    private static final Set<String> HIDDEN = Set.of(DefaultMaterial.PROP_EPAR, DefaultMaterial.PROP_ENOR,
            DefaultMaterial.PROP_NUE12, DefaultMaterial.PROP_G);

    StrengthNode(DefaultMaterial material) {
        super(material);
    }

    @Override
    protected Sheet createSheet() {
        Sheet s = super.createSheet();
        s.remove("GeneralProperties");
        s.remove("StiffnessProperties");
        s.remove("HygrothermalProperties");
        return s;
    }

    /** NetBeans lässt nur Ereignisse zu Eigenschaften zu, die der Knoten auch anzeigt. */
    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (!HIDDEN.contains(evt.getPropertyName())) {
            super.propertyChange(evt);
        }
    }
}
