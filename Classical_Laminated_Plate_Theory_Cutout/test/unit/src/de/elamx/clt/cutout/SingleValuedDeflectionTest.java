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

import static org.junit.Assert.assertEquals;

import de.elamx.clt.CLT_Laminate;
import org.junit.Test;

/** Ohne die Konstante für die einwertige Durchbiegung hängt das Ergebnis vom Koordinatensystem ab. */
public class SingleValuedDeflectionTest {

    /** Laminat und Last gemeinsam gedreht ergeben dieselben Randmomente an gedrehter Stelle. */
    @Test
    public void rotation() {
        double[] expected = Sample.calc(Sample.cfrp(0, 90, 90, 0), Sample.circle(), 0, 0, 0, 1, 0, 0).getMAlpha();
        for (int angle : new int[]{15, 30, 45, 60}) {
            double c = Math.cos(Math.toRadians(angle));
            double s = Math.sin(Math.toRadians(angle));
            double[] actual = Sample.calc(Sample.cfrp(angle, angle - 90, angle - 90, angle), Sample.circle(),
                    0, 0, 0, c * c, s * s, s * c).getMAlpha();
            for (int i = 0; i < 360; i++) {
                assertEquals("Drehung " + angle, expected[i], actual[i + 2 * angle], 1.0E-6);
            }
        }
    }

    /** Fast symmetrisches Laminat: die unsymmetrische Rechnung muss in die symmetrische übergehen. */
    @Test
    public void unsymmetricAgreesWithSymmetric() {
        CLT_Laminate symmetric = Sample.cfrp(0, 45, -45, 90, 90, -45, 45, 0);
        CLT_Laminate unsymmetric = Sample.cfrp(0, 45, -45, 90, 90, -45, 45, 0.001);
        for (CutoutGeometry geometry : new CutoutGeometry[]{Sample.circle(), Sample.ellipse(), Sample.square()}) {
            double[] expected = Sample.calc(symmetric, geometry, 0, 0, 0, 1, 0.2, 0.5).getMAlpha();
            double[] actual = Sample.calc(unsymmetric, geometry, 0, 0, 0, 1, 0.2, 0.5).getMAlpha();
            for (int i = 0; i < 721; i++) {
                assertEquals(expected[i], actual[i], 1.0E-3);
            }
        }
    }

    /** Vergleichswerte aus einer unabhängigen Rechnung mit 120 Stellen, alle 30° */
    @Test
    public void referenceValues() {
        assertValues(new double[]{0.0, -1.23603238, -1.82713004, 0.0, 1.82713004, 1.23603238},
                Sample.calc(Sample.cfrp(0, 90, 90, 0), Sample.circle(), 0, 0, 0, 0, 0, 1).getMAlpha());
        CLT_Laminate laminate = Sample.cfrp(0, 30, -30, 90);
        assertValues(new double[]{-0.744290487, 1.71970064, -1.62307585, 0.264774366, 0.752529023, -0.494504835},
                Sample.calc(laminate, Sample.circle(), 0, 0, 0, 1, 0, 0).getNAlpha());
        assertValues(new double[]{0.56521119, 0.124427516, 1.53142805, 2.0713072, 1.22209765, 0.515232413},
                Sample.calc(laminate, Sample.circle(), 0, 0, 0, 1, 0, 0).getMAlpha());
    }

    private static void assertValues(double[] expected, double[] actual) {
        for (int i = 0; i < expected.length; i++) {
            assertEquals(30 * i + "°", expected[i], actual[60 * i], 1.0E-6);
        }
    }
}
