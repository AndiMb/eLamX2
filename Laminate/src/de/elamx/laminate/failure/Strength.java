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
package de.elamx.laminate.failure;

import de.elamx.laminate.Material;
import java.util.function.ToDoubleFunction;
import org.openide.util.NbBundle;

/**
 * Die Festigkeiten eines Materials.
 */
public enum Strength {

    PAR_TEN(Material::getRParTen),
    PAR_COM(Material::getRParCom),
    NOR_TEN(Material::getRNorTen),
    NOR_COM(Material::getRNorCom),
    SHEAR(Material::getRShear);

    private final ToDoubleFunction<Material> getter;

    private Strength(ToDoubleFunction<Material> getter) {
        this.getter = getter;
    }

    public double get(Material material) {
        return getter.applyAsDouble(material);
    }

    public String getDisplayName() {
        return NbBundle.getMessage(Strength.class, "Strength." + name());
    }
}
