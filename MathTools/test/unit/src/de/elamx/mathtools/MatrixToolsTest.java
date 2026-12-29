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
package de.elamx.mathtools;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.util.Random;
import java.util.concurrent.CancellationException;
import org.junit.Test;

public class MatrixToolsTest {

    private static final double[][] A = {{4.0, 1.0, 0.5, 0.0}, {1.0, 3.0, 0.0, 0.2}, {0.5, 0.0, 2.0, 0.1}, {0.0, 0.2, 0.1, 1.0}};

    @Test
    public void inverse() {
        for (double[][] a : new double[][][]{A, {{4.0, 1.0, 0.5}, {1.0, 3.0, 0.0}, {0.5, 0.0, 2.0}}}) {
            double[][] product = MatrixTools.MatMult(a, MatrixTools.getInverse(a));
            for (int i = 0; i < a.length; i++) {
                double[] unit = new double[a.length];
                unit[i] = 1.0;
                assertArrayEquals(unit, product[i], 1e-14);
            }
        }
    }

    @Test
    public void linearEquations() {
        double[] x = {1.0, -2.0, 3.0, -4.0};
        double[] b = MatrixTools.MatVecMult(A, x);
        assertArrayEquals(x, MatrixTools.solveAbCholesky(A, b), 1e-13);
        assertArrayEquals(x, MatrixTools.solveAbLU(A, b), 1e-13);
    }

    /** Für die getauschten Zeilen ist x vorgegeben und b gesucht. */
    @Test
    public void linearEquationsWithExchange() {
        double[][] a = randomPositiveDefinite(6, 1);
        double[] x = {1.0, -2.0, 3.0, -4.0, 5.0, -6.0};
        double[] b = MatrixTools.MatVecMult(a, x);
        boolean[] exchange = {false, true, false, true, true, false};
        double[] rhs = new double[6];
        double[] expected = new double[6];
        for (int i = 0; i < 6; i++) {
            rhs[i] = exchange[i] ? x[i] : b[i];
            expected[i] = exchange[i] ? b[i] : x[i];
        }
        assertArrayEquals(expected, MatrixTools.solveAbWithExchange(a, rhs, exchange), 1e-10);
    }

    @Test
    public void notPositiveDefiniteMatrixIsReported() {
        double[][] indefinite = {{1.0, 2.0, 0.0, 0.0}, {2.0, 1.0, 0.0, 0.0}, {0.0, 0.0, 1.0, 0.0}, {0.0, 0.0, 0.0, 1.0}};
        double[][] singular = {{0.0, 0.0, 0.0, 0.0}, {0.0, 1.0, 0.0, 0.0}, {0.0, 0.0, 1.0, 0.0}, {0.0, 0.0, 0.0, 1.0}};
        double[][] invalid = {{Double.NaN, 0.0, 0.0, 0.0}, {0.0, 1.0, 0.0, 0.0}, {0.0, 0.0, 1.0, 0.0}, {0.0, 0.0, 0.0, 1.0}};
        for (double[][] a : new double[][][]{indefinite, singular, invalid}) {
            assertThrows(ArithmeticException.class, () -> MatrixTools.getInverse(a));
            assertThrows(ArithmeticException.class, () -> MatrixTools.solveAbCholesky(a, new double[4]));
            assertThrows(ArithmeticException.class, () -> MatrixTools.getEigenValues(new double[4][4], a, 4, 2, 2, new double[4][2][2]));
        }
        String message = assertThrows(ArithmeticException.class, () -> MatrixTools.getInverse(indefinite)).getMessage();
        assertEquals(message, true, message.contains("2"));
    }

    /** K*x = -lambda*Kg*x mit K = E: Die Eigenwerte von Kg sind -3 und -1. */
    @Test
    public void eigenvalues() {
        double[][][] vectors = new double[2][2][1];
        double[] values = MatrixTools.getEigenValues(new double[][]{{-2.0, -1.0}, {-1.0, -2.0}}, new double[][]{{1.0, 0.0}, {0.0, 1.0}}, 2, 2, 1, vectors);
        assertArrayEquals(new double[]{1.0 / 3.0, 1.0}, values, 1e-15);
        assertEquals(1.0, vectors[0][0][0] / vectors[0][1][0], 1e-14);
        assertEquals(-1.0, vectors[1][0][0] / vectors[1][1][0], 1e-14);
    }

    /** Die Einheiten dürfen das Ergebnis nicht ändern: Kg*s ergibt lambda/s und dieselben Eigenvektoren. */
    @Test
    public void eigenvaluesDoNotDependOnUnits() {
        double[][][] vectors = new double[36][6][6];
        double[] values = eigenvalues(6, 1.0, vectors);
        for (double scale : new double[]{1e-12, 1e-6, 1e6, 1e12}) {
            double[][][] scaledVectors = new double[36][6][6];
            double[] scaledValues = eigenvalues(6, scale, scaledVectors);
            for (int i = 0; i < values.length; i++) {
                assertEquals(values[i], scaledValues[i] * scale, 1e-9 * Math.abs(values[i]));
                for (int m = 0; m < 6; m++) {
                    assertArrayEquals(vectors[i][m], scaledVectors[i][m], 1e-8);
                }
            }
        }
    }

    /** Diese Größe braucht mehr als 100000 Drehungen. Die Paare müssen trotzdem die Gleichung erfüllen. */
    @Test
    public void largeProblemConverges() {
        int size = 18;
        double[][][] vectors = new double[size * size][size][size];
        double[] values = eigenvalues(size, 1.0, vectors);
        double[][] k = randomPositiveDefinite(size * size, 2);
        double[][] kg = randomPositiveDefinite(size * size, 3);
        for (int i = 0; i < values.length; i++) {
            double[] x = new double[size * size];
            for (int m = 0; m < size; m++) {
                System.arraycopy(vectors[i][m], 0, x, m * size, size);
            }
            double[] left = MatrixTools.MatVecMult(k, x);
            double[] right = MatrixTools.multiply(MatrixTools.MatVecMult(kg, x), -values[i]);
            assertArrayEquals("Eigenwert " + i, left, right, 1e-9 * size * size);
        }
    }

    @Test
    public void invalidLoadsAreReported() {
        double[][] kg = {{Double.NaN, 0.0}, {0.0, 1.0}};
        assertThrows(ArithmeticException.class, () -> MatrixTools.getEigenValues(kg, new double[][]{{1.0, 0.0}, {0.0, 1.0}}, 2, 2, 1, new double[2][2][1]));
    }

    @Test
    public void eigenvaluesCanBeCancelled() {
        Thread.currentThread().interrupt();
        try {
            assertThrows(CancellationException.class, () -> eigenvalues(3, 1.0, new double[9][3][3]));
        } finally {
            Thread.interrupted();
        }
    }

    private static double[] eigenvalues(int terms, double scale, double[][][] vectors) {
        int size = terms * terms;
        double[][] kg = randomPositiveDefinite(size, 3);
        for (double[] row : kg) {
            for (int i = 0; i < size; i++) {
                row[i] *= scale;
            }
        }
        return MatrixTools.getEigenValues(kg, randomPositiveDefinite(size, 2), size, terms, terms, vectors);
    }

    static double[][] randomPositiveDefinite(int size, long seed) {
        Random random = new Random(seed);
        double[][] a = new double[size][size];
        for (int i = 0; i < size; i++) {
            for (int j = 0; j < i; j++) {
                a[i][j] = a[j][i] = random.nextDouble() - 0.5;
            }
            a[i][i] = size;
        }
        return a;
    }
}
