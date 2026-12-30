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

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.failure.Strength;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ObjDoubleConsumer;
import java.util.function.ToDoubleFunction;

/**
 * Festigkeit eines Materials, in die ein Versuchswert übernommen werden kann.
 *
 * @param key Element in der Projektdatei
 */
record StrengthTarget(String key, String name, ToDoubleFunction<DefaultMaterial> getter, ObjDoubleConsumer<DefaultMaterial> setter) {

    /** Zusätzliche Kennwerte, die Festigkeiten sind */
    private static final String INTERLAMINAR = "de.elamx.laminate.Interlaminar.";

    static List<StrengthTarget> of(DefaultMaterial material) {
        List<StrengthTarget> targets = new ArrayList<>();
        targets.add(of("RParTen", Strength.PAR_TEN, DefaultMaterial::setRParTen));
        targets.add(of("RParCom", Strength.PAR_COM, DefaultMaterial::setRParCom));
        targets.add(of("RNorTen", Strength.NOR_TEN, DefaultMaterial::setRNorTen));
        targets.add(of("RNorCom", Strength.NOR_COM, DefaultMaterial::setRNorCom));
        targets.add(of("RShear", Strength.SHEAR, DefaultMaterial::setRShear));
        material.getAdditionalValueKeySet().stream().filter(key -> key.startsWith(INTERLAMINAR)).sorted()
                .forEach(key -> targets.add(new StrengthTarget(key, material.getAdditionalValueDisplayName(key),
                        m -> m.getAdditionalValue(key), (m, value) -> m.putAdditionalValue(key, value))));
        return targets;
    }

    private static StrengthTarget of(String key, Strength strength, ObjDoubleConsumer<DefaultMaterial> setter) {
        return new StrengthTarget(key, strength.getDisplayName(), strength::get, setter);
    }

    @Override
    public String toString() {
        return name;
    }
}
