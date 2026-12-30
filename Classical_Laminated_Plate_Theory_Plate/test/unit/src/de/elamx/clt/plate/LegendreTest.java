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
import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.Boundary.PlateBoundaries;
import de.elamx.clt.plate.Mechanical.PointLoad;
import de.elamx.clt.plate.Mechanical.SurfaceLoad_const_full;
import de.elamx.clt.plate.Mechanical.TransverseLoad;
import de.elamx.clt.plate.Stiffener.Properties.DefaultStiffenerProperties;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plate.dmatrix.DMatrixService;
import de.elamx.clt.plate.dmatrix.SpecialOrthotropicDMatrixServiceImpl;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.elamx.laminate.DefaultMaterial;
import java.util.Arrays;
import java.util.Random;
import org.junit.Test;

/** Legendre-Polynome als Ansatzfunktionen gegen geschlossene Lösungen, Literaturwerte und die Balken-Eigenformen. */
public class LegendreTest {

    private static final int SS = 0;
    private static final int CC = 1;
    private static final int CF = 2;
    private static final int FF = 3;
    private static final int SC = 4;
    private static final int SF = 5;

    private static final double PI2 = Math.PI * Math.PI;
    private static final double E = 70000.0;
    private static final double NUE = 0.3;
    private static final double T = 1.0;
    private static final double RHO = 2.7e-9;
    private static final double D = E * T * T * T / 12.0 / (1.0 - NUE * NUE);
    private static final double B = 200.0;

    private final CLT_Laminate isotropic = TestLaminates.isotropic(E, NUE, T, RHO);

    /** Feste D-Matrix für Vergleiche mit Veröffentlichungen, die keinen Aufbau nennen. */
    private static class FixedDMatrix extends DMatrixService {

        private final double[][] d;

        FixedDMatrix(double[][] d) {
            super("D", "D");
            this.d = d;
        }

        @Override
        public double[][] getDMatrix(CLT_Laminate laminate) {
            return d;
        }

        @Override
        public boolean needsSymmetricLaminate() {
            return false;
        }

        @Override
        public String getBatchRunOutput() {
            return "D";
        }
    }

    private static final DMatrixService ANISOTROPIC = new FixedDMatrix(new double[][]{{1.0, 0.03, -0.5}, {0.03, 1.0, -0.5}, {-0.5, -0.5, 0.735}});

    private static BucklingInput buckling(double a, double b, double nx, double ny, double nxy, int bcx, int bcy, int m, int n) {
        BucklingInput input = new BucklingInput(a, b, nx, ny, nxy, new StandardDMatrixServiceImpl(), bcx, bcy, m, n);
        input.setAnsatz(Ansatz.LEGENDRE);
        return input;
    }

    @Test
    public void newCalculationsUseLegendre() {
        for (Input input : new Input[]{new BucklingInput(), new DeformationInput(), new VibrationInput()}) {
            assertEquals(Ansatz.LEGENDRE, input.getAnsatz());
            assertEquals(Ansatz.LEGENDRE.getDefaultTerms(), input.getM());
        }
        assertEquals(Ansatz.BEAM, new BucklingInput(1.0, 1.0, 1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), 0, 0, 1, 1).getAnsatz());
    }

    /** Navier-Lösung der speziell orthotropen Platte. */
    @Test
    public void exactSolutions() {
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
        assertEquals(expected, Buckling.calc(laminate, buckling(a, b, -1.0, -0.5, 0.0, SS, SS, 14, 14)).getSmallestPositiveEigenValue(), 1e-6 * expected);
    }

    /**
     * Quadratische Platte mit D16 = D26 = -0,5, Beulwerte p*a^2/(pi^2*D22) nach
     * Yshii, Lucena Neto, Monteiro und Santana, CILAMCE 2016, Tabelle 1
     * (gerundet auf vier Stellen, dort mit 20 x 20 Polynomen gerechnet).
     */
    @Test
    public void bucklingOfAnisotropicPlates() {
        double[][] loads = {{-1.0, 0.0, 0.0}, {-1.0, -1.0, 0.0}, {-1.0, 1.0, 0.0}, {0.0, 0.0, -1.0}};
        int[][] boundaries = {{SS, SS}, {SS, CC}, {SS, CF}, {CC, CC}};
        double[][] expected = {{3.302, 1.653, 7.089, 3.722}, {5.908, 3.067, 9.293, 5.235}, {1.574, 1.144, 2.297, 2.466}, {7.615, 4.028, 12.524, 6.124}};
        for (int i = 0; i < boundaries.length; i++) {
            for (int k = 0; k < loads.length; k++) {
                BucklingInput input = buckling(1.0, 1.0, loads[k][0], loads[k][1], loads[k][2], boundaries[i][0], boundaries[i][1], 16, 16);
                input.setDMatrixService(ANISOTROPIC);
                assertEquals(expected[i][k], Buckling.calc(isotropic, input).getSmallestPositiveEigenValue() / PI2, 1.5e-3 * expected[i][k]);
            }
        }
        // Mit den vorgegebenen Termen, wo die Balken-Eigenformen auch noch daneben liegen
        BucklingInput input = buckling(1.0, 1.0, -1.0, 0.0, 0.0, SS, SS, 20, 20);
        input.setDMatrixService(ANISOTROPIC);
        assertEquals(3.299, Buckling.calc(isotropic, input).getSmallestPositiveEigenValue() / PI2, 0.006);
        input.setAnsatz(Ansatz.BEAM);
        assertTrue(Buckling.calc(isotropic, input).getSmallestPositiveEigenValue() / PI2 > 3.36);
    }

    /**
     * omega*a^2*sqrt(rho*t/D0) für [0/45/90/-45]s nach Narita, EPI International
     * Journal of Engineering 8 (2025), Tabelle 1. Die ganz freie Platte bewegt
     * sich außerdem in drei Formen starr.
     */
    @Test
    public void vibrationOfAnisotropicPlates() {
        checkVibration(new double[]{0.0, 45.0, 90.0, -45.0}, SS, SS, 46.068, 97.533, 139.94, 174.31, 198.99);
        checkVibration(new double[]{0.0, 45.0, 90.0, -45.0}, CC, CC, 90.050, 151.32, 212.95, 245.61, 274.35);
        checkVibration(new double[]{0.0, 45.0, 90.0, -45.0}, CF, FF, 11.087, 19.223, 51.432, 69.780, 83.314);
        // [(30/-30)2]s, Narita, EPI International Journal of Engineering 2 (2019), Tabellen 4 bis 8
        checkVibration(new double[]{30.0, -30.0, 30.0, -30.0}, FF, FF, 0.0, 0.0, 0.0, 24.00, 35.95, 65.37, 72.90, 78.09);
        checkVibration(new double[]{30.0, -30.0, 30.0, -30.0}, SS, SS, 51.80, 101.1, 144.1, 172.7, 208.1);
    }

    private static void checkVibration(double[] angles, int bcx, int bcy, double... expected) {
        double a = 500.0, h = 1.0, et = 10000.0;
        CLT_Laminate laminate = new CLT_Laminate(TestLaminates.laminat(new DefaultMaterial("n", "Narita", 150000.0, et, 0.3, 5000.0, 1.6e-9, false), true, 0.125, angles));
        double d0 = et * h * h * h / 12.0 / (1.0 - 0.3 * 0.3 * et / 150000.0);
        VibrationInput input = new VibrationInput(a, a, new StandardDMatrixServiceImpl(), bcx, bcy, 14, 14);
        input.setAnsatz(Ansatz.LEGENDRE);
        double[] frequencies = Vibration.calc(laminate, input).getFrequencies();
        for (int i = 0; i < expected.length; i++) {
            assertEquals("Eigenform " + (i + 1), expected[i], 2.0 * Math.PI * frequencies[i] * a * a * Math.sqrt(1.6e-9 * h / d0), 2e-3 * expected[i] + 1e-9);
        }
    }

    /** Navier-Reihe der gelenkigen isotropen Platte unter Gleichlast und unter einer Einzellast außerhalb der Mitte. */
    @Test
    public void deflectionOfSimplySupportedPlate() {
        double x0 = 0.3 * B, y0 = 0.4 * B, p = 0.01, f = 5.0;
        double[] expected = new double[2];
        for (int m = 1; m < 400; m++) {
            for (int n = 1; n < 400; n++) {
                double stiffness = D * PI2 * PI2 * Math.pow((m * m + n * n) / B / B, 2);
                double shape = Math.sin(m * Math.PI * x0 / B) * Math.sin(n * Math.PI * y0 / B);
                expected[0] += m % 2 * (n % 2) * 16.0 * p / PI2 / m / n / stiffness * shape;
                expected[1] += 4.0 * f / B / B * shape * shape / stiffness;
            }
        }
        for (int k = 0; k < 2; k++) {
            DeformationInput input = new DeformationInput(B, B, new StandardDMatrixServiceImpl(), SS, SS, 20, 20);
            input.setAnsatz(Ansatz.LEGENDRE);
            input.addLoad(k == 0 ? new SurfaceLoad_const_full("p", p) : new PointLoad("F", x0 - B / 2.0, y0 - B / 2.0, f));
            // Unter der Einzellast ist das Moment unendlich, dort konvergiert der Ansatz langsamer
            assertEquals(expected[k], deflection(isotropic, input, x0, y0), (k == 0 ? 1e-5 : 1.5e-3) * expected[k]);
        }
    }

    private static double deflection(CLT_Laminate laminate, DeformationInput input, double x, double y) {
        double[][] c = Deformation.calc(laminate, input).getResultvectors();
        PlateBoundaries b = PlateBoundaries.create(input, input.getM(), input.getN());
        double w = 0.0;
        for (int m = 0; m < c.length; m++) {
            for (int n = 0; n < c[m].length; n++) {
                w += c[m][n] * b.x().wx(m, x) * b.y().wx(n, y);
            }
        }
        return w;
    }

    /**
     * Alle Paare von Randbedingungen: Bei einem orthotropen Laminat stimmen beide
     * Ansätze überein, mit D16 und D26 nähern sich die Balken-Eigenformen von oben.
     */
    @Test
    public void allBoundaryConditionsAgreeWithBeamFunctions() {
        double[][] angles = {{0.0, 90.0}, {45.0, -45.0, 0.0, 90.0}};
        for (int k = 0; k < 2; k++) {
            CLT_Laminate laminate = TestLaminates.carbon(true, 0.25, angles[k]);
            for (int bcx = 0; bcx < 6; bcx++) {
                for (int bcy = 0; bcy < 6; bcy++) {
                    BucklingInput input = buckling(500.0, 400.0, -1.0, -0.2, 0.3, bcx, bcy, 12, 12);
                    String name = angles[k].length + " Lagen, Randbedingungen " + bcx + " und " + bcy;
                    if (PlateBoundaries.isMovable(bcx, bcy)) {
                        assertThrows(name, ArithmeticException.class, () -> Buckling.calc(laminate, input));
                        continue;
                    }
                    double legendre = smallest(laminate, input);
                    input.setAnsatz(Ansatz.BEAM);
                    input.setM(20);
                    input.setN(20);
                    double beam = smallest(laminate, input);
                    assertTrue(name, legendre <= beam * 1.0001);
                    assertTrue(name, legendre >= beam * (k == 0 ? 0.999 : 0.97));
                }
            }
        }
    }

    /** Nur der kleinste Eigenwert, das geht viel schneller als alle. */
    private static double smallest(CLT_Laminate laminate, BucklingInput input) {
        try {
            return Buckling.calcSmallestPositiveEigenValue(laminate, input);
        } catch (ArithmeticException ex) {
            throw new AssertionError(input.getBcx() + " " + input.getBcy(), ex);
        }
    }

    /** Die Zerlegung bei Punktsymmetrie ändert nichts: Eine Steife ohne Steifigkeit hebt sie auf. */
    @Test
    public void pointSymmetryDoesNotChangeTheFrequencies() {
        CLT_Laminate laminate = TestLaminates.carbon(true, 0.25, 45.0, -45.0, 0.0, 90.0);
        for (int[] bc : new int[][]{{CC, CC}, {CC, FF}, {FF, FF}}) {
            VibrationInput input = new VibrationInput(500.0, 400.0, new StandardDMatrixServiceImpl(), bc[0], bc[1], 14, 14);
            input.setAnsatz(Ansatz.LEGENDRE);
            double[] symmetric = Vibration.calc(laminate, input).getFrequencies();
            input.addStiffenerProperty(new DefaultStiffenerProperties("0", StiffenerProperties.X_DIRECTION, 50.0, 0.0, 0.0, 0.0, 0.0, 1.0, 1.0, 0.0));
            double[] general = Vibration.calc(laminate, input).getFrequencies();
            for (int i = 0; i < 10; i++) {
                assertEquals(symmetric[i], general[i], 1e-3 * symmetric[i] + 1e-9);
            }
        }
    }

    // ---- Mehr Terme sind nie schlechter ----

    /** Zufällige Platte mit allen Lagerungen, Seitenverhältnissen bis 5 und bis zu drei Steifen. */
    private static void setRandomPlate(Input input, Random random) {
        do {
            input.setBcx(random.nextInt(6));
            input.setBcy(random.nextInt(6));
        } while (PlateBoundaries.isMovable(input.getBcx(), input.getBcy()));
        input.setLength(300.0);
        input.setWidth(300.0 * Math.pow(5.0, 2.0 * random.nextDouble() - 1.0));
        input.setAnsatz(Ansatz.LEGENDRE);
        for (int i = random.nextInt(4); i > 0; i--) {
            boolean x = random.nextBoolean();
            addStiffener(input, x ? StiffenerProperties.X_DIRECTION : StiffenerProperties.Y_DIRECTION, (random.nextDouble() - 0.5) * (x ? input.getWidth() : 300.0),
                    3.0E6 * random.nextDouble(), 3.0E5 * random.nextDouble(), 100.0);
        }
    }

    private static CLT_Laminate randomLaminate(Random random) {
        return TestLaminates.carbon(random.nextBoolean(), 0.25, random.ints(1 + random.nextInt(4), 0, 36).mapToDouble(i -> 5.0 * i - 85.0).toArray());
    }

    /** Vor der Änderung 1656,9 mit 10 x 10 und 2412,4 mit 11 x 11 Termen, der wahre Wert liegt unter 1541,2. */
    @Test
    public void elevenTermsAreNotWorseThanTen() {
        CLT_Laminate laminate = new CLT_Laminate(TestLaminates.laminat(new DefaultMaterial("cfk", "CFK", 141000.0, 9340.0, 0.35, 4500.0, RHO, false), true, 0.006078492748105021,
                90.0, -39.47914296294429, 90.0, -1.1218549931035824));
        BucklingInput input = buckling(0.49381058836780817, 1.4152056059516744, 0.877990595197395, 0.0, -0.6067883506277384, SC, SC, 10, 10);
        input.setDMatrixService(new SpecialOrthotropicDMatrixServiceImpl());
        double before = smallest(laminate, input);
        for (int terms = 11; terms <= Ansatz.LEGENDRE.getMaxInputTerms(); terms++) {
            input.setM(terms);
            input.setN(terms);
            double value = smallest(laminate, input);
            assertTrue(terms + ": " + value + " > " + before, value <= before * (1.0 + 1e-8));
            before = value;
        }
        input.setM(Ansatz.LEGENDRE.getDefaultTerms());
        input.setN(Ansatz.LEGENDRE.getDefaultTerms());
        assertEquals(1541.0, smallest(laminate, input), 0.01 * 1541.0);
    }

    @Test
    public void moreTermsNeverRaiseTheBucklingLoad() {
        Random random = new Random(3);
        for (int run = 0; run < 25; run++) {
            CLT_Laminate laminate = randomLaminate(random);
            BucklingInput input = buckling(1.0, 1.0, random.nextDouble() - 1.0, random.nextDouble() - 0.5, 2.0 * random.nextDouble() - 1.0, SS, SS, 4, 4);
            setRandomPlate(input, random);
            input.setStiffenerLoad(random.nextBoolean());
            double before = Double.POSITIVE_INFINITY;
            // Abwechselnd in beiden Richtungen
            for (int step = 0; step < 52; step++) {
                input.setM(4 + (step + 1) / 2);
                input.setN(4 + step / 2);
                double value = smallest(laminate, input);
                String name = "Platte " + run + ", " + input.getM() + " x " + input.getN() + " Terme: " + value + " > " + before;
                assertTrue(name, value <= before * (1.0 + 1e-7) || Double.isNaN(value) && Double.isInfinite(before));
                before = Double.isNaN(value) ? before : value;
            }
        }
    }

    /** Bei den Frequenzen gilt das für jede Eigenform. */
    @Test
    public void moreTermsNeverRaiseTheFrequencies() {
        Random random = new Random(4);
        for (int run = 0; run < 12; run++) {
            CLT_Laminate laminate = randomLaminate(random);
            VibrationInput input = new VibrationInput(1.0, 1.0, new StandardDMatrixServiceImpl(), SS, SS, 4, 4);
            setRandomPlate(input, random);
            double[] before = new double[0];
            for (int terms = 4; terms <= 18; terms++) {
                input.setM(terms);
                input.setN(terms);
                double[] values = Vibration.calc(laminate, input).getFrequencies();
                for (int i = 0; i < before.length; i++) {
                    assertTrue("Platte " + run + ", " + terms + " Terme, Eigenform " + (i + 1) + ": " + values[i] + " > " + before[i], values[i] <= before[i] * (1.0 + 1e-6));
                }
                before = Arrays.copyOf(values, 10);
            }
        }
    }

    /** Die berechnete Platte ist zu steif: Die Arbeit der Last wächst mit den Termen, bei Gleichlast und Einzellasten. */
    @Test
    public void moreTermsNeverLowerTheWorkOfTheLoad() {
        Random random = new Random(5);
        for (int run = 0; run < 15; run++) {
            CLT_Laminate laminate = randomLaminate(random);
            DeformationInput input = new DeformationInput(1.0, 1.0, new StandardDMatrixServiceImpl(), SS, SS, 4, 4);
            setRandomPlate(input, random);
            if (run % 3 != 0) {
                for (int i = random.nextInt(5); i >= 0; i--) {
                    input.addLoad(new PointLoad("F" + i, (random.nextDouble() - 0.5) * input.getLength(), (random.nextDouble() - 0.5) * input.getWidth(), 10.0 * random.nextDouble()));
                }
            }
            if (run % 3 != 1) {
                input.addLoad(new SurfaceLoad_const_full("p", 0.001));
            }
            double before = 0.0;
            for (int terms = 4; terms <= Ansatz.LEGENDRE.getMaxInputTerms(); terms++) {
                input.setM(terms);
                input.setN(terms);
                double work = getWork(input, Deformation.calc(laminate, input).getResultvectors());
                assertTrue("Platte " + run + ", " + terms + " Terme: " + work + " < " + before, work >= before * (1.0 - 1e-7));
                before = work;
            }
        }
    }

    private static double getWork(DeformationInput input, double[][] c) {
        int m = input.getM(), n = input.getN();
        PlateBoundaries b = PlateBoundaries.create(input, m, n);
        double[] f = new double[m * n];
        for (TransverseLoad load : input.getLoads()) {
            load.add(f, m, n, b.x(), b.y());
        }
        double work = 0.0;
        for (int i = 0; i < f.length; i++) {
            work += 0.5 * f[i] * c[i / n][i % n];
        }
        return work;
    }

    /**
     * Platte samt Steifen, Winkeln und Lasten an x oder y gespiegelt: dieselbe
     * Beullast, dieselben Frequenzen, dieselbe Arbeit. Einseitig gelagerte
     * Richtungen lassen sich nicht gespiegelt eingeben.
     */
    @Test
    public void mirroredPlateGivesTheSameResult() {
        Random random = new Random(6);
        int[] ends = {SS, CC, FF};
        for (int run = 0; run < 60; run++) {
            boolean x = random.nextBoolean();
            boolean symmetric = random.nextBoolean();
            double[] angles = random.ints(1 + random.nextInt(4), 0, 36).mapToDouble(i -> 5.0 * i - 85.0).toArray();
            int terms = 6 + random.nextInt(15);
            Input[][] inputs = {{buckling(1.0, 1.0, -1.0, random.nextDouble() - 0.5, random.nextDouble(), SS, SS, terms, terms), null},
                {new VibrationInput(1.0, 1.0, new StandardDMatrixServiceImpl(), SS, SS, terms, terms), null},
                {new DeformationInput(1.0, 1.0, new StandardDMatrixServiceImpl(), SS, SS, terms, terms), null}};
            CLT_Laminate[] laminates = {TestLaminates.carbon(symmetric, 0.25, angles), TestLaminates.carbon(symmetric, 0.25, Arrays.stream(angles).map(a -> -a).toArray())};
            double[][] values = new double[3][2];
            for (int k = 0; k < 3; k++) {
                Input input = inputs[k][0];
                setRandomPlate(input, random);
                int other = random.nextInt(6);
                if (x) {
                    input.setBcx(ends[random.nextInt(2)]);
                    input.setBcy(other);
                } else {
                    input.setBcy(ends[random.nextInt(other == CC || other == SC || other == CF ? 3 : 2)]);
                    input.setBcx(other);
                }
                if (input instanceof DeformationInput deformation) {
                    deformation.addLoad(new PointLoad("F", 0.3 * input.getLength(), 0.1 * input.getWidth(), 10.0));
                    deformation.addLoad(new PointLoad("G", -0.2 * input.getLength(), 0.1 * input.getWidth(), 5.0));
                }
                if (input instanceof BucklingInput plate) {
                    plate.setStiffenerLoad(random.nextBoolean());
                }
                Input mirrored = input.copy();
                if (mirrored instanceof BucklingInput plate) {
                    plate.setNxy(-plate.getNxy());
                }
                int direction = x ? StiffenerProperties.Y_DIRECTION : StiffenerProperties.X_DIRECTION;
                for (StiffenerProperties s : mirrored.getStiffenerProperties()) {
                    if (s.getDirection() == direction) {
                        s.setPosition(-s.getPosition());
                    }
                }
                if (mirrored instanceof DeformationInput deformation) {
                    for (TransverseLoad load : deformation.getLoads()) {
                        PointLoad point = (PointLoad) load;
                        point.setX(x ? -point.getX() : point.getX());
                        point.setY(x ? point.getY() : -point.getY());
                    }
                }
                Input[] both = {input, mirrored};
                for (int i = 0; i < 2; i++) {
                    values[k][i] = both[i] instanceof BucklingInput plate ? smallest(laminates[i], plate)
                            : both[i] instanceof VibrationInput plate ? Vibration.calc(laminates[i], plate).getFrequencies()[4]
                            : getWork((DeformationInput) both[i], Deformation.calc(laminates[i], (DeformationInput) both[i]).getResultvectors());
                }
                assertEquals("Platte " + run + ", Rechnung " + k + ", " + terms + " Terme", values[k][0], values[k][1], 1e-7 * Math.abs(values[k][0]));
            }
        }
    }

    /** Dicht benachbarte Steifen: Ihre Funktionen sind fast gleich, die Matrix darf trotzdem nicht singulär werden. */
    @Test
    public void closeStiffenersDoNotSpoilTheMatrix() {
        CLT_Laminate laminate = TestLaminates.carbon(true, 0.25, 0.0, 45.0, -45.0, 90.0);
        double before = Double.POSITIVE_INFINITY;
        for (int terms : new int[]{16, 20, 24, 30, 40}) {
            BucklingInput input = buckling(834.0, 109.0, 0.0, -1.0, 0.0, SS, FF, terms, terms);
            addStiffener(input, StiffenerProperties.X_DIRECTION, -27.3, 1.17e8, 1.56e7, 0.0);
            addStiffener(input, StiffenerProperties.X_DIRECTION, -26.0, 1.17e8, 1.56e7, 0.0);
            addStiffener(input, StiffenerProperties.Y_DIRECTION, 208.5, 8.96e8, 1.19e8, 0.0);
            double value = smallest(laminate, input);
            assertTrue(terms + ": " + value + " > " + before, value <= before * (1.0 + 1e-7));
            before = value;
        }
    }

    // ---- Steifen ----

    private static void addStiffener(Input input, int direction, double position, double ei, double gj, double area) {
        input.addStiffenerProperty(new DefaultStiffenerProperties("Steife", direction, position, E, ei / E, 1000.0, gj / 1000.0, 1.0, area, 0.0));
    }

    /** Beulwert sigma*b^2*t/(pi^2*D) der gelenkigen Platte mit Steifen, gamma = EI/(b*D), delta = A/(b*t). */
    private double stiffened(Ansatz ansatz, int terms, double ratio, int direction, double[] positions, double gamma, double delta) {
        BucklingInput input = buckling(ratio * B, B, -PI2 * D / B / B, 0.0, 0.0, SS, SS, terms, terms);
        input.setAnsatz(ansatz);
        input.setStiffenerLoad(true);
        double size = direction == StiffenerProperties.X_DIRECTION ? B : ratio * B;
        for (double position : positions) {
            addStiffener(input, direction, (position - 0.5) * size, gamma * B * D, 0.0, delta * B * T);
        }
        return smallest(isotropic, input);
    }

    /**
     * Steifen, die mitbeulen, nach R. Barbré, NACA TM 904 (Stability of plates
     * with stiffeners, 1939), Tabellen 2 und 5, delta = 0, ohne Torsionssteifigkeit.
     */
    @Test
    public void bendingStiffenersFollowThePlate() {
        int x = StiffenerProperties.X_DIRECTION, y = StiffenerProperties.Y_DIRECTION;
        double third = 1.0 / 3.0;
        double[][] table = { // Richtung, Lage, a/b, gamma, k
            {x, third, 0.6, 5, 9.849}, {x, third, 1.0, 5, 8.959}, {x, third, 1.4, 5, 7.852}, {x, third, 1.8, 5, 7.756},
            {x, third, 0.6, 10, 10.215}, {x, third, 1.0, 10, 10.697}, {x, third, 1.4, 10, 10.244}, {x, third, 1.8, 10, 9.754},
            {x, 0.25, 1.4, 5, 6.643}, {x, 0.25, 1.8, 5, 6.997}, {x, 0.25, 1.0, 10, 8.266}, {x, 0.25, 1.4, 10, 8.096}, {x, 0.25, 1.8, 10, 8.182},
            {y, third, 0.4, 5, 11.265}, {y, third, 0.6, 5, 8.703}, {y, third, 1.0, 5, 5.694}, {y, third, 1.4, 5, 4.519}, {y, third, 1.8, 5, 4.317},
            {y, third, 0.4, 15, 15.840}, {y, third, 1.0, 15, 5.764}, {y, third, 1.8, 15, 4.329},
            {y, 0.25, 0.4, 10, 11.907}, {y, 0.25, 1.0, 10, 5.402}, {y, 0.25, 1.8, 10, 4.472}};
        for (double[] row : table) {
            String name = "Lage " + row[1] + ", a/b " + row[2] + ", gamma " + row[3];
            assertEquals(name, row[4], stiffened(Ansatz.LEGENDRE, 12, row[2], (int) row[0], new double[]{row[1]}, row[3], 0.0), 1e-3 * row[4]);
        }
    }

    /**
     * Mindeststeifigkeit: Eine mittige Steife beult bis zu einer Grenze mit, dann
     * springt die Form um. Die antimetrische Form mit k = 4*(2*r/m + m/(2*r))^2
     * hängt nicht von gamma ab, auch nicht bei sehr steifen Steifen.
     */
    @Test
    public void modeChangesAtTheMinimumStiffness() {
        double[] middle = {0.5};
        int x = StiffenerProperties.X_DIRECTION;
        assertEquals(4.0, stiffened(Ansatz.LEGENDRE, 12, 1.0, x, middle, 0.0, 0.0), 1e-5);
        double before = 0.0;
        for (double gamma : new double[]{0.01, 1.0, 3.0, 6.0}) {
            double k = stiffened(Ansatz.LEGENDRE, 12, 1.0, x, middle, gamma, 0.0);
            assertTrue(k > before && k < 16.0);
            before = k;
        }
        for (double gamma : new double[]{8.0, 30.0, 1e4, 1e8}) {
            assertEquals(16.0, stiffened(Ansatz.LEGENDRE, 12, 1.0, x, middle, gamma, 0.0), 1e-4);
        }
        assertEquals(0.75, middleDeflection(3.0), 0.25);
        assertEquals(0.0, middleDeflection(1e4), 1e-3);
        assertEquals(0.0, middleDeflection(1e8), 1e-3);
    }

    /** Größte Durchbiegung an der mittigen Steife, bezogen auf die größte der Platte. */
    private double middleDeflection(double gamma) {
        BucklingInput input = buckling(B, B, -1.0, 0.0, 0.0, SS, SS, 12, 12);
        addStiffener(input, StiffenerProperties.X_DIRECTION, 0.0, gamma * B * D, 0.0, 0.0);
        double[][] c = Buckling.calc(isotropic, input).getEigenvectors_()[0];
        PlateBoundaries b = PlateBoundaries.create(input, 12, 12);
        double stiffener = 0.0, plate = 0.0;
        for (int i = 0; i <= 20; i++) {
            for (int j = 0; j <= 20; j++) {
                double w = 0.0;
                for (int m = 0; m < 12; m++) {
                    for (int n = 0; n < 12; n++) {
                        w += c[m][n] * b.x().wx(m, i * B / 20.0) * b.y().wx(n, j * B / 20.0);
                    }
                }
                plate = Math.max(plate, Math.abs(w));
                if (j == 10) {
                    stiffener = Math.max(stiffener, Math.abs(w));
                }
            }
        }
        return stiffener / plate;
    }

    /** Biege- und torsionsstarr: Jede Hälfte beult für sich wie eine an der Steife eingespannte Platte, auch mit D16 und D26. */
    @Test
    public void rigidStiffenerClampsBothHalves() {
        CLT_Laminate laminate = TestLaminates.carbon(true, 0.25, 45.0, -45.0, 0.0, 90.0);
        double d22 = laminate.getDMatrix()[1][1];
        BucklingInput half = buckling(300.0, 100.0, -1.0, 0.0, 0.0, SS, SC, 20, 20);
        double expected = smallest(laminate, half);
        for (double factor : new double[]{1e5, 1e8}) {
            BucklingInput input = buckling(300.0, 200.0, -1.0, 0.0, 0.0, SS, SS, 20, 20);
            addStiffener(input, StiffenerProperties.X_DIRECTION, 0.0, factor * 200.0 * d22, factor * 200.0 * d22, 0.0);
            assertEquals(expected, smallest(laminate, input), 3e-3 * expected);
        }
    }

    /**
     * Mehrere, außermittige, gekreuzte Steifen und Steifen auf dem Rand über den
     * ganzen Bereich der Steifigkeit: Mehr Steifigkeit senkt die Beullast nie, die
     * Balken-Eigenformen nähern sich von oben.
     */
    @Test
    public void wholeRangeOfStiffness() {
        CLT_Laminate laminate = TestLaminates.carbon(true, 0.25, 45.0, -45.0, 0.0, 90.0);
        double d22 = laminate.getDMatrix()[1][1];
        int x = StiffenerProperties.X_DIRECTION, y = StiffenerProperties.Y_DIRECTION;
        double[][][] layouts = {{{x, 60.0}}, {{y, -40.0}}, {{x, -50.0}, {x, 50.0}}, {{x, 30.0}, {y, 0.0}}, {{x, 150.0}}, {{x, 150.0}, {x, -150.0}, {y, 100.0}}};
        for (double[][] layout : layouts) {
            for (int bcy : new int[]{SS, FF}) {
                double before = 0.0;
                for (double gamma : new double[]{0.0, 1e-3, 1.0, 5.0, 20.0, 1e3, 1e8}) {
                    BucklingInput input = buckling(400.0, 300.0, -1.0, -0.1, 0.3, SS, bcy, 16, 16);
                    for (double[] s : layout) {
                        addStiffener(input, (int) s[0], s[1], gamma * 300.0 * d22, 0.1 * gamma * 300.0 * d22, 0.0);
                    }
                    double legendre = smallest(laminate, input);
                    assertTrue(legendre >= before * (1.0 - 1e-6));
                    before = legendre;
                    input.setAnsatz(Ansatz.BEAM);
                    assertTrue(legendre <= smallest(laminate, input) * 1.001);
                }
            }
        }
    }

    /**
     * Eine mittragende Steife senkt die Beullast. Mit einem Glied je Richtung gilt
     * k = ((1 + r^2)^2 + 2*gamma)/(r^2*(1 + 2*delta)); die weiteren Werte stammen aus
     * der exakten Lösung w = f(y)*sin(m*pi*x/a) mit dem Querkraftsprung an der Steife.
     */
    @Test
    public void stiffenersCarryLoad() {
        int x = StiffenerProperties.X_DIRECTION;
        for (double delta : new double[]{0.0, 0.1, 0.3}) {
            assertEquals((4.0 + 2.0 * 5.0) / (1.0 + 2.0 * delta), stiffened(Ansatz.BEAM, 1, 1.0, x, new double[]{0.5}, 5.0, delta), 1e-9);
        }
        double[][] exact = { // Lage, gamma, delta, k
            {0.5, 0, 0.1, 3.32866}, {0.5, 5, 0.0, 12.79601}, {0.5, 5, 0.1, 11.05067}, {0.5, 5, 0.2, 9.67011}, {0.5, 10, 0.2, 15.5441},
            {1.0 / 3.0, 0, 0.2, 3.04233}, {1.0 / 3.0, 5, 0.1, 8.4133}, {1.0 / 3.0, 10, 0.2, 10.3226}, {1.0 / 3.0, 50, 0.2, 10.85209}};
        for (double[] row : exact) {
            assertEquals(row[3], stiffened(Ansatz.LEGENDRE, 12, 1.0, x, new double[]{row[0]}, row[1], row[2]), 1e-3 * row[3]);
        }
        // Last in y-Richtung wirkt in der Quersteife genauso
        BucklingInput input = buckling(B, B, 0.0, -PI2 * D / B / B, 0.0, SS, SS, 12, 12);
        input.setStiffenerLoad(true);
        addStiffener(input, StiffenerProperties.Y_DIRECTION, 0.0, 5.0 * B * D, 0.0, 0.1 * B * T);
        double along = stiffened(Ansatz.LEGENDRE, 12, 1.0, x, new double[]{0.5}, 5.0, 0.1);
        assertEquals(along, smallest(isotropic, input), 1e-9 * along);
        input.setStiffenerLoad(false);
        assertEquals(stiffened(Ansatz.LEGENDRE, 12, 1.0, x, new double[]{0.5}, 5.0, 0.0), smallest(isotropic, input), 1e-6);
    }
}
