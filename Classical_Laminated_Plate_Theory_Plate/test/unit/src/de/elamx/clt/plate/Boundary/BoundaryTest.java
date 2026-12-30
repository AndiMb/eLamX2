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
package de.elamx.clt.plate.Boundary;

import static org.junit.Assert.assertEquals;

import de.elamx.clt.plate.Deformation;
import de.elamx.clt.plate.DeformationInput;
import de.elamx.clt.plate.Mechanical.PointLoad;
import de.elamx.clt.plate.TestLaminates;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.elamx.clt.plate.view3d.DeformationPlate;
import java.util.function.DoubleUnaryOperator;
import org.junit.Test;

/** Die Ansatzfunktionen müssen zu ihren Integraltabellen passen, auch bei den höchsten einstellbaren Termen. */
public class BoundaryTest {

    private static final double A = 250.0;
    private static final int TERMS = 20;
    private static final int STEPS = 5000;

    private static Boundary[] boundaries() {
        return new Boundary[]{new Boundary_SS_200(A, TERMS), new Boundary_CC_200(A, TERMS), new Boundary_CF_200(A, TERMS),
            new Boundary_FF_200(A, TERMS), new Boundary_SC_200(A, TERMS), new Boundary_SF_200(A, TERMS)};
    }

    @Test
    public void functionsMatchTheIntegrals() {
        for (Boundary b : boundaries()) {
            for (int i = 0; i < TERMS; i++) {
                int term = i;
                String name = b.getClass().getSimpleName() + ", Term " + (i + 1);
                double tolerance = 1e-9;
                double cva = Math.max(1.0, b.getCv(i)) / A;
                check(name, b.IX(i), integral(x -> b.wx(term, x)), tolerance * A);
                check(name, b.IX(i), b.IX(i, A, 0.0), tolerance * A);
                check(name, b.IXX(i, i), integral(x -> b.wx(term, x) * b.wx(term, x)), tolerance * A);
                check(name, b.IdXdX(i, i), integral(x -> b.wdx(term, x) * b.wdx(term, x)), tolerance * A * cva * cva);
                check(name, b.IdX2dX2(i, i), integral(x -> b.wdx2(term, x) * b.wdx2(term, x)), tolerance * A * Math.pow(cva, 4));
                check(name, b.wdx2(i, A) - b.wdx2(i, 0.0), integral(x -> b.wdx3(term, x)), tolerance * cva * cva);
            }
        }
    }

    /** Legendre-Polynome allein, mit Funktionen an einer oder zwei Stellen und an den Rändern. */
    @Test
    public void legendreMatchesItsIntegrals() {
        double[][] nodes = {{}, {0.3}, {0.2, 0.8}, {}};
        int m = 14;
        for (int bc = 0; bc < 6; bc++) {
            for (int variant = 0; variant < nodes.length; variant++) {
                Boundary b = new Boundary_Legendre(A, m, bc, nodes[variant], variant == 3 ? 5 : Boundary_Legendre.NO_EDGES);
                // Auf den schmalen Randfunktionen ist die Vergleichsrechnung gröber
                double tolerance = variant == 3 ? 1e-5 : 1e-7;
                double[][][] f = new double[3][m][];
                for (int i = 0; i < m; i++) {
                    int term = i;
                    f[0][i] = values(x -> b.wx(term, x));
                    f[1][i] = values(x -> b.wdx(term, x));
                    f[2][i] = values(x -> b.wdx2(term, x));
                }
                double[] one = values(x -> 1.0);
                for (int i = 0; i < m; i++) {
                    String name = "Randbedingung " + bc + ", Variante " + variant + ", Term " + (i + 1);
                    check(name, gauss(f[0][i], one), b.IX(i), tolerance * Math.sqrt(A * b.IXX(i, i)));
                    check(name, b.IX(i), b.IX(i, A, 0.0), 1e-9 * Math.sqrt(A * b.IXX(i, i)));
                    double h = 1e-4 * A;
                    double x = 0.47 * A;
                    check(name, (b.wx(i, x + h) - b.wx(i, x - h)) / 2.0 / h, b.wdx(i, x), 1e-5 * (1e-12 + Math.sqrt(b.IdXdX(i, i))));
                    check(name, (b.wdx(i, x + h) - b.wdx(i, x - h)) / 2.0 / h, b.wdx2(i, x), 1e-5 * (1e-12 + Math.sqrt(b.IdX2dX2(i, i))));
                    check(name, (b.wdx2(i, x + h) - b.wdx2(i, x - h)) / 2.0 / h, b.wdx3(i, x), 1e-4 * (1e-12 + Math.sqrt(b.IdX2dX2(i, i))));
                    for (int p = 0; p < m; p++) {
                        double scale = Math.sqrt(b.IXX(i, i) * b.IXX(p, p));
                        check(name, gauss(f[0][i], f[0][p]), b.IXX(i, p), tolerance * scale);
                        double slope = Math.sqrt(b.IXX(i, i) * b.IdXdX(p, p));
                        check(name, gauss(f[0][i], f[1][p]), b.IXdX(i, p), tolerance * slope);
                        check(name, gauss(f[1][i], f[1][p]), b.IdXdX(i, p), tolerance * Math.sqrt(b.IdXdX(i, i) * b.IdXdX(p, p)));
                        check(name, gauss(f[0][i], f[2][p]), b.IXdX2(i, p), tolerance * Math.sqrt(b.IXX(i, i) * b.IdX2dX2(p, p)));
                        check(name, gauss(f[1][i], f[2][p]), b.IdXdX2(i, p), tolerance * Math.sqrt(b.IdXdX(i, i) * b.IdX2dX2(p, p)));
                        check(name, gauss(f[2][i], f[2][p]), b.IdX2dX2(i, p), tolerance * Math.sqrt(b.IdX2dX2(i, i) * b.IdX2dX2(p, p)));
                    }
                    boolean startFree = bc == 3, endFree = bc == 2 || bc == 3 || bc == 5;
                    boolean startClamped = bc == 1 || bc == 2, endClamped = bc == 1 || bc == 4;
                    double size = Math.sqrt(b.IXX(i, i) / A), angle = Math.sqrt(b.IdXdX(i, i) / A);
                    if (!startFree) {
                        assertEquals(name, 0.0, b.wx(i, 0.0), 1e-9 * size);
                    }
                    if (!endFree) {
                        assertEquals(name, 0.0, b.wx(i, A), 1e-9 * size);
                    }
                    if (startClamped) {
                        assertEquals(name, 0.0, b.wdx(i, 0.0), 1e-9 * angle);
                    }
                    if (endClamped) {
                        assertEquals(name, 0.0, b.wdx(i, A), 1e-9 * angle);
                    }
                }
            }
        }
    }

    @Test
    public void functionsFulfilTheConditionsAtTheEnd() {
        for (int i = 0; i < TERMS; i++) {
            Boundary cc = new Boundary_CC_200(A, TERMS);
            assertEquals("Term " + (i + 1), 0.0, cc.wx(i, A), 1e-11);
            assertEquals("Term " + (i + 1), 0.0, cc.wdx(i, A) * A / cc.getCv(i), 1e-11);
            Boundary cf = new Boundary_CF_200(A, TERMS);
            assertEquals("Term " + (i + 1), 0.0, cf.wdx2(i, A) * Math.pow(A / cf.getCv(i), 2), 1e-11);
        }
    }

    /** Eingespannte Platte: Zwei zur Mitte symmetrische Einzellasten ergeben dieselbe Durchsenkung. */
    @Test
    public void pointLoadsAreSymmetric() {
        for (int terms : new int[]{10, 16, 20}) {
            double w = deflection(terms, 1.0);
            assertEquals(terms + " Terme", w, deflection(terms, -1.0), 1e-9 * w);
        }
    }

    private static double deflection(int terms, double side) {
        DeformationInput input = new DeformationInput(500.0, 500.0, new StandardDMatrixServiceImpl(), 1, 1, terms, terms);
        input.addLoad(new PointLoad("F", side * 200.0, side * 200.0, 10.0));
        double max = 0.0;
        for (double[] row : new DeformationPlate(input, Deformation.calc(TestLaminates.carbon(true, 0.125, 0.0, 90.0), input)).getValues(DeformationPlate.DISPLACEMENT_Z)) {
            for (double value : row) {
                max = Math.max(max, value);
            }
        }
        return max;
    }

    private static void check(String name, double expected, double actual, double tolerance) {
        assertEquals(name, expected, actual, tolerance);
    }

    /** Werte an den Gaußpunkten, zwei je Schritt. Die zweite Ableitung springt an den Grenzen, dort liegt so kein Punkt. */
    private static double[] values(DoubleUnaryOperator f) {
        double[] values = new double[2 * STEPS];
        for (int i = 0; i < STEPS; i++) {
            values[2 * i] = f.applyAsDouble((i + 0.5 - 0.5 / Math.sqrt(3.0)) * A / STEPS);
            values[2 * i + 1] = f.applyAsDouble((i + 0.5 + 0.5 / Math.sqrt(3.0)) * A / STEPS);
        }
        return values;
    }

    private static double gauss(double[] f, double[] g) {
        double sum = 0.0;
        for (int i = 0; i < f.length; i++) {
            sum += f[i] * g[i];
        }
        return 0.5 * A / STEPS * sum;
    }

    /** Simpson */
    private static double integral(DoubleUnaryOperator f) {
        int steps = 20000;
        double h = A / steps;
        double sum = f.applyAsDouble(0.0) + f.applyAsDouble(A);
        for (int i = 1; i < steps; i++) {
            sum += (i % 2 == 0 ? 2.0 : 4.0) * f.applyAsDouble(i * h);
        }
        return sum * h / 3.0;
    }
}
