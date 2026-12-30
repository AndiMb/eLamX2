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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.Stiffener.Properties.DefaultStiffenerProperties;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.elamx.laminate.DefaultMaterial;
import org.junit.Test;

/** Beulen und Schwingung gegen geschlossene Lösungen und Literaturwerte. */
public class PlateReferenceTest {

    private static final int SS = 0;
    private static final int CC = 1;
    private static final int CF = 2;
    private static final int FF = 3;

    private static final double E = 70000.0;
    private static final double NUE = 0.3;
    private static final double T = 1.0;
    private static final double RHO = 2.7e-9;
    private static final double D = E * T * T * T / 12.0 / (1.0 - NUE * NUE);

    /** N = pi^2*D/a^2 * (m^2+n^2*r^2)^2 / m^2 mit r = a/b, kleinster Wert über m. */
    @Test
    public void bucklingOfSimplySupportedIsotropicPlate() {
        double b = 200.0;
        for (double ratio : new double[]{0.7, 1.0, 2.0, 3.0}) {
            double a = ratio * b;
            double expected = Double.POSITIVE_INFINITY;
            for (int m = 1; m <= 10; m++) {
                expected = Math.min(expected, Math.PI * Math.PI * D / a / a * Math.pow(m * m + ratio * ratio, 2) / m / m);
            }
            // die Bezugslast ist nur ein Faktor, auch wenn sie sehr klein ist
            for (double load : new double[]{1.0, 1e-4}) {
                BucklingResult result = Buckling.calc(TestLaminates.isotropic(E, NUE, T, RHO),
                        new BucklingInput(a, b, -load, 0.0, 0.0, new StandardDMatrixServiceImpl(), SS, SS, 10, 10));
                assertEquals(expected, -result.getN_crit()[0], 1e-9 * expected);
            }
        }
    }

    /** Navier-Lösung der speziell orthotropen Platte unter zweiachsigem Druck. */
    @Test
    public void bucklingOfOrthotropicPlateUnderBiaxialCompression() {
        CLT_Laminate laminate = TestLaminates.carbon(true, 0.125, 0.0, 90.0, 0.0);
        double[][] d = laminate.getDMatrix();
        double a = 400.0, b = 250.0;
        double expected = Double.POSITIVE_INFINITY;
        for (int m = 1; m <= 8; m++) {
            for (int n = 1; n <= 8; n++) {
                double x = Math.pow(m * Math.PI / a, 2), y = Math.pow(n * Math.PI / b, 2);
                expected = Math.min(expected, (d[0][0] * x * x + 2.0 * (d[0][1] + 2.0 * d[2][2]) * x * y + d[1][1] * y * y) / (x + 0.5 * y));
            }
        }
        BucklingResult result = Buckling.calc(laminate, new BucklingInput(a, b, -1.0, -0.5, 0.0, new StandardDMatrixServiceImpl(), SS, SS, 8, 8));
        assertEquals(expected, result.getSmallestPositiveEigenValue(), 1e-9 * expected);
    }

    /**
     * Balken-Eigenformen konvergieren mit D16 und D26 so langsam, dass die
     * doppelte Termzahl nur 4 % Änderung zeigt, wo das Ergebnis 13 % zu hoch ist.
     */
    @Test
    public void beamFunctionsAreComparedWithLegendrePolynomials() {
        BucklingInput input = new BucklingInput(500.0, 500.0, -1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), SS, SS, 10, 10);
        BucklingResult result = Buckling.calcWithAccuracy(TestLaminates.carbon(false, 1.0, 45.0), input);
        assertTrue("" + result.getRefinementChange(), result.isInaccurate());
        assertTrue("" + result.getRefinementChange(), result.getRefinementChange() > 0.1);
        assertEquals(Ansatz.BEAM, input.getAnsatz());
        assertEquals(10, input.getM());
        // Verglichen wird mit denselben Steifen
        input.addStiffenerProperty(new DefaultStiffenerProperties("s", StiffenerProperties.X_DIRECTION, 50.0, 70000.0, 30.0, 27000.0, 10.0, 0.0, 20.0, 2.7e-9));
        input.setStiffenerLoad(true);
        result = Buckling.calcWithAccuracy(TestLaminates.carbon(false, 1.0, 45.0), input);
        BucklingInput legendre = (BucklingInput) input.copy();
        legendre.setAnsatz(Ansatz.LEGENDRE);
        legendre.setM(20);
        legendre.setN(20);
        double expected = Buckling.calc(TestLaminates.carbon(false, 1.0, 45.0), legendre).getSmallestPositiveEigenValue();
        assertEquals(expected, result.getRefinedEigenValue(), 1e-7 * expected);
        // SF-FF lässt sich ohne Verformung bewegen, das geht nur mit Balken-Eigenformen
        result = Buckling.calcWithAccuracy(TestLaminates.carbon(false, 1.0, 45.0), new BucklingInput(500.0, 500.0, -1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), 5, 3, 10, 10));
        assertEquals(20, result.getRefinedM());
    }

    /** Nachgerechnet: gleich dem vollen Lösen mit dem besseren Ansatz, null bei einer exakten Lösung. */
    @Test
    public void accuracyOfTheBucklingLoad() {
        CLT_Laminate angle = TestLaminates.carbon(false, 2.0, 45.0);
        for (double[] load : new double[][]{{-1.0, 0.0, 0.0}, {0.0, 0.0, 1.0}, {1.0, -0.5, 0.3}}) {
            for (int bc : new int[]{SS, CC, CF}) {
                BucklingResult result = Buckling.calcWithAccuracy(angle, new BucklingInput(500.0, 400.0, load[0], load[1], load[2], new StandardDMatrixServiceImpl(), bc, SS, 4, 5));
                BucklingInput legendre = new BucklingInput(500.0, 400.0, load[0], load[1], load[2], new StandardDMatrixServiceImpl(), bc, SS, 20, 20);
                legendre.setAnsatz(Ansatz.LEGENDRE);
                double expected = Buckling.calc(angle, legendre).getSmallestPositiveEigenValue();
                assertEquals(20, result.getRefinedM());
                assertEquals(20, result.getRefinedN());
                assertEquals(expected, result.getRefinedEigenValue(), 1e-7 * expected);
                assertEquals(1.0 - expected / result.getSmallestPositiveEigenValue(), result.getRefinementChange(), 1e-7);
                assertTrue(result.getRefinementChange() > 0.001);
            }
        }
        BucklingInput exact = new BucklingInput(200.0, 200.0, -1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), SS, SS, 20, 20);
        assertEquals(0.0, Buckling.calcWithAccuracy(TestLaminates.isotropic(E, NUE, T, RHO), exact).getRefinementChange(), 1e-7);
        // Zug beult nicht
        exact.setNx(1.0);
        assertTrue(Double.isNaN(Buckling.calcWithAccuracy(TestLaminates.isotropic(E, NUE, T, RHO), exact).getRefinementChange()));
    }

    /** Für SC gibt es nur 20 Terme, für alle anderen Randbedingungen 40. */
    @Test
    public void accuracyWithTheMostTermsOfTheWindow() {
        CLT_Laminate angle = TestLaminates.carbon(false, 2.0, 45.0);
        for (int bc = 0; bc < 6; bc++) {
            int terms = bc == 4 ? 20 : 40;
            BucklingResult x = Buckling.calcWithAccuracy(angle, new BucklingInput(500.0, 400.0, -1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), bc, SS, 20, 2));
            assertTrue(x.getRefinedEigenValue() <= doubled(angle, bc, SS, terms, 4));
            BucklingResult y = Buckling.calcWithAccuracy(angle, new BucklingInput(500.0, 400.0, -1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), SS, bc, 2, 20));
            assertTrue(y.getRefinedEigenValue() <= doubled(angle, SS, bc, 4, terms));
        }
    }

    private static double doubled(CLT_Laminate laminate, int bcx, int bcy, int m, int n) {
        BucklingInput input = new BucklingInput(500.0, 400.0, -1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), bcx, bcy, m, n);
        return Buckling.calcSmallestPositiveEigenValue(laminate, input) * (1.0 + 1e-9);
    }

    /** Eigenkreisfrequenzen mal a^2*sqrt(rho*t/D) nach Leissa für die quadratische Platte. */
    @Test
    public void vibrationOfIsotropicPlate() {
        checkVibration(SS, SS, 1e-4, 19.7392, 49.3480, 49.3480, 78.9568);
        checkVibration(CC, CC, 2e-3, 35.992, 73.413, 73.413, 108.27);
        checkVibration(CC, SS, 2e-3, 28.951, 54.743, 69.327, 94.585);
        checkVibration(CF, FF, 1e-2, 3.4917, 8.5246, 21.429, 27.331);
    }

    private static void checkVibration(int bcx, int bcy, double tolerance, double... expected) {
        double a = 500.0;
        double[] frequencies = Vibration.calc(TestLaminates.isotropic(E, NUE, T, RHO),
                new VibrationInput(a, a, new StandardDMatrixServiceImpl(), bcx, bcy, 10, 10)).getFrequencies();
        for (int i = 0; i < expected.length; i++) {
            double value = 2.0 * Math.PI * frequencies[i] * a * a * Math.sqrt(RHO * T / D);
            assertEquals("Eigenform " + (i + 1), expected[i], value, tolerance * expected[i]);
        }
    }

    /** f*sqrt(rho) hängt nicht von der Dichte ab. Bei echten Dichten war das Ergebnis falsch. */
    @Test
    public void vibrationDoesNotDependOnUnits() {
        double[][] expected = {{51.6, 151.8, 193.6}, {61.5, 126.2, 255.7}};
        int[][] boundaries = {{CF, CF}, {SS, FF}};
        for (int i = 0; i < boundaries.length; i++) {
            assertArrayEquals(expected[i], frequencies(boundaries[i], 1.0), 0.06);
            assertArrayEquals(frequencies(boundaries[i], 1.0), frequencies(boundaries[i], 1e6), 1e-6);
        }
    }

    private static double[] frequencies(int[] boundary, double factor) {
        CLT_Laminate laminate = new CLT_Laminate(TestLaminates.laminat(
                new DefaultMaterial("cfk", "CFK", 140000.0, 9000.0, 0.3, 4600.0, TestLaminates.RHO * factor, false), true, 0.125, 45.0, -45.0, 0.0, 90.0));
        double[] f = Vibration.calc(laminate, new VibrationInput(200.0, 200.0, new StandardDMatrixServiceImpl(), boundary[0], boundary[1], 10, 10)).getFrequencies();
        double scale = Math.sqrt(factor);
        return new double[]{f[0] * scale, f[1] * scale, f[2] * scale};
    }
}
