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
package de.elamx.micromechanicsui.nodes.properties;

import de.elamx.micromechanics.MicroMechanicMaterial;
import de.elamx.micromechanics.models.ManualInputDummyModel;
import de.elamx.micromechanics.models.MicroMechModel;
import de.elamx.micromechanics.models.Mischungsregel_m;
import java.util.ArrayList;
import java.util.Collection;

/**
 *
 * @author Andreas Hauffe
 */
public class RhoMicroMechModelProperty extends MicroMechModelProperty {

    public RhoMicroMechModelProperty(MicroMechanicMaterial material) {
        super(MicroMechanicMaterial.PROP_RHOMODEL, "RhoMicroMechModel",
                material::getRhoModel, material::setRhoModel, RhoMicroMechModelProperty::densityModels);
    }

    /** Für die Dichte gibt es nur die Mischungsregel und die Handeingabe. */
    private static Collection<MicroMechModel> densityModels() {
        ArrayList<MicroMechModel> models = new ArrayList<>(allModels());
        models.removeIf(m -> !m.getClass().equals(Mischungsregel_m.class) && !m.getClass().equals(ManualInputDummyModel.class));
        return models;
    }
}
