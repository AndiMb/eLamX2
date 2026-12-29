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
package de.elamx.clt.cutout;

import de.elamx.clt.CLT_Laminate;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.util.ArrayList;
import java.util.List;

/** Laminate und Ausschnitte für die Tests. */
final class Sample {

    static final double E1 = 140000.0;
    static final double E2 = 9000.0;
    static final double NUE12 = 0.3;
    static final double G12 = 4600.0;

    private Sample() {
    }

    static CLT_Laminate cfrp(double... angles) {
        return laminate(new DefaultMaterial("cfk", "CFK", E1, E2, NUE12, G12, 1.6e-9, false), angles);
    }

    static CLT_Laminate aluminium() {
        return laminate(new DefaultMaterial("alu", "Aluminium", 70000.0, 70000.0, 0.3, 70000.0 / 2.6, 2.7e-9, false), 0.0, 0.0);
    }

    static CLT_Laminate laminate(DefaultMaterial material, double... angles) {
        Laminat laminat = new Laminat("laminat", "Laminat", false);
        List<DataLayer> layers = new ArrayList<>();
        for (double angle : angles) {
            layers.add(new DataLayer("layer" + layers.size(), "Lage", material, angle, 0.125));
        }
        laminat.addLayers(layers);
        return new CLT_Laminate(laminat);
    }

    static CutoutResult calc(CLT_Laminate laminate, CutoutGeometry geometry, double... loads) {
        return Cutout.calc(laminate, new CutoutInput(geometry, loads[0], loads[1], loads[2], loads[3], loads[4], loads[5], 721));
    }

    static CutoutGeometry circle() {
        return new CircularCutoutGeometry("Kreis", 10.0);
    }

    static CutoutGeometry ellipse() {
        return new Mapped(0.0, 1.0 / 3.0);
    }

    /** Quadrat mit gerundeten Ecken */
    static CutoutGeometry square() {
        return new Mapped(0.0, 0.0, 0.0, -1.0 / 6.0);
    }

    static double max(double[] values) {
        double max = Double.NEGATIVE_INFINITY;
        for (double value : values) {
            max = Math.max(max, value);
        }
        return max;
    }

    static double min(double[] values) {
        double min = Double.POSITIVE_INFINITY;
        for (double value : values) {
            min = Math.min(min, value);
        }
        return min;
    }

    /** Kontur zeta + Summe(m_k/zeta^k) */
    private static final class Mapped extends CircularCutoutGeometry {

        private final double[] mapping;

        Mapped(double... mapping) {
            super("Kontur", 10.0);
            this.mapping = mapping;
        }

        @Override
        public void calcConstants() {
            constants = mapping.clone();
        }

        @Override
        public CircularCutoutGeometry getCopy() {
            return new Mapped(mapping);
        }
    }
}
