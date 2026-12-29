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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.util.stream.IntStream;
import org.junit.Test;

public class MinimalBucklingReserveFactorTest {

    private static final int FREE = 3;

    private static final double[][] LOADS = {{-1.0, 0.0, 0.0}, {0.0, 0.0, 1.0}, {1.0, -1.0, 0.3}, {1.0, 0.0, 0.0}, {0.0, 0.0, 0.0}, {-1.0, 0.0, 0.2}};

    /** Beide Verfahren liefern für alle Randbedingungen dasselbe, auch bei fast losen Platten. */
    @Test
    public void sameAsTheCompleteCalculation() {
        int infinite = 0;
        for (int bcx = 0; bcx < 6; bcx++) {
            for (int bcy = 0; bcy < 6; bcy++) {
                for (double[] load : LOADS) {
                    BucklingInput input = input(load, bcx, bcy);
                    MinimalBucklingReserveFactorImpl calculator = new MinimalBucklingReserveFactorImpl(input);
                    if (bcx == FREE && bcy == FREE) {
                        assertThrows(ArithmeticException.class, () -> calculator.getMinimalReserveFactor(laminat(0.0, 45.0)));
                        continue;
                    }
                    double expected = Buckling.calc(new CLT_Laminate(laminat(0.0, 45.0)), input).getSmallestPositiveEigenValue();
                    double found = calculator.getMinimalReserveFactor(laminat(0.0, 45.0));
                    String message = bcx + " " + bcy + " " + load[0] + " " + load[1] + " " + load[2];
                    if (Double.isInfinite(found)) {
                        infinite++;
                        // Rundungsfehler von null sind keine Beullast
                        assertTrue(message + ": " + expected, expected < 0.0 || expected > 1.0E10);
                    } else {
                        assertEquals(message, expected, found, 1.0E-10 * expected);
                    }
                }
            }
        }
        assertEquals("Zug in x-Richtung und keine Last", 2 * 35, infinite);
    }

    /** Vertauschte Vorzeichen der Winkel ändern nichts. Die Suche soll dann das erste Laminat nehmen. */
    @Test
    public void mirroredLaminatesAreEquallyGood() {
        MinimalBucklingReserveFactorImpl calculator = new MinimalBucklingReserveFactorImpl(input(LOADS[0], 0, 0));
        double[][] angles = {{45.0}, {45.0, 0.0}, {45.0, -45.0}, {45.0, 45.0, -45.0}, {90.0, 45.0, 0.0, -45.0}, {30.0, 0.0, 45.0}};
        for (double[] laminate : angles) {
            double[] mirrored = laminate.clone();
            for (int i = 0; i < mirrored.length; i++) {
                mirrored[i] = mirrored[i] == 90.0 ? 90.0 : -mirrored[i];
            }
            assertEquals(calculator.getMinimalReserveFactor(laminat(laminate)), calculator.getMinimalReserveFactor(laminat(mirrored)), 0.0);
        }
    }

    /** Optimierer bewerten mehrere Laminate gleichzeitig mit derselben Nebenbedingung. */
    @Test
    public void laminatesCanBeCheckedAtTheSameTime() {
        MinimalBucklingReserveFactorImpl buckling = new MinimalBucklingReserveFactorImpl(input(LOADS[5], 1, 0));
        DeformationInput input = new DeformationInput(500.0, 300.0, new StandardDMatrixServiceImpl(), 0, 1, 6, 5);
        input.addLoad(new de.elamx.clt.plate.Mechanical.SurfaceLoad_const_full("p", 0.01));
        input.setMaxDisplacementInZ(2.0);
        MinimalDeformationReserveFactorImpl deformation = new MinimalDeformationReserveFactorImpl(input);
        double[][] angles = {{0.0}, {45.0, 0.0}, {90.0, 0.0, 45.0}};
        double[][] expected = new double[2][3];
        for (int i = 0; i < 3; i++) {
            expected[0][i] = buckling.getMinimalReserveFactor(laminat(angles[i]));
            expected[1][i] = deformation.getMinimalReserveFactor(laminat(angles[i]));
        }
        IntStream.range(0, 1500).parallel().forEach(i -> {
            assertEquals(expected[0][i % 3], buckling.getMinimalReserveFactor(laminat(angles[i % 3])), 0.0);
            assertEquals(expected[1][i % 3], deformation.getMinimalReserveFactor(laminat(angles[i % 3])), 0.0);
        });
    }

    private static BucklingInput input(double[] load, int bcx, int bcy) {
        return new BucklingInput(500.0, 300.0, load[0], load[1], load[2], new StandardDMatrixServiceImpl(), bcx, bcy, 6, 5);
    }

    private static Laminat laminat(double... angles) {
        return TestLaminates.laminat(new DefaultMaterial("cfk", "CFK", 140000.0, 9000.0, 0.3, 4600.0, TestLaminates.RHO, false), true, 0.25, angles);
    }
}
