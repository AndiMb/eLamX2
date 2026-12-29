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
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.util.Arrays;
import org.junit.Test;

/** Unsymmetrische Laminate, deren charakteristisches Polynom eine doppelte Wurzel hat */
public class RepeatedRootsTest {

    private static final double[][] LAMINATES = {
        {0, 45, -45, 90}, {0, -45, 45, 90}, {90, 45, -45, 0}, {45, 0, 90, -45}, {45, 90, 0, -45},
        {0, 45, -45, 90, 0, 45, -45, 90}, {0, 30, -30, 60, -60, 90},
        {0, 90}, {45, -45}, {0, 60, -60}, {0, 30, -30, 90}, {0, 50, -50, 90}, {0, 45.01, -45.01, 90}, {0, 45.02, -45.02, 90}
    };

    @Test
    public void noForceAcrossTheFreeEdge() {
        for (double[] angles : LAMINATES) {
            for (CutoutGeometry geometry : new CutoutGeometry[]{Sample.circle(), Sample.ellipse(), Sample.square()}) {
                CutoutResult result = Sample.calc(Sample.cfrp(angles), geometry, 1, -0.5, 0.3, 0.1, 0.2, -0.1);
                geometry.calcConstants();
                for (int i = 0; i < 721; i++) {
                    double normal = Math.toRadians(geometry.getNormalAngle(0.5 * i));
                    double c = Math.cos(normal);
                    double s = Math.sin(normal);
                    String message = Arrays.toString(angles) + " bei " + 0.5 * i;
                    assertEquals(message, 0.0, result.getNxx()[i] * c + result.getNxy()[i] * s, 1.0E-8);
                    assertEquals(message, 0.0, result.getNxy()[i] * c + result.getNyy()[i] * s, 1.0E-8);
                }
            }
        }
    }

    /** Vergleichswerte aus einer unabhängigen Rechnung mit 120 Stellen, alle 30° */
    @Test
    public void referenceValues() {
        CLT_Laminate laminate = Sample.cfrp(0, 45, -45, 90);
        assertValues(new double[]{-1.02921991, -0.158418699, 2.25151998, 2.82377358, 2.0225936, 0.0673927909},
                Sample.calc(laminate, Sample.circle(), 1, 0, 0, 0, 0, 0).getNAlpha());
        assertValues(new double[]{0.0399282541, -0.00930931782, -0.0958857184, 0.139869397, 0.0216498594, -0.0968268464},
                Sample.calc(laminate, Sample.circle(), 1, 0, 0, 0, 0, 0).getMAlpha());
        assertValues(new double[]{0.592307197, 0.222619549, 1.4244504, 1.99545692, 1.10395569, 0.643217177},
                Sample.calc(laminate, Sample.circle(), 0, 0, 0, 1, 0, 0).getMAlpha());
    }

    /** Zwei isotrope Werkstoffe: Vierfachwurzel, bei gleicher Querkontraktion gilt weiter Kirsch. */
    @Test
    public void twoMetals() {
        Laminat laminat = new Laminat("laminat", "Laminat", false);
        laminat.addLayers(Arrays.asList(
                new DataLayer("1", "Aluminium", new DefaultMaterial("1", "Aluminium", 70000, 70000, 0.3, 70000 / 2.6, 0, false), 0, 1.0),
                new DataLayer("2", "Stahl", new DefaultMaterial("2", "Stahl", 210000, 210000, 0.3, 210000 / 2.6, 0, false), 0, 1.0)));
        double[] n = Sample.calc(new CLT_Laminate(laminat), Sample.circle(), 1, 0, 0, 0, 0, 0).getNAlpha();
        assertEquals(3.0, n[180], 1.0E-3);
        assertEquals(-1.0, n[0], 1.0E-3);
    }

    private static void assertValues(double[] expected, double[] actual) {
        for (int i = 0; i < expected.length; i++) {
            assertEquals(30 * i + "°", expected[i], actual[60 * i], 1.0E-4);
        }
    }
}
