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
package de.elamx.sandwich;

import java.util.Map;
import org.openide.util.NbBundle;

/**
 * Vorlagen für den Kern mit typischen Werten zum Einstieg. Sie ersetzen kein Datenblatt. Die Zugfestigkeit in
 * Dickenrichtung hängt bei Waben an der Klebung und fehlt deshalb. In der Ebene sind Waben fast ohne Steifigkeit.
 */
public enum CoreTemplate {
    /** Geschlossenzelliger PVC-Schaum mit 60 kg/m³ */
    FOAM(70.0, 70.0, 0.3, 20.0, 20.0, 20.0, 1.8, 0.9, 0.76, 0.76, 6.0E-11, 0.0),
    /** Aluminiumwabe mit 4,8 mm Zellweite und 70 kg/m³ */
    ALUMINIUM_HONEYCOMB(0.1, 1000.0, 0.3, 0.1, 470.0, 205.0, 0.0, 3.8, 2.3, 1.5, 7.0E-11, 4.8),
    /** Aramidwabe mit 3,2 mm Zellweite und 48 kg/m³ */
    ARAMID_HONEYCOMB(0.1, 138.0, 0.3, 0.1, 44.0, 24.0, 0.0, 2.2, 1.2, 0.69, 4.8E-11, 3.2);

    private final Map<Quantity, Double> values;

    CoreTemplate(double inPlane, double et, double nu, double glw, double glt, double gwt, double tension, double compression,
            double shearL, double shearW, double density, double cell) {
        values = Map.ofEntries(Map.entry(Quantity.CORE_EL, inPlane), Map.entry(Quantity.CORE_EW, inPlane), Map.entry(Quantity.CORE_ET, et),
                Map.entry(Quantity.CORE_NULW, nu), Map.entry(Quantity.CORE_GLW, glw), Map.entry(Quantity.CORE_GLT, glt),
                Map.entry(Quantity.CORE_GWT, gwt), Map.entry(Quantity.CORE_TENSION, tension), Map.entry(Quantity.CORE_COMPRESSION, compression),
                Map.entry(Quantity.CORE_SHEAR_L, shearL), Map.entry(Quantity.CORE_SHEAR_W, shearW), Map.entry(Quantity.CORE_DENSITY, density),
                Map.entry(Quantity.CORE_CELL, cell));
    }

    public Map<Quantity, Double> getValues() {
        return values;
    }

    /** @return Vorlage mit genau diesen Werten, sonst {@code null} */
    public static CoreTemplate find(SandwichInput input) {
        for (CoreTemplate template : values()) {
            if (template.values.entrySet().stream().allMatch(e -> e.getValue() == input.get(e.getKey()))) {
                return template;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return NbBundle.getMessage(CoreTemplate.class, "CoreTemplate." + name());
    }
}
