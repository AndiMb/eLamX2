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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Polynomansatz für den Ritzansatz: Die zweiten Ableitungen der meisten
 * Funktionen sind Legendre-Polynome P_k (k &ge; 2),
 * <pre>
 * f = P_(k+2)/((2k+1)(2k+3)) - 2 P_k/((2k-1)(2k+3)) + P_(k-2)/((2k+1)(2k-1)),
 * </pre>
 * so dass f und f' an beiden Enden verschwinden. Dazu kommen kubische
 * Funktionen, die nur die Bedingungen für Verschiebung und Neigung am Rand
 * erfüllen. Die Bedingungen für Momente und Querkräfte ergeben sich aus dem
 * Minimum der Energie. Bei den Balken-Eigenformen stehen sie dagegen fest und
 * passen nicht zu Platten mit D16 oder D26. Yshii, Lucena Neto, Monteiro und
 * Santana (CILAMCE 2016) rechnen mit solchen Polynomen auf einem Abschnitt.
 * <p>
 * An Steifen springen Moment und Querkraft der Platte. Der Bereich lässt sich
 * deshalb in Abschnitte teilen. An den Grenzen sind Verschiebung und Neigung
 * stetig (Hermite-Polynome), höhere Ableitungen dürfen springen.
 * <p>
 * Polynome und Integrale werden mit den Rekursionsformeln und der
 * Gauß-Quadratur bestimmt. Das ist im Gegensatz zu den Koeffizienten der
 * Polynome auch bei vielen Termen in doppelter Genauigkeit stabil.
 */
public class Boundary_Legendre extends Boundary {

    private static final int FREE = 0;
    private static final int SIMPLE = 1;
    private static final int CLAMPED = 2;

    // Lagerung bei x = 0 und x = a zu SS, CC, CF, FF, SC, SF
    private static final int[][] ENDS = {{SIMPLE, SIMPLE}, {CLAMPED, CLAMPED}, {CLAMPED, FREE}, {FREE, FREE}, {SIMPLE, CLAMPED}, {SIMPLE, FREE}};

    private static final double SYMMETRY_TOLERANCE = 1.0E-9;

    /** Anteil einer Funktion in einem Abschnitt, Koordinate x von -1 bis 1. */
    private record Piece(int section, double[] cubic, int degree, double factor) {

        /** Der an der Mitte gespiegelte Anteil. */
        Piece mirror(int sections, double sign) {
            double[] c = {sign * cubic[0], -sign * cubic[1], sign * cubic[2], -sign * cubic[3]};
            return new Piece(sections - 1 - section, c, degree, degree % 2 == 0 ? sign * factor : -sign * factor);
        }
    }

    private static final double[] NO_CUBIC = new double[4];

    private final double[] limits; // Grenzen der Abschnitte, 0 bis 1
    private final Piece[][] functions;
    private final int[] parities;

    /**
     * @param length Länge
     * @param m Anzahl der Funktionen
     * @param boundaryCondition Randbedingung wie in {@link de.elamx.clt.plate.Input#getBcx}
     * @param interior Grenzen der Abschnitte im Inneren, aufsteigend und bezogen
     * auf die Länge
     * @param edgeSections der erste und der letzte Abschnitt sind schmal und
     * bekommen keine Polynome höheren Grades
     * @throws IllegalArgumentException wenn die Funktionen für die Abschnitte
     * nicht reichen, siehe {@link #getMinTerms}
     */
    public Boundary_Legendre(double length, int m, int boundaryCondition, double[] interior, boolean edgeSections) {
        super(length);
        int[] ends = boundaryCondition >= 0 && boundaryCondition < ENDS.length ? ENDS[boundaryCondition] : ENDS[0];
        int sections = interior.length + 1;
        if (sections > 1 && m < getNodeTerms(boundaryCondition, sections)) {
            throw new IllegalArgumentException(m + " < " + getNodeTerms(boundaryCondition, sections));
        }
        limits = new double[sections + 1];
        System.arraycopy(interior, 0, limits, 1, interior.length);
        limits[sections] = 1.0;
        boolean symmetric = ends[0] == ends[1];
        for (int i = 0; i <= sections; i++) {
            symmetric &= Math.abs(limits[i] + limits[sections - i] - 1.0) < SYMMETRY_TOLERANCE;
        }
        if (symmetric) {
            for (int i = 0; 2 * i <= sections; i++) {
                limits[i] = 0.5 * (limits[i] + 1.0 - limits[sections - i]);
                limits[sections - i] = 1.0 - limits[i];
            }
        }

        List<Piece[]> list = new ArrayList<>();
        List<Integer> parity = new ArrayList<>();
        if (sections == 1) {
            addCubics(list, parity, ends);
        } else {
            addNodes(list, parity, ends, symmetric);
        }
        int nodes = list.size();
        addBubbles(list, parity, m, symmetric, edgeSections);
        // Gerade und ungerade Funktionen kommen paarweise, eine kann zu viel sein
        list = list.subList(0, m);
        parity = parity.subList(0, m);
        if (sections > 1) {
            // Funktionen an den Grenzen koppeln mit fast allen, am Ende stören sie den Gleichungslöser am wenigsten
            Collections.rotate(list, -nodes);
            Collections.rotate(parity, -nodes);
        }
        functions = list.toArray(new Piece[0][]);
        parities = new int[m];
        for (int i = 0; i < m; i++) {
            parities[i] = parity.get(i);
        }
        integrate();
    }

    /** Terme, die für die Übergänge zwischen den Abschnitten und an den Rändern nötig sind. */
    private static int getNodeTerms(int boundaryCondition, int sections) {
        int[] ends = ENDS[boundaryCondition >= 0 && boundaryCondition < ENDS.length ? boundaryCondition : 0];
        return 2 * (sections + 1) - ends[0] - ends[1];
    }

    /**
     * Anzahl der Terme, ab der sich die Abschnitte lohnen: Zu den Funktionen an
     * den Grenzen kommt mindestens eine je Abschnitt.
     */
    public static int getMinTerms(int boundaryCondition, int sections) {
        return getNodeTerms(boundaryCondition, sections) + sections;
    }

    /** Ein Abschnitt: Polynome bis zum dritten Grad, gerade und ungerade im Wechsel. */
    private void addCubics(List<Piece[]> list, List<Integer> parity, int[] ends) {
        double[][] cubics = switch (3 * ends[0] + ends[1]) {
            case 3 * SIMPLE + SIMPLE -> new double[][]{{1, 0, -1, 0}, {0, 1, 0, -1}};
            case 3 * CLAMPED + CLAMPED -> new double[][]{};
            case 3 * CLAMPED + FREE -> new double[][]{{1, 2, 1, 0}, {2, 3, 0, -1}};
            case 3 * FREE + FREE -> new double[][]{{1, 0, 0, 0}, {0, 1, 0, 0}, {-1.0 / 3.0, 0, 1, 0}, {0, -0.6, 0, 1}};
            case 3 * SIMPLE + CLAMPED -> new double[][]{{1, -1, -1, 1}};
            default -> new double[][]{{1, 1, 0, 0}, {1, 2, 1, 0}, {1, 3, 3, 1}};
        };
        for (int i = 0; i < cubics.length; i++) {
            list.add(new Piece[]{new Piece(0, cubics[i], 0, 0.0)});
            parity.add(ends[0] != ends[1] ? 0 : i % 2 == 0 ? 1 : -1);
        }
    }

    /** Mehrere Abschnitte: Verschiebung und Neigung an jeder Grenze, soweit sie frei sind. */
    private void addNodes(List<Piece[]> list, List<Integer> parity, int[] ends, boolean symmetric) {
        int sections = limits.length - 1;
        for (int node = 0; node <= (symmetric ? sections / 2 : sections); node++) {
            int fixed = node == 0 ? ends[0] : node == sections ? ends[1] : FREE;
            for (int kind = fixed; kind < 2; kind++) {
                List<Piece> pieces = new ArrayList<>();
                if (node > 0) {
                    double h = 0.5 * (limits[node] - limits[node - 1]);
                    pieces.add(new Piece(node - 1, kind == 0 ? new double[]{0.5, 0.75, 0.0, -0.25} : new double[]{-0.25 * h, -0.25 * h, 0.25 * h, 0.25 * h}, 0, 0.0));
                }
                if (node < sections) {
                    double h = 0.5 * (limits[node + 1] - limits[node]);
                    pieces.add(new Piece(node, kind == 0 ? new double[]{0.5, -0.75, 0.0, 0.25} : new double[]{0.25 * h, -0.25 * h, -0.25 * h, 0.25 * h}, 0, 0.0));
                }
                add(list, parity, pieces, symmetric, 2 * node == sections, kind == 0 ? 1 : -1);
            }
        }
    }

    /** Ergänzt Funktionen bis zur Anzahl m, die längsten Abschnitte bekommen die meisten. */
    private void addBubbles(List<Piece[]> list, List<Integer> parity, int m, boolean symmetric, boolean edgeSections) {
        int sections = limits.length - 1;
        int first = edgeSections ? 1 : 0;
        int last = symmetric ? (sections - 1) / 2 : sections - 1 - first;
        int[] count = new int[sections];
        while (list.size() < m) {
            int section = first;
            for (int i = first + 1; i <= last; i++) {
                if ((limits[i + 1] - limits[i]) / (count[i] + 1) > (limits[section + 1] - limits[section]) / (count[section] + 1) * (1.0 + SYMMETRY_TOLERANCE)) {
                    section = i;
                }
            }
            int degree = 2 + count[section]++;
            // Das Integral über das Quadrat der zweiten Ableitung ist 1
            double factor = Math.sqrt(degree + 0.5) * Math.pow(0.5 * (limits[section + 1] - limits[section]), 1.5);
            add(list, parity, List.of(new Piece(section, NO_CUBIC, degree, factor)), symmetric, 2 * section == sections - 1, degree % 2 == 0 ? 1 : -1);
        }
    }

    /** Bei symmetrischen Abschnitten entstehen aus einer Funktion und ihrem Spiegelbild eine gerade und eine ungerade. */
    private void add(List<Piece[]> list, List<Integer> parity, List<Piece> pieces, boolean symmetric, boolean centered, int ownParity) {
        if (!symmetric || centered) {
            list.add(pieces.toArray(new Piece[0]));
            parity.add(symmetric ? ownParity : 0);
            return;
        }
        for (int sign = 1; sign >= -1; sign -= 2) {
            List<Piece> both = new ArrayList<>(pieces);
            for (Piece piece : pieces) {
                both.add(piece.mirror(limits.length - 1, sign));
            }
            list.add(both.toArray(new Piece[0]));
            parity.add(sign);
        }
    }

    private void integrate() {
        int m = functions.length;
        int maxDegree = 3;
        for (Piece[] function : functions) {
            for (Piece piece : function) {
                maxDegree = Math.max(maxDegree, piece.degree() + 2);
            }
        }
        IX_ = new double[m];
        IXX_ = new double[m][m];
        IXdX_ = new double[m][m];
        IXdX2_ = new double[m][m];
        IdXdX_ = new double[m][m];
        IdXdX2_ = new double[m][m];
        IdX2dX2_ = new double[m][m];
        double[][] rule = getGaussRule(maxDegree + 1);
        int points = rule[0].length;
        double[][] legendre = new double[points][];
        for (int q = 0; q < points; q++) {
            legendre[q] = getLegendre(rule[0][q], maxDegree);
        }
        int[] active = new int[m];
        double[][][] f = new double[m][3][points];
        for (int section = 0; section < limits.length - 1; section++) {
            double h = 0.5 * (limits[section + 1] - limits[section]);
            int number = 0;
            for (int i = 0; i < m; i++) {
                boolean found = false;
                for (Piece piece : functions[i]) {
                    if (piece.section() == section) {
                        for (int d = 0; d < 3; d++) {
                            double scale = 1.0;
                            for (int r = 0; r < d; r++) {
                                scale /= h;
                            }
                            for (int q = 0; q < points; q++) {
                                double value = scale * evaluate(piece, rule[0][q], legendre[q], d);
                                f[number][d][q] = found ? f[number][d][q] + value : value;
                            }
                        }
                        found = true;
                    }
                }
                if (found) {
                    active[number++] = i;
                }
            }
            for (int q = 0; q < points; q++) {
                double weight = rule[1][q] * h;
                for (int s = 0; s < number; s++) {
                    IX_[active[s]] += weight * f[s][0][q];
                }
            }
            for (int s = 0; s < number; s++) {
                int i = active[s];
                double[] g0 = new double[points];
                double[] g1 = new double[points];
                double[] g2 = new double[points];
                for (int q = 0; q < points; q++) {
                    double weight = rule[1][q] * h;
                    g0[q] = weight * f[s][0][q];
                    g1[q] = weight * f[s][1][q];
                    g2[q] = weight * f[s][2][q];
                }
                for (int t = 0; t < number; t++) {
                    int p = active[t];
                    // Gerade mal ungerade ergibt null
                    int product = parities[i] * parities[p];
                    double[][] ft = f[t];
                    if (product >= 0) {
                        IXdX2_[i][p] += dot(g0, ft[2]);
                        if (t <= s) {
                            IXX_[i][p] += dot(g0, ft[0]);
                            IdXdX_[i][p] += dot(g1, ft[1]);
                            IdX2dX2_[i][p] += dot(g2, ft[2]);
                        }
                    }
                    if (product <= 0) {
                        IXdX_[i][p] += dot(g0, ft[1]);
                        IdXdX2_[i][p] += dot(g1, ft[2]);
                    }
                }
            }
        }
        removeRoundingErrors();
        for (int i = 0; i < m; i++) {
            for (int p = 0; p < i; p++) {
                IXX_[p][i] = IXX_[i][p];
                IdXdX_[p][i] = IdXdX_[i][p];
                IdX2dX2_[p][i] = IdX2dX2_[i][p];
            }
        }
    }

    /**
     * Die meisten Integrale sind null, weil die Legendre-Polynome orthogonal
     * sind. Mit echten Nullen spart der Gleichungslöser viele Schritte.
     */
    private void removeRoundingErrors() {
        int m = functions.length;
        double[][] norms = new double[3][m];
        for (int i = 0; i < m; i++) {
            norms[0][i] = Math.sqrt(IXX_[i][i]);
            norms[1][i] = Math.sqrt(IdXdX_[i][i]);
            norms[2][i] = Math.sqrt(IdX2dX2_[i][i]);
        }
        double[][][] matrices = {IXX_, IXdX_, IXdX2_, IdXdX_, IdXdX2_, IdX2dX2_};
        int[][] derivatives = {{0, 0}, {0, 1}, {0, 2}, {1, 1}, {1, 2}, {2, 2}};
        for (int k = 0; k < matrices.length; k++) {
            for (int i = 0; i < m; i++) {
                for (int p = 0; p < m; p++) {
                    if (Math.abs(matrices[k][i][p]) < 1.0E-14 * norms[derivatives[k][0]][i] * norms[derivatives[k][1]][p]) {
                        matrices[k][i][p] = 0.0;
                    }
                }
            }
        }
    }

    private static double dot(double[] a, double[] b) {
        double sum = 0.0;
        for (int i = 0; i < a.length; i++) {
            sum += a[i] * b[i];
        }
        return sum;
    }

    /** Stützstellen und Gewichte der Gauß-Quadratur von -1 bis 1, genau bis zum Grad 2n-1. */
    private static double[][] getGaussRule(int n) {
        double[][] rule = new double[2][n];
        for (int i = 0; i < n; i++) {
            double x = -Math.cos(Math.PI * (i + 0.75) / (n + 0.5));
            double derivative = 1.0;
            for (int step = 0; step < 100; step++) {
                double[] p = getLegendre(x, n);
                derivative = n * (x * p[n] - p[n - 1]) / (x * x - 1.0);
                double change = p[n] / derivative;
                x -= change;
                if (Math.abs(change) < 1.0E-15) {
                    break;
                }
            }
            rule[0][i] = x;
            rule[1][i] = 2.0 / ((1.0 - x * x) * derivative * derivative);
        }
        return rule;
    }

    /** P_0(x) bis P_degree(x). */
    private static double[] getLegendre(double x, int degree) {
        double[] p = new double[degree + 1];
        p[0] = 1.0;
        if (degree > 0) {
            p[1] = x;
        }
        for (int k = 1; k < degree; k++) {
            p[k + 1] = ((2 * k + 1) * x * p[k] - k * p[k - 1]) / (k + 1);
        }
        return p;
    }

    /** Ableitung der Ordnung 0 bis 3 nach x. */
    private static double evaluate(Piece piece, double x, double[] p, int derivative) {
        double[] c = piece.cubic();
        double value = switch (derivative) {
            case 0 -> c[0] + x * (c[1] + x * (c[2] + x * c[3]));
            case 1 -> c[1] + x * (2.0 * c[2] + x * 3.0 * c[3]);
            case 2 -> 2.0 * c[2] + 6.0 * c[3] * x;
            default -> 6.0 * c[3];
        };
        int k = piece.degree();
        if (k == 0) {
            return value;
        }
        double bubble = switch (derivative) {
            case 0 -> p[k + 2] / ((2 * k + 1) * (2 * k + 3)) - 2.0 * p[k] / ((2 * k - 1) * (2 * k + 3)) + p[k - 2] / ((2 * k + 1) * (2 * k - 1));
            case 1 -> (p[k + 1] - p[k - 1]) / (2 * k + 1);
            case 2 -> p[k];
            default -> getDerivative(p, k);
        };
        return value + piece.factor() * bubble;
    }

    /** P_k' = (2k-1) P_(k-1) + (2k-5) P_(k-3) + ... */
    private static double getDerivative(double[] p, int k) {
        double sum = 0.0;
        for (int j = k - 1; j >= 0; j -= 2) {
            sum += (2 * j + 1) * p[j];
        }
        return sum;
    }

    private double evaluate(int i, double x, int derivative) {
        double s = x / a_;
        int section = 0;
        while (section < limits.length - 2 && s > limits[section + 1]) {
            section++;
        }
        double h = 0.5 * (limits[section + 1] - limits[section]);
        double local = (s - limits[section]) / h - 1.0;
        double value = 0.0;
        for (Piece piece : functions[i]) {
            if (piece.section() == section) {
                value += evaluate(piece, local, getLegendre(local, piece.degree() + 2), derivative);
            }
        }
        for (int d = 0; d < derivative; d++) {
            value /= h * a_;
        }
        return value;
    }

    @Override
    public double wx(int i, double x) {
        return evaluate(i, x, 0);
    }

    @Override
    public double wdx(int i, double x) {
        return evaluate(i, x, 1);
    }

    /** An der Grenze zweier Abschnitte gilt der Wert des linken. */
    @Override
    public double wdx2(int i, double x) {
        return evaluate(i, x, 2);
    }

    /** An der Grenze zweier Abschnitte gilt der Wert des linken. */
    @Override
    public double wdx3(int i, double x) {
        return evaluate(i, x, 3);
    }

    @Override
    public double IX(int i, double x2, double x1) {
        double sum = 0.0;
        for (int section = 0; section < limits.length - 1; section++) {
            // Außerhalb der Platte laufen die Polynome des Randabschnitts weiter
            double low = section == 0 ? x1 : Math.max(x1, limits[section] * a_);
            double high = section == limits.length - 2 ? x2 : Math.min(x2, limits[section + 1] * a_);
            if (high > low) {
                double[][] rule = getGaussRule(functions.length + 4);
                for (int q = 0; q < rule[0].length; q++) {
                    sum += 0.5 * (high - low) * rule[1][q] * wx(i, 0.5 * (low + high) + 0.5 * (high - low) * rule[0][q]);
                }
            }
        }
        return sum;
    }

    @Override
    public int getParity(int i) {
        return parities[i];
    }

    @Override
    protected void initArrays() {
        // Alle Felder belegt der Konstruktor
    }
}
