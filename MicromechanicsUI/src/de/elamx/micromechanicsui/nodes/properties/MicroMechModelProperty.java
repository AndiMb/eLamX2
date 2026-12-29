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
package de.elamx.micromechanicsui.nodes.properties;

import de.elamx.fileview.nodes.ChoiceProperty;
import de.elamx.micromechanics.models.MicroMechModel;
import de.elamx.micromechanicsui.nodes.MicroMechanicMaterialNode;
import java.util.Collection;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.openide.util.NbBundle;
import org.openide.util.lookup.Lookups;

/**
 * Auswahl des mikromechanischen Modells für einen Kennwert.
 *
 * @author Andreas Hauffe
 */
abstract class MicroMechModelProperty extends ChoiceProperty<MicroMechModel> {

    /** @param key Anfang der Textschlüssel, z. B. {@code EParMicroMechModel} */
    MicroMechModelProperty(String name, String key, Supplier<MicroMechModel> getter, Consumer<MicroMechModel> setter,
            Supplier<Collection<? extends MicroMechModel>> models) {
        super(name, MicroMechModel.class, text(key), text(key + ".description"),
                getter, setter, models, MicroMechModel::getDisplayName, text("noModel"));
        setHtmlName(text(key + ".html"));
    }

    static Collection<? extends MicroMechModel> allModels() {
        return Lookups.forPath("elamx/micromechmodel").lookupAll(MicroMechModel.class);
    }

    private static String text(String key) {
        return NbBundle.getMessage(MicroMechanicMaterialNode.class, "MicroMechanicMaterialNode." + key);
    }
}
