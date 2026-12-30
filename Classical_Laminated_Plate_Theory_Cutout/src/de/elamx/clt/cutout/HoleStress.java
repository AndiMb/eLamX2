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
import de.elamx.mathtools.Complex;

/**
 * Spannung &sigma;<sub>x</sub> vor einem Kreisloch in der unendlichen, in x-Richtung mit der Spannung 1 gezogenen Scheibe,
 * auf der y-Achse. Es ist dasselbe Feld nach Lekhnitskii wie in {@link Cutout}, nur außerhalb des Lochrands ausgewertet: Die
 * Punkte z = y s<sub>k</sub> gehören zu Punkten &zeta;<sub>k</sub> außerhalb des Einheitskreises.
 */
final class HoleStress {

    private final Complex[] s;
    private final Complex[] a;
    private final Complex[] b;

    /** @param laminate symmetrisches Laminat */
    HoleStress(CLT_Laminate laminate) {
        // Kraft je Breite gleich Dicke, also Spannung 1
        SymHoleQuantitiesForce force = new SymHoleQuantitiesForce(laminate, new double[]{laminate.getTges(), 0.0, 0.0});
        force.calc();
        s = force.gets();
        a = force.geta();
        b = force.getb();
    }

    /** Löst z = (a/&zeta; + b &zeta;)/2 mit |&zeta;| &ge; 1. */
    private Complex getZeta(int k, double ratio) {
        Complex z = s[k].multiply(ratio);
        Complex root = sqrt(z.multiply(z).subtract(a[k].multiply(b[k])));
        Complex first = z.add(root).divide(b[k]);
        Complex second = z.subtract(root).divide(b[k]);
        return first.getBetrag() >= second.getBetrag() ? first : second;
    }

    private static Complex sqrt(Complex z) {
        double angle = 0.5 * Math.atan2(z.getIm(), z.getRe());
        double r = Math.sqrt(z.getBetrag());
        return new Complex(r * Math.cos(angle), r * Math.sin(angle));
    }

    /**
     * @param ratio Abstand y vom Mittelpunkt, bezogen auf den Radius, mindestens 1
     * @return Spannung, bezogen auf die Spannung weit weg vom Loch
     */
    double getStress(double ratio) {
        double sum = 0.0;
        for (int k = 0; k < 2; k++) {
            Complex zeta = getZeta(k, ratio);
            Complex zeta2 = zeta.multiply(zeta);
            // Ableitung des Potentials nach z, wie in SymStressFunction
            Complex w = b[k].subtract(a[k].divide(zeta2)).multiply(0.5);
            Complex phi = a[k + 2].getNegative().divide(zeta2).divide(w);
            sum += s[k].multiply(s[k]).multiply(phi).getRe();
        }
        return 1.0 + 2.0 * sum;
    }

    /**
     * @param ratio Ende des Bereichs, bezogen auf den Radius, größer als 1
     * @return Mittelwert der bezogenen Spannung vom Lochrand bis dorthin
     */
    double getAverage(double ratio) {
        double length = ratio - 1.0;
        double sum = 0.0;
        for (int k = 0; k < 2; k++) {
            // Das Potential a/zeta ist bekannt, das Integral damit geschlossen lösbar
            Complex one = new Complex(1.0, 0.0);
            Complex difference = one.divide(getZeta(k, ratio)).subtract(one.divide(getZeta(k, 1.0)));
            sum += s[k].multiply(a[k + 2]).multiply(difference).getRe();
        }
        return 1.0 + 2.0 * sum / length;
    }
}
