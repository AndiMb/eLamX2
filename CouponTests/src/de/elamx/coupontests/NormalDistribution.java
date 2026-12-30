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
package de.elamx.coupontests;

/** Verteilungsfunktion der Standardnormalverteilung, auch weit außen mit voller relativer Genauigkeit. */
final class NormalDistribution {

    private static final double INVERSE_ROOT = 1.0 / Math.sqrt(2.0 * Math.PI);

    private NormalDistribution() {
    }

    /** @return Wahrscheinlichkeit für einen Wert unter {@code x} */
    static double cumulative(double x) {
        double density = INVERSE_ROOT * Math.exp(-0.5 * x * x);
        double size = Math.abs(x);
        if (size < 3.0) {
            // Reihe, deren Glieder alle dasselbe Vorzeichen haben
            double term = size;
            double sum = size;
            for (int i = 3; term > 1.0E-17 * sum; i += 2) {
                term *= size * size / i;
                sum += term;
            }
            return x < 0.0 ? 0.5 - density * sum : 0.5 + density * sum;
        }
        // Kettenbruch für das Ende der Verteilung
        double fraction = size;
        for (int i = 40; i > 0; i--) {
            fraction = size + i / fraction;
        }
        return x < 0.0 ? density / fraction : 1.0 - density / fraction;
    }
}
