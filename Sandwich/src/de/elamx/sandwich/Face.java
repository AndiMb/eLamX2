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

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_Layer;
import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Deckschicht mit ihren Schichten von unten nach oben. */
final class Face {

    /** Schichten von unten nach oben */
    final List<CLT_Layer> layers;
    final double thickness;
    /** Steifigkeiten um die eigene Mittelebene */
    final double[][] a = new double[3][3];
    final double[][] b = new double[3][3];
    final double[][] d = new double[3][3];

    /** @param mirrored die erste Schicht liegt unten statt oben */
    Face(CLT_Laminate laminate, boolean mirrored) {
        layers = new ArrayList<>(Arrays.asList(laminate.getCLTLayers()));
        // In eLamX liegt die erste Schicht oben
        if (!mirrored) {
            Collections.reverse(layers);
        }
        thickness = layers.stream().mapToDouble(l -> l.getLayer().getThickness()).sum();
        double bottom = -thickness / 2.0;
        for (CLT_Layer layer : layers) {
            double top = bottom + layer.getLayer().getThickness();
            double[][] q = layer.getQMatGlobal();
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    a[i][j] += q[i][j] * (top - bottom);
                    b[i][j] += q[i][j] * (top * top - bottom * bottom) / 2.0;
                    d[i][j] += q[i][j] * (top * top * top - bottom * bottom * bottom) / 3.0;
                }
            }
            bottom = top;
        }
    }

    /**
     * @param rotation Drehung des Rechengitters gegen die Platte in Grad
     * @param upsideDown Schichten von oben nach unten
     */
    List<KernelInput.Ply> getPlies(double rotation, boolean upsideDown) {
        List<KernelInput.Ply> plies = new ArrayList<>();
        for (CLT_Layer layer : layers) {
            plies.add(getPly(layer.getLayer(), rotation));
        }
        if (upsideDown) {
            Collections.reverse(plies);
        }
        return plies;
    }

    /**
     * eLamX kennt nur die Werte für den ebenen Spannungszustand. Die übrigen haben auf dünne Schichten kaum Einfluss, müssen
     * aber zusammen einen möglichen Werkstoff ergeben: E3 = E2, nu13 = nu12, nu23 = 0,4, bei isotropem Werkstoff nu23 = nu12.
     */
    private static KernelInput.Ply getPly(Layer layer, double rotation) {
        Material m = layer.getMaterial();
        double e1 = m.getEpar();
        double e2 = m.getEnor();
        double nu12 = m.getNue12();
        double g12 = m.getG();
        boolean isotropic = Math.abs(e1 - e2) < 1.0E-3 * e1 && Math.abs(g12 - e1 / (2.0 * (1.0 + nu12))) < 1.0E-2 * g12;
        double nu13 = nu12;
        double nu23 = isotropic ? nu12 : 0.4;
        double determinant = 1.0 - nu12 * nu12 * e2 / e1 - nu23 * nu23 - nu13 * nu13 * e2 / e1 - 2.0 * nu12 * nu13 * nu23 * e2 / e1;
        if (determinant < 0.05) {
            nu13 = 0.0;
            nu23 = 0.0;
        }
        double g13 = m.getG13() > 0.0 ? m.getG13() : g12;
        double g23 = m.getG23() > 0.0 ? m.getG23() : isotropic ? g12 : e2 / (2.0 * (1.0 + nu23));
        return new KernelInput.Ply(layer.getThickness(), layer.getAngle() - rotation, e1, e2, e2, nu12, nu13, nu23, g12, g13, g23);
    }

    double areaWeight() {
        return layers.stream().mapToDouble(l -> l.getLayer().getThickness() * l.getLayer().getMaterial().getRho()).sum();
    }

    /** @return Steifigkeit in einer Richtung bei verhinderter Querdehnung */
    static double along(double[][] stiffness, double angle) {
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        double[] e = {c * c, s * s, 2.0 * s * c};
        double sum = 0.0;
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                sum += e[i] * stiffness[i][j] * e[j];
            }
        }
        return sum;
    }

    /** @return Biegesteifigkeit in einer Richtung um die neutrale Faser */
    double bending(double angle) {
        double coupling = along(b, angle);
        return along(d, angle) - coupling * coupling / along(a, angle);
    }

    /** @return Schnittkräfte aus Verzerrungen an der Unterseite, in der Mitte und an der Oberseite */
    double[] forces(double[][] strain) {
        double[] n = new double[3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                n[i] += a[i][j] * strain[1][j] + b[i][j] * (strain[2][j] - strain[0][j]) / thickness;
            }
        }
        return n;
    }
}
