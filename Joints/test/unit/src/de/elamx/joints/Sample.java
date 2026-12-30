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
package de.elamx.joints;

import de.elamx.clt.CLT_Laminate;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.util.ArrayList;
import java.util.List;

/** Laminate für die Tests. */
final class Sample {

    static final double[] QUASI_ISOTROPIC = {0.0, 45.0, -45.0, 90.0, 90.0, -45.0, 45.0, 0.0};

    private Sample() {
    }

    static CLT_Laminate laminate(DefaultMaterial material, double thickness, double... angles) {
        Laminat laminate = new Laminat("laminat", "Laminat", false);
        List<DataLayer> layers = new ArrayList<>();
        for (double angle : angles) {
            layers.add(new DataLayer("layer" + layers.size(), "Lage", material, angle, thickness));
        }
        laminate.addLayers(layers);
        return new CLT_Laminate(laminate);
    }

    static CLT_Laminate isotropic(double e, double nu, double thickness) {
        return laminate(new DefaultMaterial("iso", "isotrop", e, e, nu, e / (2.0 * (1.0 + nu)), 0.0, false), thickness, 0.0);
    }

    static CLT_Laminate t300(double thickness, double... angles) {
        return laminate(new DefaultMaterial("t300", "T300/5208", 181000.0, 10300.0, 0.28, 7170.0, 0.0, false), thickness, angles);
    }
}
