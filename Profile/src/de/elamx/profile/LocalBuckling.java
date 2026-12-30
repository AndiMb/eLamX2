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
package de.elamx.profile;

import de.elamx.clt.CLT_Laminate;

/**
 * Beullast einer langen Wand unter Druck längs. Die Kopplung von Biegung und Drillung (D16, D26) ist erfasst: Bei Laminaten mit
 * schrägen Lagen läge die übliche Formel ohne sie um einige Prozent auf der unsicheren Seite.
 */
final class LocalBuckling {

    /** Damit steht das Ergebnis auf sechs Stellen. Eine Sinusreihe bräuchte wegen D16 und D26 weit über hundert Glieder. */
    private static final int TERMS = 8;
    /** Integrale der Ansatzfunktionen über -1 bis 1: Funktionen und ihre Ableitungen */
    private static final double[][] FIRST = new double[TERMS][TERMS];
    private static final double[][] SECOND = new double[TERMS][TERMS];
    private static final double[][] VALUE_FIRST = new double[TERMS][TERMS];
    private static final double[][] SECOND_FIRST = new double[TERMS][TERMS];

    static {
        // (1 - x^2) x^j, orthonormiert; damit bleibt es ein gewöhnliches Eigenwertproblem, und gerade und ungerade Funktionen bleiben getrennt
        double[][] basis = new double[TERMS][];
        for (int j = 0; j < TERMS; j++) {
            double[] f = new double[TERMS + 2];
            f[j] = 1.0;
            f[j + 2] = -1.0;
            // Zweimal, damit Rundungsfehler verschwinden
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < j; i++) {
                    double part = integrate(f, basis[i]);
                    for (int n = 0; n < f.length; n++) {
                        f[n] -= part * basis[i][n];
                    }
                }
            }
            double norm = Math.sqrt(integrate(f, f));
            for (int n = 0; n < f.length; n++) {
                f[n] /= norm;
            }
            basis[j] = f;
        }
        for (int i = 0; i < TERMS; i++) {
            double[] first = differentiate(basis[i]);
            double[] second = differentiate(first);
            for (int j = 0; j < TERMS; j++) {
                double[] other = differentiate(basis[j]);
                FIRST[i][j] = integrate(first, other);
                SECOND[i][j] = integrate(second, differentiate(other));
                VALUE_FIRST[i][j] = integrate(basis[i], other);
                SECOND_FIRST[i][j] = integrate(second, other);
            }
        }
    }

    private static double integrate(double[] f, double[] g) {
        double sum = 0.0;
        for (int i = 0; i < f.length; i++) {
            for (int j = i % 2; j < g.length; j += 2) {
                sum += 2.0 * f[i] * g[j] / (i + j + 1);
            }
        }
        return sum;
    }

    private static double[] differentiate(double[] f) {
        double[] derivative = new double[f.length];
        for (int i = 1; i < f.length; i++) {
            derivative[i - 1] = i * f[i];
        }
        return derivative;
    }

    private LocalBuckling() {
    }

    /** Beide Längsränder gelenkig gelagert, ohne D16 und D26 */
    static double getBothEdgesOrthotropic(double[][] d, double b) {
        return 2.0 * Math.PI * Math.PI / (b * b) * (Math.sqrt(d[0][0] * d[1][1]) + d[0][1] + 2.0 * d[2][2]);
    }

    /** Ein Rand gelenkig, einer frei, Enden gelenkig, ohne D16 und D26 */
    static double getOneEdgeOrthotropic(double[][] d, double b, double length) {
        return 12.0 * d[2][2] / (b * b) + Math.PI * Math.PI * d[0][0] / (length * length);
    }

    /**
     * Ein Rand gelenkig, einer frei. Am freien Rand gibt es kein Quermoment, daher gelten die Nachgiebigkeiten; das Ergebnis liegt
     * auf der sicheren Seite.
     */
    static double getOneEdge(CLT_Laminate laminate, double b, double length) {
        double[][] compliance = laminate.getInvABDMatrix();
        return 12.0 / (compliance[5][5] * b * b) + Math.PI * Math.PI / (compliance[3][3] * length * length);
    }

    /** Beide Längsränder gelenkig, unendlich lang: Ritz-Ansatz mit Polynomen quer und schräg laufenden Wellen längs */
    static double getBothEdges(double[][] d, double b) {
        double center = Math.log(Math.PI / b * Math.pow(d[1][1] / d[0][0], 0.25));
        double step = 0.05;
        int best = 0;
        double min = Double.POSITIVE_INFINITY;
        for (int i = -24; i <= 24; i++) {
            double load = getLoad(d, b, Math.exp(center + i * step));
            if (load < min) {
                min = load;
                best = i;
            }
        }
        // Goldener Schnitt um den besten Wert
        double low = center + (best - 1) * step;
        double high = center + (best + 1) * step;
        double ratio = (Math.sqrt(5.0) - 1.0) / 2.0;
        double x1 = high - ratio * (high - low);
        double x2 = low + ratio * (high - low);
        double f1 = getLoad(d, b, Math.exp(x1));
        double f2 = getLoad(d, b, Math.exp(x2));
        for (int i = 0; i < 30; i++) {
            if (f1 < f2) {
                high = x2;
                x2 = x1;
                f2 = f1;
                x1 = high - ratio * (high - low);
                f1 = getLoad(d, b, Math.exp(x1));
            } else {
                low = x1;
                x1 = x2;
                f1 = f2;
                x2 = low + ratio * (high - low);
                f2 = getLoad(d, b, Math.exp(x2));
            }
        }
        return Math.min(min, Math.min(f1, f2));
    }

    /** Kleinste Last für Wellen mit der Wellenzahl k. */
    private static double getLoad(double[][] d, double b, double k) {
        double[][] matrix = new double[TERMS][TERMS];
        double k2 = k * k;
        double s = 2.0 / b;
        double s2 = s * s;
        for (int i = 0; i < TERMS; i++) {
            for (int j = 0; j < TERMS; j++) {
                if ((i + j) % 2 == 0) {
                    matrix[i][j] = 2.0 * (d[0][1] + 2.0 * d[2][2]) * s2 * FIRST[i][j] + d[1][1] * s2 * s2 / k2 * SECOND[i][j] + (i == j ? d[0][0] * k2 : 0.0);
                } else {
                    // Mit einer Viertelwelle Versatz für die ungeraden Funktionen wird die hermitesche Matrix reell
                    int even = i % 2 == 0 ? i : j;
                    int odd = i % 2 == 0 ? j : i;
                    matrix[i][j] = 4.0 * d[0][2] * k * s * VALUE_FIRST[even][odd]
                            - 2.0 * d[1][2] * s2 * s / k * (SECOND_FIRST[even][odd] - SECOND_FIRST[odd][even]);
                }
            }
        }
        return getSmallestEigenvalue(matrix);
    }

    /** Jacobi-Verfahren für eine symmetrische Matrix. */
    private static double getSmallestEigenvalue(double[][] a) {
        int n = a.length;
        for (int sweep = 0; sweep < 50; sweep++) {
            double off = 0.0;
            double diagonal = 0.0;
            for (int p = 0; p < n; p++) {
                diagonal += a[p][p] * a[p][p];
                for (int q = p + 1; q < n; q++) {
                    off += a[p][q] * a[p][q];
                }
            }
            if (!(off > 1.0E-28 * diagonal)) {
                break;
            }
            for (int p = 0; p < n; p++) {
                for (int q = p + 1; q < n; q++) {
                    if (a[p][q] == 0.0) {
                        continue;
                    }
                    double theta = (a[q][q] - a[p][p]) / (2.0 * a[p][q]);
                    double t = (theta >= 0.0 ? 1.0 : -1.0) / (Math.abs(theta) + Math.sqrt(theta * theta + 1.0));
                    double c = 1.0 / Math.sqrt(t * t + 1.0);
                    double s = t * c;
                    for (int i = 0; i < n; i++) {
                        double x = a[i][p];
                        double y = a[i][q];
                        a[i][p] = c * x - s * y;
                        a[i][q] = s * x + c * y;
                    }
                    for (int i = 0; i < n; i++) {
                        double x = a[p][i];
                        double y = a[q][i];
                        a[p][i] = c * x - s * y;
                        a[q][i] = s * x + c * y;
                    }
                }
            }
        }
        double min = Double.POSITIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            min = Math.min(min, a[i][i]);
        }
        return min;
    }
}
