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
package de.elamx.clt.plate;

import de.elamx.clt.CLT_Laminate;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;

/** Laminate für die Tests der Plattenrechnungen. */
public final class TestLaminates {

    public static final double RHO = 1.6e-9;

    private TestLaminates() {
    }

    public static CLT_Laminate carbon(boolean symmetric, double thickness, double... angles) {
        return new CLT_Laminate(laminat(new DefaultMaterial("cfk", "CFK", 140000.0, 9000.0, 0.3, 4600.0, RHO, false), symmetric, thickness, angles));
    }

    /** Isotrope Platte aus einer Lage. */
    public static CLT_Laminate isotropic(double e, double nue, double thickness, double rho) {
        return new CLT_Laminate(laminat(new DefaultMaterial("iso", "isotrop", e, e, nue, e / 2.0 / (1.0 + nue), rho, false), false, thickness, 0.0));
    }

    public static Laminat laminat(DefaultMaterial material, boolean symmetric, double thickness, double... angles) {
        Laminat laminat = new Laminat("laminat", "Laminat", false);
        for (double angle : angles) {
            laminat.addLayer(new DataLayer("layer", "Lage", material, angle, thickness));
        }
        laminat.setSymmetric(symmetric);
        return laminat;
    }
}
