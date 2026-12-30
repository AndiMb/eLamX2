/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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

import java.text.MessageFormat;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import java.util.ResourceBundle;
import java.util.concurrent.CancellationException;
import java.util.stream.IntStream;

/**
 *
 * @author Andreas Hauffe
 */
public class MatrixTools {

    /** Relative Maschinengenauigkeit */
    private static final double EPS = Math.ulp(1.0);

    /** Mehr als etwa zwei Schritte je Eigenwert braucht das QL-Verfahren in der Praxis nicht. */
    private static final int MAX_QL_STEPS = 50;

    /**
     * Liefert die Maximumnorm einer Matrix zurück.
     * @param mat
     * @return Maximumnorm der Matrix
     */
    public static double getMaximumNorm(double[][] mat) {
        double max = 0.0;
        for (int ii = 0; ii < 3; ii++) {
            for (int jj = 0; jj < 3; jj++) {
                max = Math.max(max, Math.abs(mat[ii][jj]));
            }
        }
        return max;
    }
    
    /**
     * Liefert die Determinante einer 3x3 Matrix. Weitere Berechnungsverfahren
     * für andere Matrizen müssen noch implementiert werden.
     *
     * @param mat
     * @return Determinante der übergebenen Matrix
     */
    public static double getDet(double[][] mat) {
        switch (mat.length) {
            case 3:
                return getDet3x3(mat);
            default:
                throw new UnsupportedOperationException("Not supported yet.");
        }
    }

    /**
     * Liefert die Determinate einer 3x3-Matrix.
     *
     * @return Determinate der 3x3-Matrix
     */
    private static double getDet3x3(double[][] mat) {
        double value
                = mat[0][0] * mat[1][1] * mat[2][2]
                + mat[0][1] * mat[1][2] * mat[2][0]
                + mat[0][2] * mat[1][0] * mat[2][1]
                - mat[0][0] * mat[1][2] * mat[2][1]
                - mat[0][1] * mat[1][0] * mat[2][2]
                - mat[0][2] * mat[1][1] * mat[2][0];
        return value;
    }

    /**
     * Liefert die Inverse eine quadratischen positiv definiten Matrix In der
     * Methode wird entschieden, welches Algorithmus dafür verwendet wird. Für
     * erst ab größer 3x3 wird eine Choleskyzerlegung verwendet.
     *
     * @param mat
     * @return inverse der Matrix mat
     */
    public static double[][] getInverse(double[][] mat) {
        switch (mat.length) {
            case 3:
                return getInverse3x3(mat);
            default:
                return getInverseCholesky(mat);
        }
    }

    private static double[][] getInverse3x3(double[][] mat) {
        double[][] inv = new double[3][3];

        // Hier kann nochmal korrigiert werden. Die Inverse einer symmetrischen Matrix sollte wieder symmetrisch sein.
        inv[0][0] = mat[1][1] * mat[2][2] - mat[1][2] * mat[2][1];
        inv[0][1] = mat[0][2] * mat[2][1] - mat[0][1] * mat[2][2];
        inv[0][2] = mat[0][1] * mat[1][2] - mat[0][2] * mat[1][1];
        inv[1][0] = mat[1][2] * mat[2][0] - mat[1][0] * mat[2][2];
        inv[1][1] = mat[0][0] * mat[2][2] - mat[0][2] * mat[2][0];
        inv[1][2] = mat[0][2] * mat[1][0] - mat[0][0] * mat[1][2];
        inv[2][0] = mat[1][0] * mat[2][1] - mat[1][1] * mat[2][0];
        inv[2][1] = mat[0][1] * mat[2][0] - mat[0][0] * mat[2][1];
        inv[2][2] = mat[0][0] * mat[1][1] - mat[0][1] * mat[1][0];

        double detInv = 1.0 / getDet(mat);

        for (int ii = 0; ii < 3; ii++) {
            for (int jj = 0; jj < 3; jj++) {
                inv[ii][jj] *= detInv;
            }
        }

        return inv;
    }

    /**
     * Cholesky-Faktorisierung A = L*L' einer symmetrischen Matrix.
     *
     * @param A symmetrisch positiv definite Matrix
     * @param nm Anzahl der Zeilen
     * @return L, Elemente unterhalb und auf der Hauptdiagonalen
     * @throws ArithmeticException wenn A nicht positiv definit ist
     */
    private static double[][] getCholesky(double[][] A, int nm) {
        double[][] L = new double[nm][nm];
        int[] first = getFirst(A);
        for (int i = 0; i < nm; i++) {
            double[] row = L[i];
            double h = 0.0;
            for (int j = first[i]; j < i; j++) {
                h += row[j] * row[j];
            }
            h = A[i][i] - h;
            if (!(h > 0.0)) {   // so wird auch NaN erkannt
                throw new ArithmeticException(getMessage("MatrixTools.notPositiveDefinite", i + 1));
            }
            row[i] = Math.sqrt(h);
            for (int ii = i + 1; ii < nm; ii++) {
                if (first[ii] <= i) {
                    double[] other = L[ii];
                    h = 0.0;
                    for (int j = Math.max(first[i], first[ii]); j < i; j++) {
                        h += other[j] * row[j];
                    }
                    other[i] = (A[ii][i] - h) / row[i];
                }
            }
        }
        return L;
    }

    /**
     * Erste von null verschiedene Spalte jeder Zeile. Links davon bleibt die
     * Cholesky-Zerlegung null, diese Rechenschritte lassen sich auslassen.
     */
    private static int[] getFirst(double[][] A) {
        int[] first = new int[A.length];
        for (int i = 0; i < A.length; i++) {
            while (first[i] < i && A[i][first[i]] == 0.0) {
                first[i]++;
            }
        }
        return first;
    }

    /**
     * Kleinster positiver Eigenwert von (K + lambda*Kg)*x = 0 mit dem
     * Lanczos-Verfahren. Ohne die übrigen Eigenwerte und ohne Eigenvektoren
     * geht das bei großen Matrizen viel schneller als {@link #getEigenValues}.
     *
     * @param Kg symmetrische Matrix
     * @param K symmetrisch positiv definite Matrix
     * @return kleinster positiver Eigenwert, NaN, wenn es keinen gibt
     * @throws ArithmeticException wenn K nicht positiv definit ist oder das
     * Verfahren nicht konvergiert
     */
    public static double getSmallestPositiveEigenValue(double[][] Kg, double[][] K) {
        int nm = K.length;
        double[][] L = getCholesky(K, nm);
        int[] first = getFirst(L);
        int[][] nonZero = new int[nm][];
        for (int i = 0; i < nm; i++) {
            double[] row = Kg[i];
            nonZero[i] = IntStream.range(0, nm).filter(k -> row[k] != 0.0).toArray();
        }
        int maxSteps = Math.min(nm, 500);
        double[][] basis = new double[maxSteps][];
        double[] diagonal = new double[maxSteps];
        double[] offDiagonal = new double[maxSteps];

        // Zufälliger Startvektor mit festem Startwert: Er enthält Anteile aller Eigenformen
        Random random = new Random(1);
        double[] v = new double[nm];
        for (int i = 0; i < nm; i++) {
            v[i] = random.nextDouble() - 0.5;
        }
        scale(v, 1.0 / Math.sqrt(dot(v, v)));

        // Gesucht ist der größte Eigenwert 1/lambda von -inv(L)*Kg*inv(L^t)
        double previous = Double.NaN;
        double size = 0.0;
        for (int step = 0; step < maxSteps; step++) {
            if (Thread.currentThread().isInterrupted()) {
                throw new CancellationException();
            }
            basis[step] = v;
            double[] w = applyInverse(Kg, nonZero, L, first, v);
            double norm = Math.sqrt(dot(w, w));
            size = Math.max(size, norm);
            diagonal[step] = dot(w, v);
            // Zweimal, damit die Vektoren trotz Rundung orthogonal bleiben
            for (int pass = 0; pass < 2; pass++) {
                for (int k = 0; k <= step; k++) {
                    double h = dot(w, basis[k]);
                    for (int i = 0; i < nm; i++) {
                        w[i] -= h * basis[k][i];
                    }
                }
            }
            double beta = Math.sqrt(dot(w, w));
            boolean complete = step == nm - 1 || !(beta > 1.0E-13 * norm);
            if (complete || step % 10 == 9) {
                double largest = getLargestEigenValue(diagonal, offDiagonal, step + 1);
                if (complete || Math.abs(largest - previous) <= 1.0E-9 * Math.abs(largest)) {
                    // Kleinere Werte sind Rundungsfehler von null
                    return largest > nm * EPS * size ? 1.0 / largest : Double.NaN;
                }
                previous = largest;
            }
            offDiagonal[step] = beta;
            scale(w, 1.0 / beta);
            v = w;
        }
        throw new ArithmeticException(getMessage("MatrixTools.noConvergence", maxSteps));
    }

    /** -inv(L)*Kg*inv(L^t)*v */
    private static double[] applyInverse(double[][] Kg, int[][] nonZero, double[][] L, int[] first, double[] v) {
        int nm = v.length;
        double[] x = v.clone();
        for (int i = nm - 1; i >= 0; i--) {
            double[] row = L[i];
            x[i] /= row[i];
            for (int j = first[i]; j < i; j++) {
                x[j] -= row[j] * x[i];
            }
        }
        double[] y = new double[nm];
        for (int i = 0; i < nm; i++) {
            double h = 0.0;
            for (int k : nonZero[i]) {
                h += Kg[i][k] * x[k];
            }
            h = -h;
            for (int j = first[i]; j < i; j++) {
                h -= L[i][j] * y[j];
            }
            y[i] = h / L[i][i];
        }
        return y;
    }

    /** Größter Eigenwert einer symmetrischen Tridiagonalmatrix durch Bisektion. */
    private static double getLargestEigenValue(double[] diagonal, double[] offDiagonal, int size) {
        double low = Double.NEGATIVE_INFINITY;
        double high = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < size; i++) {
            low = Math.max(low, diagonal[i]);
            high = Math.max(high, diagonal[i] + (i > 0 ? offDiagonal[i - 1] : 0.0) + (i < size - 1 ? offDiagonal[i] : 0.0));
        }
        while (true) {
            double middle = 0.5 * (low + high);
            if (!(middle > low && middle < high)) {
                return high;
            }
            // Sind alle Pivots von T - middle*I negativ, liegen alle Eigenwerte darunter
            double pivot = diagonal[0] - middle;
            for (int i = 1; i < size && pivot < 0.0; i++) {
                pivot = diagonal[i] - middle - offDiagonal[i - 1] * offDiagonal[i - 1] / pivot;
            }
            if (pivot < 0.0) {
                high = middle;
            } else {
                low = middle;
            }
        }
    }

    private static double dot(double[] a, double[] b) {
        return dot(a, b, a.length);
    }

    /** Skalarprodukt der ersten Elemente */
    private static double dot(double[] a, double[] b, int length) {
        double sum = 0.0;
        for (int i = 0; i < length; i++) {
            sum += a[i] * b[i];
        }
        return sum;
    }

    /** a -= factor*b für die ersten Elemente */
    private static void subtract(double[] a, double factor, double[] b, int length) {
        for (int i = 0; i < length; i++) {
            a[i] -= factor * b[i];
        }
    }

    private static void scale(double[] a, double factor) {
        for (int i = 0; i < a.length; i++) {
            a[i] *= factor;
        }
    }

    private static String getMessage(String key, Object... args) {
        return MessageFormat.format(ResourceBundle.getBundle("de.elamx.mathtools.Bundle").getString(key), args);
    }

    private static double[][] getInverseCholesky(double[][] mat) {

        int i, ii, j;
        int m = mat.length;
        double h;
        double[] tempVec;
        double[] x = new double[m];
        double[][] L = getCholesky(mat, m);

        //Elemente von L sind jetzt unterhalb der Hauptdiagonale gespeichert
        //Inverse von L berechnen:
        for (i = 0; i < m; i++) {
            x[i] = 1.0 / L[i][i];
            for (j = i + 1; j < m; j++) {
                h = 0;
                tempVec = L[j];
                for (ii = i; ii <= j - 1; ii++) {
                    h += tempVec[ii] * x[ii];
                }

                x[j] = -h / tempVec[j];
            }

            for (j = i; j < m; j++) {
                L[i][j] = x[j];
            }
        }

        double[][] kInverse = new double[m][m];

        //Berechnung des Matrizenprodukts inv(L) * inv(L^t):
        //(gespeichert wird dies in K; beachte Symmetrie)
        for (i = 0; i < m; i++) {
            for (j = 0; j <= i; j++) {
                kInverse[i][j] = L[j][i];
            }
        }

        for (i = 0; i < m; i++) {
            tempVec = kInverse[i];
            for (j = i; j < m; j++) {
                h = 0;
                for (ii = Math.min(i, j); ii < m; ii++) {
                    h += L[i][ii] * kInverse[ii][j];
                }
                tempVec[j] = h;
            }
        }

        for (i = 0; i < m; i++) {
            for (j = i; j < m; j++) {
                kInverse[j][i] = kInverse[i][j];
            }
        }

        return kInverse;
    }

    /**
     * Löst das lineare Gleichungssystem Ax=b mittels Cholesky-Faktorisierung.
     * Das Verfahren basiert auf der Arbeit von M. Herrich: "Eigenwertberechnung
     * nach dem Jacobi-Verfahren" und wird auch im Beulmodul verwendet.
     *
     * @param A symmetrisch positiv definite Matrix
     * @param b rechte Seite
     * @return Lösungsvektor des Gleichungssystems.
     * @throws ArithmeticException wenn A nicht positiv definit ist
     */
    public static double[] solveAbCholesky(double[][] A, double[] b) {

        int i;
        int nm = A.length;
        double[] x = new double[nm];

        // Cholesky-Faktorisierung von A:
        // L*L'*x = b
        double[][] L = getCholesky(A, nm);

        // Umspeichern der rechte Seite in den Lösungsvektor
        for (i = 0; i < nm; i++) {
            x[i] = b[i];
        }

        // Löse L*y = b;
        for (int k = 0; k < nm; k++) {
            for (i = 0; i < k; i++) {
                x[k] -= x[i] * L[k][i];
            }
            x[k] /= L[k][k];
        }

        // Löse L'*x = y;
        for (int k = nm - 1; k >= 0; k--) {
            for (i = k + 1; i < nm; i++) {
                x[k] -= x[i] * L[i][k];
            }
            x[k] /= L[k][k];
        }
        return x;
    }

    /**
     * Löst das lineare Gleichungssystem Ax=b mittels LU-Faktorisierung.
     *
     * @param B symmetrische Matrix
     * @param b rechte Seite
     * @return Lösungsvektor des Gleichungssystems.
     */
    public static double[] solveAbLU(double[][] B, double[] b) {

        int n;
        double u;

        double[][] A, L, U;

        n = B.length;
        A = new double[n][n];
        L = new double[n][n];
        U = new double[n][n];
        for (int i = 0; i < n; i++) {
            System.arraycopy(B[i], 0, A[i], 0, n);
        } // i-te Zeile von B kopieren

        // Zerlegung
        for (int k = 0; k < n; k++) {
            // k-te Zeile+Spalte von L+U berechnen
            u = A[k][k];
            U[k][k] = u;
            L[k][k] = 1.0;
            System.arraycopy(A[k], k + 1, U[k], k + 1, n - (k + 1));
            for (int i = k + 1; i < n; i++) {
                L[i][k] = A[i][k] / u;
            }
            // A in A'' umformen fuer nächsten Schritt
            for (int i = k + 1; i < n; i++) {
                for (int j = k + 1; j < n; j++) {
                    A[i][j] -= L[i][k] * U[k][j];
                }
            }
        }

        // löse untere L * y = b
        double[] y = new double[n];
        for (int i = 0; i < n; i++) {
            y[i] = b[i];                                                       // i-te Zeile auflösen nach y[i]
            for (int j = 0; j < i; j++) {
                y[i] -= L[i][j] * y[j];
            }             // dazu alle y[j] mit j<i einsetzen
        }

        // lösere obere löse U * x = y
        double[] x = new double[n];
        for (int i = n - 1; i >= 0; i--) {
            x[i] = y[i];                                                       // i-te Zeile auflösen nach U[i][i]*x[i]
            for (int j = i + 1; j < n; j++) {
                x[i] -= U[i][j] * x[j];
            }        // dazu alle x[j] mit j>i einsetzen
            x[i] /= U[i][i];                                                   // jetzt auflösen nach x[i]
        }

        return x;
    }

    /**
     * Löst das lineare Gleichungssystem Ax=b mittels LU-Faktorisierung. Das
     * Verfahren basiert auf der Arbeit von M. Herrich: "Eigenwertberechnung
     * nach dem Jacobi-Verfahren" und wird auch im Beulmodul verwendet. Vorher
     * wird für ausgewählte Werte die linke und die rechte Seite getauscht.
     *
     * @param A symmetrisch positiv definite Matrix
     * @param b rechte Seite
     * @param exchange Angabe ueber Austausch der entsprechenden Elemente
     * @return Lösungsvektor des Gleichungssystems.
     */
    public static double[] solveAbWithExchange(double[][] A, double[] b, boolean[] exchange) {
        double[][] tA = new double[A.length][A[0].length];
        for (int i = 0; i < A.length; i++) {
            System.arraycopy(A[i], 0, tA[i], 0, A[0].length);
        }
        for (int i = 0; i < 6; i++) {
            if (exchange[i]) {
                tA = exchange(tA, i, i);
            }
        }

        return solveAbLU(tA, b);
    }

    /**
     * Austausch der Abhängigen nach Bronstein S279.
     *
     * Dieser Austausch erzeugt unsymmetrische Matrizen. Somit kann das
     * Cholesky-Verfahren zur Lösung des Gleichungssystems nicht verwendet
     * werden.
     *
     */
    private static double[][] exchange(double[][] mat, int i, int k) {
        if (mat == null) {
            return null;
        }

        int m = mat.length;
        int n = mat[0].length;

        double[][] newMat = new double[m][n];

        newMat[i][k] = 1.0 / mat[i][k];

        for (int mu = 0; mu < m; mu++) {
            if (mu == i) {
                continue;
            }
            newMat[mu][k] = mat[mu][k] / mat[i][k];
        }

        for (int nu = 0; nu < n; nu++) {
            if (nu == k) {
                continue;
            }
            newMat[i][nu] = -mat[i][nu] / mat[i][k];
        }

        for (int mu = 0; mu < m; mu++) {
            if (mu == i) {
                continue;
            }
            for (int nu = 0; nu < n; nu++) {
                if (nu == k) {
                    continue;
                }
                newMat[mu][nu] = mat[mu][nu] - mat[mu][k] * mat[i][nu] / mat[i][k];
            }
        }

        return newMat;
    }

    /**
     * Eigenwerte und Eigenvektoren von (K + lambda*Kg)*x = 0, nach dem Betrag
     * der Eigenwerte aufsteigend sortiert. Die Aufgabe wird mit der
     * Cholesky-Zerlegung von K auf eine symmetrische Matrix zurückgeführt,
     * diese mit Householder-Spiegelungen auf Tridiagonalform gebracht und mit
     * dem impliziten QL-Verfahren gelöst (Golub, Van Loan: Matrix Computations,
     * Kapitel 8.3).
     *
     * @param Kg symmetrische Matrix
     * @param K symmetrisch positiv definite Matrix
     * @param number Anzahl der gesuchten Eigenwerte
     * @param m Anzahl der Terme in x-Richtung
     * @param n Anzahl der Terme in y-Richtung
     * @param eigenvecs nimmt die Eigenvektoren mit der Länge 1 auf, [Nummer][m][n]
     * @return Eigenwerte
     * @throws ArithmeticException wenn K nicht positiv definit ist oder das
     * QL-Verfahren nicht konvergiert
     */
    public static double[] getEigenValues(double[][] Kg, double[][] K, int number, int m, int n, double[][][] eigenvecs) {
        int nm = m * n;
        double[][] L = getCholesky(K, nm);
        double[][] A = getStandardForm(Kg, L);
        double[] diagonal = new double[nm];
        double[] offDiagonal = new double[nm];
        double[] factors = tridiagonalize(A, diagonal, offDiagonal);
        double[][] V = solveTridiagonal(diagonal, offDiagonal);

        Integer[] order = new Integer[nm];
        Arrays.setAll(order, i -> i);
        Arrays.sort(order, Comparator.comparingDouble(i -> -Math.abs(diagonal[i])));

        // Kleinere Werte sind Rundungsfehler von null, ihr Vorzeichen ist Zufall
        double zero = nm > 0 ? nm * EPS * Math.abs(diagonal[order[0]]) : 0.0;

        double[] eigenvalues = new double[number];
        for (int i = 0; i < number; i++) {
            checkInterrupted();
            // Bei null ist der Eigenwert immer -unendlich, auch bei -0
            double value = diagonal[order[i]];
            eigenvalues[i] = Math.abs(value) <= zero ? Double.NEGATIVE_INFINITY : -1.0 / value;

            double[] x = V[order[i]];
            for (int k = 1; k < nm; k++) {
                if (factors[k] != 0.0) {
                    subtract(x, dot(A[k], x, k) / factors[k], A[k], k);
                }
            }
            // Das Vorzeichen ist frei: Der größte Anteil soll positiv sein
            int largest = 0;
            for (int k = 1; k < nm; k++) {
                if (Math.abs(x[k]) > Math.abs(x[largest])) {
                    largest = k;
                }
            }
            double sign = x[largest] < 0.0 ? -1.0 : 1.0;
            solveTransposed(L, x);
            scale(x, sign / Math.sqrt(dot(x, x)));
            for (int mm = 0; mm < m; mm++) {
                System.arraycopy(x, mm * n, eigenvecs[i][mm], 0, n);
            }
        }
        return eigenvalues;
    }

    /** Untere Hälfte von inv(L)*Kg*inv(L^t). */
    private static double[][] getStandardForm(double[][] Kg, double[][] L) {
        int nm = L.length;
        double[][] A = new double[nm][];
        for (int i = 0; i < nm; i++) {
            checkInterrupted();
            A[i] = Arrays.copyOf(Kg[i], nm);
            for (int k = 0; k < i; k++) {
                subtract(A[i], L[i][k], A[k], nm);
            }
            scale(A[i], 1.0 / L[i][i]);
        }
        for (int i = 0; i < nm; i++) {
            for (int j = 0; j <= i; j++) {
                A[i][j] = (A[i][j] - dot(A[i], L[j], j)) / L[j][j];
                if (!Double.isFinite(A[i][j])) {
                    throw new ArithmeticException(getMessage("MatrixTools.notFinite"));
                }
            }
        }
        return A;
    }

    /**
     * Bringt eine symmetrische Matrix mit Householder-Spiegelungen
     * E - u*u^t/h auf Tridiagonalform.
     *
     * @param A symmetrische Matrix, nur die untere Hälfte wird verwendet;
     * danach steht in Zeile i links der Hauptdiagonalen der Vektor u
     * @param diagonal nimmt die Hauptdiagonale auf
     * @param offDiagonal nimmt die Nebendiagonale auf, Element i verbindet i und i+1
     * @return h zu jeder Zeile, 0 ohne Spiegelung
     */
    private static double[] tridiagonalize(double[][] A, double[] diagonal, double[] offDiagonal) {
        int nm = A.length;
        double[] factors = new double[nm];
        double[] p = new double[nm];
        for (int i = nm - 1; i > 0; i--) {
            checkInterrupted();
            double[] u = A[i];
            diagonal[i] = u[i];
            double sum = 0.0;
            for (int k = 0; k < i - 1; k++) {
                sum += Math.abs(u[k]);
            }
            if (sum == 0.0) {
                offDiagonal[i - 1] = u[i - 1];
                continue;
            }
            // Bezogen auf die Größe der Zeile, sonst könnten die Quadrate unterlaufen
            sum += Math.abs(u[i - 1]);
            for (int k = 0; k < i; k++) {
                u[k] /= sum;
            }
            double h = dot(u, u, i);
            double g = u[i - 1] > 0.0 ? -Math.sqrt(h) : Math.sqrt(h);
            offDiagonal[i - 1] = sum * g;
            h -= u[i - 1] * g;
            u[i - 1] -= g;
            factors[i] = h;

            // p = A*u/h, aus der unteren Hälfte
            Arrays.fill(p, 0, i, 0.0);
            for (int j = 0; j < i; j++) {
                double[] row = A[j];
                p[j] += dot(row, u, j) + row[j] * u[j];
                subtract(p, -u[j], row, j);
            }
            for (int j = 0; j < i; j++) {
                p[j] /= h;
            }
            subtract(p, dot(u, p, i) / (2.0 * h), u, i);
            for (int j = 0; j < i; j++) {
                double[] row = A[j];
                double uj = u[j];
                double pj = p[j];
                for (int k = 0; k <= j; k++) {
                    row[k] -= uj * p[k] + pj * u[k];
                }
            }
        }
        diagonal[0] = A[0][0];
        return factors;
    }

    /**
     * Eigenwerte und Eigenvektoren einer symmetrischen Tridiagonalmatrix mit
     * dem impliziten QL-Verfahren.
     *
     * @param d Hauptdiagonale, danach die Eigenwerte
     * @param e Nebendiagonale, wird überschrieben
     * @return die Eigenvektoren als Zeilen
     */
    private static double[][] solveTridiagonal(double[] d, double[] e) {
        int nm = d.length;
        double[][] V = new double[nm][nm];
        for (int i = 0; i < nm; i++) {
            V[i][i] = 1.0;
        }
        long rotations = 0;
        double size = 0.0;
        for (int l = 0; l < nm; l++) {
            size = Math.max(size, Math.abs(d[l]) + Math.abs(e[l]));
            for (int step = 0;; step++) {
                int end = l;
                while (end < nm - 1 && !(Math.abs(e[end]) <= EPS * size)) {
                    end++;
                }
                if (end == l) {
                    break;
                }
                if (step >= MAX_QL_STEPS) {
                    throw new ArithmeticException(getMessage("MatrixTools.noConvergence", rotations));
                }
                checkInterrupted();

                // Verschiebung nach Wilkinson
                double g = (d[l + 1] - d[l]) / (2.0 * e[l]);
                g = d[end] - d[l] + e[l] / (g + Math.copySign(Math.hypot(g, 1.0), g));
                double s = 1.0;
                double c = 1.0;
                double p = 0.0;
                int i = end - 1;
                for (; i >= l; i--) {
                    double f = s * e[i];
                    double b = c * e[i];
                    double r = Math.hypot(f, g);
                    e[i + 1] = r;
                    if (r == 0.0) {
                        // Die Matrix zerfällt schon hier
                        d[i + 1] -= p;
                        e[end] = 0.0;
                        break;
                    }
                    s = f / r;
                    c = g / r;
                    g = d[i + 1] - p;
                    r = (d[i] - g) * s + 2.0 * c * b;
                    p = s * r;
                    d[i + 1] = g + p;
                    g = c * r - b;
                    rotate(V[i], V[i + 1], c, s);
                    rotations++;
                }
                if (i < l) {
                    d[l] -= p;
                    e[l] = g;
                    e[end] = 0.0;
                }
            }
        }
        return V;
    }

    private static void rotate(double[] a, double[] b, double c, double s) {
        for (int k = 0; k < a.length; k++) {
            double h = b[k];
            b[k] = s * a[k] + c * h;
            a[k] = c * a[k] - s * h;
        }
    }

    /** Löst L^t*y = x, die Lösung steht danach in x. */
    private static void solveTransposed(double[][] L, double[] x) {
        for (int i = x.length - 1; i >= 0; i--) {
            x[i] /= L[i][i];
            subtract(x, x[i], L[i], i);
        }
    }

    private static void checkInterrupted() {
        if (Thread.currentThread().isInterrupted()) {
            throw new CancellationException();
        }
    }

    /**
     * Berechnung Matrix mal Vektor (Ab).
     *
     * @param A eingabewerte der Matrix A
     * @param b eingabewerte des Vektors
     * @return {@link double} array mit berechneten hygrokoeffizienten
     */
    public static double[] MatVecMult(double[][] A, double[] b) {
        double[] rs = new double[A.length];

        for (int ii = 0; ii < A.length; ii++) {
            rs[ii] = 0.0;
            for (int jj = 0; jj < A[0].length; jj++) {
                rs[ii] += A[ii][jj] * b[jj];
            }
        }

        return rs;
    }

    /**
     * Berechnung Matrix mal Matrix (AB).
     *
     * @param A eingabewerte der Matrix A
     * @param B eingabewerte der Matrix B
     * @return multiplizierte Matrix
     */
    public static double[][] MatMult(double[][] A, double[][] B) {
        // Initialisierung der Ergebnismatrix
        // Achtung: An dieser Stelle wäre in anderen Programmiersprachen ein Nullsetzen
        // der Matrixeinträge notwendig. Java macht dies intern automatrisch.
        double[][] rs = new double[A.length][B[0].length];

        // Führe Matrixmultiplikation aus
        for (int ii = 0; ii < A.length; ii++) {
            for (int jj = 0; jj < B[0].length; jj++) {
                for (int kk = 0; kk < A[0].length; kk++) {
                    rs[ii][jj] += A[ii][kk] * B[kk][jj];
                }
            }
        }

        return rs;
    }

    /**
     * Berechnung der Transponierten Matrix transp(A).
     *
     * @param A eingabewerte der Matrix A
     * @return transponierte Matrix
     */
    public static double[][] MatTransp(double[][] A) {
        double[][] rs = new double[A[0].length][A.length];

        for (int ii = 0; ii < rs.length; ii++) {
            for (int jj = 0; jj < rs[0].length; jj++) {
                rs[ii][jj] = A[jj][ii];
            }
        }

        return rs;
    }

    /**
     * interne hilfmethode welche jedes array value mit einem faktor
     * multipliziert.
     *
     * @param vektor array mit {@link double} Werten welche einzeln mit dem
     * Faktor multipliziert werden.
     * @param scalar Faktor fuer Multiplikation
     * @return array mit multpilizierten werten
     */
    public static double[] multiply(double[] vektor, double scalar) {
        double[] rs = new double[vektor.length];

        for (int i = 0; i < vektor.length; i++) {
            rs[i] = vektor[i] * scalar;
        }

        return rs;
    }

    /**
     * interne hilfsmethode zu addieren von arrays
     *
     * @param a array 1 (summand)
     * @param b array 2 (summand)
     * @return array array 1 + array 2
     */
    public static double[] add(double[] a, double[] b) {
        double[] rs = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            rs[i] = a[i] + b[i];
        }
        return rs;
    }

    public static void writeMatrix(double[][] mat) {
        for (double[] mat1 : mat) {
            for (int jj = 0; jj < mat[0].length; jj++) {
                System.out.print("" + mat1[jj] + "; ");
            }
            System.out.println("");
        }
    }

    /**
     * Liefert einen Verlauf der A-Matrix bei rotierendem Koordinatensystem.Das
     * Koordinatensystem wird zwischen 0° und 360° um den Winkel
     * <code>deltaAngle</code> gedreht. Der Winkel <code>deltaAngle</code> wird
     * in ° übergeben. Das zurückgegeben Array ist wiefolgt aufgebaut.<br>
     * 1. Index : Die entsprechende A-Matrixkomponente. Diese sollte über die
     * statischen Variaben <code>A11</code>, <code>A12</code>, <code>A22</code>,
     * <code>A66</code> angesprochen werden<br>
     * 2. Index : Nummer des Winkels. Diese berechnet sich aus
     * i*<code>deltaAngle</code> + &alpha;, wobei &alpha; der Winkel der Lage
     * ist.
     *
     * @param mat
     * @param deltaAngle Winkeldifferenz, um die gedreht wird.
     * @return A-Matrixkomponenten für alle Winkel
     */
    public static double[][] getMatrixComponentsOverAngle(double[][] mat, double deltaAngle) {

        int number = (int) (360 / deltaAngle);

        double[][] distribution = new double[5][number];
        double angle, c, c2, c3, c4, s, s2, s3, s4;
        double temp = Math.PI / 180.0;

        double a11 = mat[0][0];
        double a12 = mat[0][1];
        double a16 = mat[0][2];
        double a22 = mat[1][1];
        double a26 = mat[1][2];
        double a66 = mat[2][2];

        for (int i = 0; i < number; i++) {

            angle = deltaAngle * i;

            c = Math.cos(angle * temp);
            c2 = c * c;
            c3 = c2 * c;
            c4 = c3 * c;

            s = Math.sin(angle * temp);
            s2 = s * s;
            s3 = s2 * s;
            s4 = s3 * s;

            distribution[0][i] = deltaAngle * i;
            // A_11
            distribution[1][i] = c4 * a11 + 2 * c2 * s2 * a12 - 4 * c3 * s * a16 + s4 * a22 - 4 * s3 * c * a26 + 4 * c2 * s2 * a66;
            // A_12
            distribution[2][i] = c2 * s2 * a11 + (c4 + s4) * a12 + 2 * (s * c3 - c * s3) * a16 + c2 * s2 * a22 + 2 * (c * s3 - s * c3) * a26 - 4 * c2 * s2 * a66;
            // A_22
            distribution[3][i] = s4 * a11 + 2 * c2 * s2 * a12 + 4 * s3 * c * a16 + c4 * a22 + 4 * c3 * s * a26 + 4 * c2 * s2 * a66;
            // A_66
            distribution[4][i] = c2 * s2 * a11 - 2 * c2 * s2 * a12 + 2 * (s * c3 - c * s3) * a16 + c2 * s2 * a22 - 2 * (c3 * s - s3 * c) * a26 + (c2 - s2) * (c2 - s2) * a66;
        }
        return distribution;
    }
}
