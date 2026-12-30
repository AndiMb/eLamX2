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
package de.elamx.clt.pressurevessel;

import java.util.Arrays;
import org.openide.util.NbBundle;

/**
 * Klassische Beullasten des gelenkig gelagerten Kreiszylinders nach der Schalentheorie von Sanders.
 * <p>
 * Je Umfangswellenzahl n sind die Verschiebungen Reihen über die Länge: u aus cos(m&pi;x/L), v und w aus sin(m&pi;x/L), jeweils
 * komplex mit e<sup>in&theta;</sup>. Damit gehen auch die Kopplungen 16 und 26 ein, die Beulen schräg zur Achse laufen lassen.
 * Bei unausgeglichenen Laminaten senken sie die Beullast deutlich; ohne sie zerfällt die Aufgabe in einzelne Wellenpaare.
 */
final class TubeBuckling {

    enum Load {
        AXIAL,
        /** Außendruck auf den Mantel */
        LATERAL,
        /** Außendruck auch auf die Deckel */
        HYDROSTATIC,
        /** Schubfluss Nxy &gt; 0 */
        TORSION_POSITIVE,
        TORSION_NEGATIVE
    }

    /**
     * @param load Beullast in N/mm, bei Außendruck in MPa
     * @param axial Halbwellen über die Länge, bei gekoppelten Beulformen der größte Anteil
     * @param circumferential Wellen über den Umfang
     */
    record Mode(double load, int axial, int circumferential) {
    }

    /** Glieder der Reihe über die Länge */
    private static final int TERMS = 40;
    /** So viele, wenn sich kleine Beulen als maßgebend herausstellen */
    private static final int FINE_TERMS = 80;

    private final double[][] abd;
    private final double r;
    private final double length;
    private final int terms;
    /** 3 je Glied, dazu das konstante Glied von u: Die Ränder können sich frei verwölben, ohne es wäre das Rohr zu steif */
    private final int size;

    /** @param abd bezogen auf die Mitte der Wand, z nach außen */
    TubeBuckling(double[][] abd, double r, double length) {
        this(abd, r, length, TERMS);
    }

    private TubeBuckling(double[][] abd, double r, double length, int terms) {
        this.abd = abd;
        this.r = r;
        this.length = length;
        this.terms = terms;
        size = 3 * terms + 1;
    }

    /** Beullast mit allen Kopplungen. */
    Mode critical(Load load) {
        // Kleine Beulen hängen nicht von der Länge ab. Ein kürzeres Rohr zeigt sie mit wenigen Gliedern,
        // große Beulen und das Knicken zeigt die ganze Länge.
        double a22 = abd[1][1] - abd[0][1] * abd[0][1] / abd[0][0];
        double local = Math.PI * Math.sqrt(Math.sqrt(abd[3][3] * r * r / a22));
        int waves = (int) Math.max(8.0, Math.ceil(1.3 * Math.PI * r / local));
        Mode mode = critical(load, length, waves, null);
        double shorter = 20.0 * local;
        if (length <= shorter) {
            return mode;
        }
        Mode small = critical(load, shorter, waves, mode);
        if (small == mode) {
            return mode;
        }
        // Mit Kopplungen schwankt die Beullast mit der Länge, das kurze Rohr allein kann einige Prozent zu weich sein.
        // Deshalb zählt für die gefundene Wellenzahl das ganze Rohr mit mehr Gliedern oder ein möglichst langes Stück.
        TubeBuckling fine = new TubeBuckling(abd, r, length, FINE_TERMS);
        double l = Math.min(length, 2.0 * shorter);
        for (int n = Math.max(small.circumferential() - 1, getFirstWave(load)); n <= small.circumferential() + 1; n++) {
            mode = fine.getMode(load, l, n, mode);
        }
        return mode;
    }

    private static int getFirstWave(Load load) {
        return load == Load.LATERAL || load == Load.HYDROSTATIC ? 2 : 0;
    }

    private Mode critical(Load load, double l, int waves, Mode best) {
        Mode start = best;
        // Halbe Wellen am Umfang sind nie kürzer als die Wand dick ist
        int limit = Math.max(waves, (int) (Math.PI * r / Math.sqrt(12.0 * abd[3][3] / abd[0][0])));
        // Bei vielen Wellen ändert sich die Beullast von einer zur nächsten kaum: erst grob suchen, dann um das Minimum
        for (int n = getFirstWave(load); n <= waves; n += 1 + n / 40) {
            Mode next = getMode(load, l, n, best);
            if (next != best && n + n / 40 >= waves) {
                waves = Math.min(waves + Math.max(4, waves / 2), limit);
            }
            best = next;
        }
        if (best == null) {
            throw new ArithmeticException(NbBundle.getMessage(TubeBuckling.class, "Tube.noBuckling"));
        }
        if (best != start) {
            for (int step = best.circumferential() / 40; step > 0; step /= 2) {
                int n = best.circumferential();
                best = getMode(load, l, n - step, best);
                best = getMode(load, l, n + step, best);
            }
        }
        return best;
    }

    /** @return Beulform mit n Wellen, wenn ihre Last kleiner ist als die der bisher kleinsten, sonst diese */
    private Mode getMode(Load load, double l, int n, Mode best) {
        double[][] k = stiffness(l, n);
        double[][] g = geometric(load, l, n);
        if (best != null && isStable(k, g, best.load())) {
            return best;
        }
        double low = 0.0;
        double high = best == null ? getStart(load) : best.load();
        while (best == null && isStable(k, g, high)) {
            low = high;
            high *= 4.0;
            if (!Double.isFinite(high)) {
                return null;
            }
        }
        while (high - low > 1.0E-9 * high) {
            double middle = 0.5 * (low + high);
            if (isStable(k, g, middle)) {
                low = middle;
            } else {
                high = middle;
            }
        }
        if (low == 0.0) {
            throw new ArithmeticException(NbBundle.getMessage(TubeBuckling.class, "Tube.noBuckling"));
        }
        int half = getAxialWaves(k, g, low);
        return new Mode(low, l == length ? half : (int) Math.round(half * length / l), n);
    }

    private double getStart(Load load) {
        double n = 0.01 * Math.sqrt(abd[3][3] * abd[1][1]) / r;
        return load == Load.LATERAL || load == Load.HYDROSTATIC ? n / r : n;
    }

    private double[] getStrains(int part, double a, double b) {
        // Anteile der Dehnungen über sin (0…) und cos (6…) aus u, v, w; v ist um eine Viertelwelle versetzt angesetzt
        return switch (part) {
            case 0 -> new double[]{-a, 0.0, 0.0};
            case 1 -> new double[]{0.0, -b, 1.0 / r};
            case 3 -> new double[]{0.0, 0.0, a * a};
            case 4 -> new double[]{0.0, -b / r, b * b};
            case 6 + 2 -> new double[]{b, a, 0.0};
            case 6 + 5 -> new double[]{-b / (2.0 * r), 1.5 * a / r, -2.0 * a * b};
            default -> new double[3];
        };
    }

    /** @return sᵀ·ABD·t für die Anteile über sin (0) oder cos (6) */
    private double[][] multiply(double[][] s, double[][] t) {
        double[][] result = new double[3][3];
        for (int i = 0; i < 6; i++) {
            for (int j = 0; j < 6; j++) {
                for (int p = 0; p < 3; p++) {
                    for (int q = 0; q < 3; q++) {
                        result[p][q] += s[i][p] * abd[i][j] * t[j][q];
                    }
                }
            }
        }
        return result;
    }

    private double[][] getStrains(boolean cos, double a, double b) {
        double[][] result = new double[6][];
        for (int i = 0; i < 6; i++) {
            result[i] = getStrains(cos ? 6 + i : i, a, b);
        }
        return result;
    }

    /** @return (1/L)·∫ sin(m&pi;x/L)·cos(k&pi;x/L) dx */
    private static double mixed(int m, int k) {
        return (m + k) % 2 == 0 ? 0.0 : 2.0 * m / (Math.PI * ((double) m * m - (double) k * k));
    }

    private double[][] stiffness(double l, int n) {
        double b = n / r;
        double[][][] sin = new double[terms + 1][][];
        double[][][] cos = new double[terms + 1][][];
        for (int m = 1; m <= terms; m++) {
            sin[m] = getStrains(false, m * Math.PI / l, b);
            cos[m] = getStrains(true, m * Math.PI / l, b);
        }
        double[][] k = new double[size][size];
        for (int m = 1; m <= terms; m++) {
            double[][] ss = multiply(sin[m], sin[m]);
            double[][] cc = multiply(cos[m], cos[m]);
            put(k, m, m, 0.5, ss, 0.5, cc);
            for (int j = m + 1; j <= terms; j += 2) {
                // Gerade Glieder sind um eine Viertelwelle gedreht, dadurch bleibt alles reell
                double sign = m % 2 == 1 ? -1.0 : 1.0;
                double[][] sc = multiply(sin[m], cos[j]);
                double[][] cs = multiply(cos[m], sin[j]);
                put(k, m, j, sign * mixed(m, j), sc, -sign * mixed(j, m), cs);
            }
        }
        int last = size - 1;
        double[][] constant = getStrains(true, 0.0, b);
        // Ohne Wellen am Umfang ist es eine reine Verschiebung
        k[last][last] = n == 0 ? k[0][0] : multiply(constant, constant)[0][0];
        for (int m = 1; m <= terms; m += 2) {
            double[][] cs = multiply(constant, sin[m]);
            for (int q = 0; q < 3; q++) {
                k[last][3 * (m - 1) + q] = -mixed(m, 0) * cs[0][q];
                k[3 * (m - 1) + q][last] = k[last][3 * (m - 1) + q];
            }
        }
        return k;
    }

    /** Trägt den Block (m, j) und sein Spiegelbild ein. */
    private static void put(double[][] matrix, int m, int j, double f1, double[][] b1, double f2, double[][] b2) {
        for (int p = 0; p < 3; p++) {
            for (int q = 0; q < 3; q++) {
                double value = f1 * b1[p][q] + f2 * b2[p][q];
                matrix[3 * (m - 1) + p][3 * (j - 1) + q] = value;
                matrix[3 * (j - 1) + q][3 * (m - 1) + p] = value;
            }
        }
    }

    private double[][] geometric(Load load, double l, int n) {
        double b = n / r;
        double[][] g = new double[size][size];
        for (int m = 1; m <= terms; m++) {
            double a = m * Math.PI / l;
            if (load == Load.TORSION_POSITIVE || load == Load.TORSION_NEGATIVE) {
                for (int j = m + 1; j <= terms; j += 2) {
                    double sign = (load == Load.TORSION_POSITIVE ? -1.0 : 1.0) * (m % 2 == 1 ? -1.0 : 1.0);
                    put(g, m, j, sign * mixed(j, m), getRotations(a, b), -sign * mixed(m, j), transpose(getRotations(j * Math.PI / l, b)));
                }
            } else {
                double[] diagonal = getGeometric(load, a, n);
                for (int p = 0; p < 3; p++) {
                    g[3 * (m - 1) + p][3 * (m - 1) + p] = 0.5 * diagonal[p];
                }
            }
        }
        return g;
    }

    /** Arbeit des Schubflusses an v,x·(v,y + w/r) + w,x·(w,y − v/r). Ohne die Glieder mit 1/r gälte sie nicht für wenige Wellen am Umfang. */
    private double[][] getRotations(double a, double b) {
        return new double[][]{{0.0, 0.0, 0.0}, {0.0, a * b, -a / r}, {0.0, -a / r, a * b}};
    }

    private static double[][] transpose(double[][] m) {
        double[][] t = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                t[i][j] = m[j][i];
            }
        }
        return t;
    }

    private double[] getGeometric(Load load, double a, int n) {
        double[] g = new double[3];
        if (load == Load.AXIAL) {
            g[1] = a * a;
            g[2] = a * a;
        } else {
            double cap = load == Load.HYDROSTATIC ? 0.5 * r * a * a : 0.0;
            g[1] = cap;
            g[2] = cap + ((double) n * n - 1.0) / r;
        }
        return g;
    }

    /** @return ob K − load·G positiv definit ist, also noch keine Beulform erreicht ist */
    private static boolean isStable(double[][] k, double[][] g, double load) {
        return decompose(k, g, load) != null;
    }

    private static double[][] decompose(double[][] k, double[][] g, double load) {
        int size = k.length;
        double[][] c = new double[size][];
        for (int i = 0; i < size; i++) {
            double[] row = new double[i + 1];
            for (int j = 0; j <= i; j++) {
                double sum = k[i][j] - load * g[i][j];
                double[] other = j == i ? row : c[j];
                for (int p = 0; p < j; p++) {
                    sum -= row[p] * other[p];
                }
                if (j < i) {
                    row[j] = sum / other[j];
                } else if (sum > 0.0) {
                    row[i] = Math.sqrt(sum);
                } else {
                    return null;
                }
            }
            c[i] = row;
        }
        return c;
    }

    /** Inverse Iteration knapp unter der Beullast; zurück kommt das größte Glied der Durchbiegung. */
    private int getAxialWaves(double[][] k, double[][] g, double load) {
        double[][] c = decompose(k, g, load * (1.0 - 1.0E-6));
        if (c == null) {
            return 1;
        }
        int size = k.length;
        double[] x = new double[size];
        Arrays.fill(x, 1.0);
        for (int step = 0; step < 4; step++) {
            double norm = 0.0;
            for (int i = 0; i < size; i++) {
                double sum = x[i];
                for (int j = 0; j < i; j++) {
                    sum -= c[i][j] * x[j];
                }
                x[i] = sum / c[i][i];
            }
            for (int i = size - 1; i >= 0; i--) {
                double sum = x[i];
                for (int j = i + 1; j < size; j++) {
                    sum -= c[j][i] * x[j];
                }
                x[i] = sum / c[i][i];
                norm = Math.max(norm, Math.abs(x[i]));
            }
            for (int i = 0; i < size; i++) {
                x[i] /= norm;
            }
        }
        int waves = 1;
        for (int m = 2; m <= terms; m++) {
            if (Math.abs(x[3 * m - 1]) > Math.abs(x[3 * waves - 1])) {
                waves = m;
            }
        }
        return waves;
    }

    /** Beullast eines einzelnen Wellenpaares ohne die Kopplungen 16 und 26, nur zum Vergleich. Nicht für Schub. */
    Mode uncoupled(Load load) {
        int maxM = 60;
        int maxN = 30;
        int first = load == Load.AXIAL ? 0 : 2;
        Mode best = getUncoupled(load, 1, first, null);
        for (int m = 1; m <= maxM; m += 1 + m / 40) {
            for (int n = first; n <= maxN; n += 1 + n / 40) {
                best = getUncoupled(load, m, n, best);
                // Liegt das Minimum am Rand, weitersuchen
                if (best.circumferential() >= maxN && maxN < 100000) {
                    maxN *= 2;
                }
            }
            if (best.axial() >= maxM && maxM < 100000) {
                maxM *= 2;
            }
        }
        for (int step = Math.max(best.axial(), best.circumferential()) / 40; step > 0; step /= 2) {
            for (int m = -step; m <= step; m += step) {
                for (int n = -step; n <= step; n += step) {
                    best = getUncoupled(load, Math.max(1, best.axial() + m), Math.max(first, best.circumferential() + n), best);
                }
            }
        }
        return best;
    }

    private Mode getUncoupled(Load load, int m, int n, Mode best) {
        double a = m * Math.PI / length;
        double b = n / r;
        double[][] k = add(multiply(getStrains(false, a, b), getStrains(false, a, b)), multiply(getStrains(true, a, b), getStrains(true, a, b)));
        double value = getSmallest(k, getGeometric(load, a, n));
        return best == null || value < best.load() ? new Mode(value, m, n) : best;
    }

    private static double[][] add(double[][] a, double[][] b) {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                a[i][j] += b[i][j];
            }
        }
        return a;
    }

    /** Kleinster Eigenwert von K − &lambda;·diag(0, g1, g2) nach Elimination von u. */
    private static double getSmallest(double[][] k, double[] g) {
        double k11 = k[1][1] - k[1][0] * k[0][1] / k[0][0];
        double k12 = k[1][2] - k[1][0] * k[0][2] / k[0][0];
        double k22 = k[2][2] - k[2][0] * k[0][2] / k[0][0];
        double det = k11 * k22 - k12 * k12;
        // 1/λ ist der größte Eigenwert von K⁻¹·G
        double trace = (k22 * g[1] + k11 * g[2]) / det;
        double product = g[1] * g[2] / det;
        return 2.0 / (trace + Math.sqrt(Math.max(0.0, trace * trace - 4.0 * product)));
    }
}
