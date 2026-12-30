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

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.Boundary.PlateBoundaries;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.mathtools.MatrixTools;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToDoubleFunction;
import org.openide.util.NbBundle;

/**
 * Zerlegung des Gleichungssystems in unabhängige Teile.
 * <p>
 * Sind gegenüberliegende Ränder gleich gelagert und liegen die Steifen
 * punktsymmetrisch, ändert sich die Aufgabe bei der Drehung (x, y) nach
 * (-x, -y) nicht, auch nicht mit D16, D26 und Schub. Bei geraden und ungeraden
 * Ansatzfunktionen koppeln dann nur Terme mit derselben Symmetrie, die Matrizen
 * zerfallen in zwei Blöcke halber Größe.
 */
final class RitzBlocks {

    private static final int LAST_BOUNDARY = 5; // SF, siehe Input.getBcx

    private final int m;
    private final int n;
    private final int[][] blocks;
    private final boolean movable;

    RitzBlocks(Input input, PlateBoundaries boundaries, int m, int n) {
        this.m = m;
        this.n = n;
        movable = input.getAnsatz() != Ansatz.BEAM && PlateBoundaries.isMovable(input.getBcx(), input.getBcy());
        int[] all = new int[m * n];
        Arrays.setAll(all, i -> i);
        if (m * n > 1 && boundaries.x().getParity(0) != 0 && boundaries.y().getParity(0) != 0 && isSymmetric(input.getStiffenerProperties())) {
            blocks = new int[][]{filter(all, boundaries, 1), filter(all, boundaries, -1)};
        } else {
            blocks = new int[][]{all};
        }
    }

    /** @throws ArithmeticException mit einer Meldung, wenn sich mit den Eingaben nicht rechnen lässt */
    static void checkInput(CLT_Laminate laminate, Input input) {
        if (laminate.getCLTLayers().length == 0) {
            throw new ArithmeticException(NbBundle.getMessage(RitzBlocks.class, "RitzBlocks.noLayers"));
        }
        laminate.checkInput();
        if (!(input.getLength() > 0.0 && input.getWidth() > 0.0 && Double.isFinite(input.getLength()) && Double.isFinite(input.getWidth()))) {
            throw new ArithmeticException(NbBundle.getMessage(RitzBlocks.class, "RitzBlocks.dimensions"));
        }
        if (input.getM() < 1 || input.getN() < 1) {
            throw new ArithmeticException(NbBundle.getMessage(RitzBlocks.class, "RitzBlocks.terms"));
        }
        if (input.getBcx() < 0 || input.getBcx() > LAST_BOUNDARY || input.getBcy() < 0 || input.getBcy() > LAST_BOUNDARY) {
            throw new ArithmeticException(NbBundle.getMessage(RitzBlocks.class, "RitzBlocks.boundary"));
        }
    }

    /**
     * Ansatz für eine Rechnung, die eine gelagerte Platte braucht. Polynome
     * stellen Bewegungen ohne Verformung genau dar, die Steifigkeitsmatrix wäre
     * dann bis auf Rundungsfehler singulär.
     *
     * @throws ArithmeticException wenn die Platte nicht ausreichend gelagert ist
     */
    static PlateBoundaries createSupported(Input input, int m, int n) {
        if (input.getAnsatz() != Ansatz.BEAM && PlateBoundaries.isMovable(input.getBcx(), input.getBcy())) {
            throw new ArithmeticException(NbBundle.getMessage(RitzBlocks.class, "RitzBlocks.movable"));
        }
        return PlateBoundaries.create(input, m, n);
    }

    private int[] filter(int[] all, PlateBoundaries boundaries, int parity) {
        return Arrays.stream(all).filter(i -> boundaries.x().getParity(i / n) * boundaries.y().getParity(i % n) == parity).toArray();
    }

    /** Zu jeder Steife gehört am gespiegelten Ort dieselbe Steifigkeit und Masse. */
    private static boolean isSymmetric(List<StiffenerProperties> stiffeners) {
        List<ToDoubleFunction<StiffenerProperties>> properties = List.of(s -> s.getE() * s.getI(), s -> s.getG() * s.getJ(), s -> s.getRho() * s.getA(), s -> s.getE() * s.getA());
        for (StiffenerProperties s : stiffeners) {
            for (ToDoubleFunction<StiffenerProperties> property : properties) {
                double here = 0.0;
                double opposite = 0.0;
                for (StiffenerProperties t : stiffeners) {
                    if (t.getDirection() == s.getDirection()) {
                        here += t.getPosition() == s.getPosition() ? property.applyAsDouble(t) : 0.0;
                        opposite += t.getPosition() == -s.getPosition() ? property.applyAsDouble(t) : 0.0;
                    }
                }
                if (!(Math.abs(here - opposite) <= 1.0E-12 * Math.abs(here))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Kleinster positiver Eigenwert von (K + lambda*Kg)*x = 0, NaN, wenn es keinen gibt. */
    double getSmallestPositiveEigenValue(double[][] kgmat, double[][] kmat) {
        double smallest = Double.NaN;
        for (int[] block : blocks) {
            double value = MatrixTools.getSmallestPositiveEigenValue(extract(kgmat, block), extract(kmat, block));
            if (!(smallest <= value)) {
                smallest = Double.isNaN(value) ? smallest : value;
            }
        }
        return smallest;
    }

    /** Wie {@link MatrixTools#getEigenValues} für alle Eigenwerte. */
    double[] getEigenValues(double[][] kgmat, double[][] kmat, double[][][] eigenvecs) {
        int number = m * n;
        if (blocks.length == 1) {
            return MatrixTools.getEigenValues(kgmat, kmat, number, m, n, eigenvecs);
        }
        double[] values = new double[number];
        double[][][] vectors = new double[number][m][n];
        int offset = 0;
        for (int[] block : blocks) {
            double[][][] blockVectors = new double[block.length][1][block.length];
            double[] blockValues = MatrixTools.getEigenValues(extract(kgmat, block), extract(kmat, block), block.length, 1, block.length, blockVectors);
            for (int i = 0; i < block.length; i++) {
                values[offset + i] = blockValues[i];
                for (int k = 0; k < block.length; k++) {
                    vectors[offset + i][block[k] / n][block[k] % n] = blockVectors[i][0][k];
                }
            }
            offset += block.length;
        }
        Integer[] order = new Integer[number];
        Arrays.setAll(order, i -> i);
        Arrays.sort(order, Comparator.comparingDouble(i -> Math.abs(values[i])));
        double[] sorted = new double[number];
        for (int i = 0; i < number; i++) {
            sorted[i] = values[order[i]];
            eigenvecs[i] = vectors[order[i]];
        }
        return sorted;
    }

    /**
     * Quadrate der Eigenkreisfrequenzen aus (K + lambda*M)*x = 0 mit negativer
     * Massenmatrix M. Eine bewegliche Platte ist mit den Legendre-Polynomen
     * erlaubt: Ihre Bewegungen ohne Verformung haben die Frequenz null.
     */
    double[] getVibrationEigenValues(double[][] mmat, double[][] kmat, double[][][] eigenvecs) {
        if (!movable) {
            return getEigenValues(mmat, kmat, eigenvecs);
        }
        // K - shift*M ist positiv definit und hat um shift größere Eigenwerte
        double shift = Double.POSITIVE_INFINITY;
        for (int i = 0; i < kmat.length; i++) {
            double value = kmat[i][i] / -mmat[i][i];
            if (value > 0.0) {
                shift = Math.min(shift, value);
            }
        }
        for (int i = 0; i < kmat.length; i++) {
            for (int k = 0; k < kmat.length; k++) {
                kmat[i][k] -= shift * mmat[i][k];
            }
        }
        double[] values = getEigenValues(mmat, kmat, eigenvecs);
        for (int i = 0; i < values.length; i++) {
            values[i] -= shift;
            if (Math.abs(values[i]) < 1.0E-8 * shift) {
                values[i] = 0.0;
            }
        }
        return values;
    }

    /** Löst K*x = f. */
    double[] solve(double[][] kmat, double[] fvec) {
        double[] result = new double[fvec.length];
        for (int[] block : blocks) {
            double[] x = MatrixTools.solveAbCholesky(extract(kmat, block), Arrays.stream(block).mapToDouble(i -> fvec[i]).toArray());
            for (int k = 0; k < block.length; k++) {
                result[block[k]] = x[k];
            }
        }
        return result;
    }

    private double[][] extract(double[][] matrix, int[] block) {
        if (blocks.length == 1) {
            return matrix;
        }
        double[][] part = new double[block.length][block.length];
        for (int i = 0; i < block.length; i++) {
            double[] row = matrix[block[i]];
            for (int k = 0; k < block.length; k++) {
                part[i][k] = row[block[k]];
            }
        }
        return part;
    }
}
