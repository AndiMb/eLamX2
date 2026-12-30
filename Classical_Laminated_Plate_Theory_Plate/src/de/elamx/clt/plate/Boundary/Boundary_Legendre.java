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
import java.util.Arrays;
import java.util.List;
import java.util.stream.DoubleStream;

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
 * Santana (CILAMCE 2016) rechnen mit solchen Polynomen.
 * <p>
 * An Steifen springen Moment und Querkraft der Platte, an manchen Ecken werden
 * die Momente unendlich. Dort ergänzen örtliche Funktionen die Polynome, siehe
 * {@link #addNodes} und {@link #addEdges}.
 * <p>
 * Die Reihenfolge aller Funktionen hängt nicht von ihrer Anzahl ab: Der Ansatz
 * mit m + 1 Termen enthält den mit m Termen. Deshalb kann ein Eigenwert mit
 * mehr Termen nie steigen, und die Arbeit der Last kann nie sinken.
 * <p>
 * Polynome und Integrale werden mit den Rekursionsformeln und der
 * Gauß-Quadratur bestimmt. Das ist im Gegensatz zu den Koeffizienten der
 * Polynome auch bei vielen Termen in doppelter Genauigkeit stabil.
 */
public class Boundary_Legendre extends Boundary {

    /** Wert für {@code edgeStart}, mit dem es keine Funktionen an den Rändern gibt. */
    public static final int NO_EDGES = Integer.MAX_VALUE;

    private static final int FREE = 0;
    private static final int SIMPLE = 1;
    private static final int CLAMPED = 2;

    // Lagerung bei x = 0 und x = a zu SS, CC, CF, FF, SC, SF
    private static final int[][] ENDS = {{SIMPLE, SIMPLE}, {CLAMPED, CLAMPED}, {CLAMPED, FREE}, {FREE, FREE}, {SIMPLE, CLAMPED}, {SIMPLE, FREE}};

    /** So viele Polynome kommen vor den Funktionen an den Steifen und Einzellasten. */
    private static final int NODE_START = 6;

    /** Breiten der Funktionen an den Rändern, bezogen auf die Länge. */
    private static final double[] EDGE_SIZES = {0.02, 0.004};

    private static final double TOLERANCE = 1.0E-9;

    /** Anteil einer Funktion zwischen den Stellen low und high, örtliche Koordinate von -1 bis 1. */
    private record Piece(double low, double high, double[] cubic, int degree, double factor) {

        /** Der an der Mitte gespiegelte Anteil. */
        Piece mirror(double sign) {
            double[] c = {sign * cubic[0], -sign * cubic[1], sign * cubic[2], -sign * cubic[3]};
            return new Piece(1.0 - high, 1.0 - low, c, degree, degree % 2 == 0 ? sign * factor : -sign * factor);
        }

        /** Außerhalb der Platte laufen die Funktionen am Rand weiter. */
        boolean contains(double s) {
            return (s > low || low == 0.0) && (s <= high || high == 1.0);
        }
    }

    private static final double[] NO_CUBIC = new double[4];

    /** Örtliche Funktion, die nach der angegebenen Zahl von Polynomen an der Reihe ist. */
    private record Local(int polynomials, Piece[] pieces, int parity) {
    }

    private final int[] ends;
    private final boolean symmetric;
    private final List<Local> locals = new ArrayList<>();
    private final int polynomials;
    private final Piece[][] functions; // erst alle Polynome, dann die örtlichen Funktionen
    private final double[][] coefficients; // Ansatzfunktionen aus functions, null: unverändert
    private final int[] parities;

    /**
     * @param length Länge
     * @param m Anzahl der Funktionen
     * @param boundaryCondition Randbedingung wie in {@link de.elamx.clt.plate.Input#getBcx}
     * @param nodes Stellen im Inneren, an denen die zweite und dritte Ableitung
     * springen dürfen, bezogen auf die Länge, die wichtigsten zuerst.
     * Gespiegelte Stellen kommen zusammen an die Reihe
     * @param edgeStart Anzahl der Polynome, nach der die Funktionen an den
     * Rändern kommen, oder {@link #NO_EDGES}
     */
    public Boundary_Legendre(double length, int m, int boundaryCondition, double[] nodes, int edgeStart) {
        super(length);
        ends = boundaryCondition >= 0 && boundaryCondition < ENDS.length ? ENDS[boundaryCondition] : ENDS[0];
        double[] sorted = nodes.clone();
        Arrays.sort(sorted);
        boolean mirrored = ends[0] == ends[1];
        for (int i = 0; i < sorted.length; i++) {
            mirrored &= Math.abs(sorted[i] + sorted[sorted.length - 1 - i] - 1.0) < TOLERANCE;
        }
        symmetric = mirrored;
        addNodes(nodes, sorted);
        if (edgeStart != NO_EDGES) {
            for (int i = 0; i < EDGE_SIZES.length; i++) {
                addEdges(EDGE_SIZES[i], edgeStart + 2 * i);
            }
        }

        List<Piece[]> list = new ArrayList<>();
        List<Integer> parity = new ArrayList<>();
        int used = 0;
        int number = 0;
        while (number + used < m) {
            if (used < locals.size() && locals.get(used).polynomials() <= number) {
                used++;
            } else {
                addPolynomial(list, parity, number++);
            }
        }
        polynomials = number;
        // Die örtlichen Funktionen koppeln mit fast allen, am Ende stören sie den Gleichungslöser am wenigsten
        for (Local local : locals.subList(0, used)) {
            list.add(local.pieces());
            parity.add(local.parity());
        }
        functions = list.toArray(new Piece[0][]);
        coefficients = new double[m][];
        parities = parity.stream().mapToInt(p -> symmetric ? p : 0).toArray();
        integrate();
    }

    /** Polynome mit steigendem Grad, bei gleichen Enden gerade und ungerade im Wechsel. */
    private void addPolynomial(List<Piece[]> list, List<Integer> parity, int number) {
        double[][] cubics = switch (3 * ends[0] + ends[1]) {
            case 3 * SIMPLE + SIMPLE -> new double[][]{{1, 0, -1, 0}, {0, 1, 0, -1}};
            case 3 * CLAMPED + CLAMPED -> new double[][]{};
            case 3 * CLAMPED + FREE -> new double[][]{{1, 2, 1, 0}, {2, 3, 0, -1}};
            case 3 * FREE + FREE -> new double[][]{{1, 0, 0, 0}, {0, 1, 0, 0}, {-1.0 / 3.0, 0, 1, 0}, {0, -0.6, 0, 1}};
            case 3 * SIMPLE + CLAMPED -> new double[][]{{1, -1, -1, 1}};
            default -> new double[][]{{1, 1, 0, 0}, {1, 2, 1, 0}, {-2, -3, 0, 1}};
        };
        if (number < cubics.length) {
            list.add(new Piece[]{new Piece(0.0, 1.0, cubics[number], 0, 0.0)});
        } else {
            int degree = 2 + number - cubics.length;
            // Das Integral über das Quadrat der zweiten Ableitung ist 1
            list.add(new Piece[]{new Piece(0.0, 1.0, NO_CUBIC, degree, Math.sqrt(degree + 0.5) * Math.pow(0.5, 1.5))});
        }
        parity.add(number % 2 == 0 ? 1 : -1);
    }

    /**
     * Je Stelle die beiden Hermite-Polynome mit der Verschiebung 1 und mit der
     * Neigung 1, die bis zu den Nachbarstellen reichen. Zusammen mit den
     * Polynomen darf die zweite und dritte Ableitung dort beliebig springen. Eine
     * Steife kann so mitbeulen. Nach jedem weiteren Polynom kommt eine davon.
     */
    private void addNodes(double[] nodes, double[] sorted) {
        double[] limits = new double[sorted.length + 2];
        System.arraycopy(sorted, 0, limits, 1, sorted.length);
        limits[limits.length - 1] = 1.0;
        boolean[] done = new boolean[nodes.length];
        for (int i = 0; i < nodes.length; i++) {
            if (done[i]) {
                continue;
            }
            int opposite = -1;
            for (int k = i + 1; k < nodes.length; k++) {
                if (!done[k] && Math.abs(nodes[i] + nodes[k] - 1.0) < TOLERANCE) {
                    opposite = k;
                    done[k] = true;
                }
            }
            for (int kind = 0; kind < 2; kind++) {
                int start = NODE_START + locals.size();
                List<Piece> pieces = getNode(limits, 1 + Arrays.binarySearch(sorted, nodes[i]), kind);
                if (opposite < 0) {
                    locals.add(new Local(start, pieces.toArray(new Piece[0]), kind == 0 ? 1 : -1));
                } else {
                    addPair(start, 1, pieces, symmetric ? mirror(pieces, 1.0) : scale(getNode(limits, 1 + Arrays.binarySearch(sorted, nodes[opposite]), kind), kind == 0 ? 1.0 : -1.0));
                }
            }
        }
    }

    private static List<Piece> getNode(double[] limits, int node, int kind) {
        double before = 0.5 * (limits[node] - limits[node - 1]);
        double after = 0.5 * (limits[node + 1] - limits[node]);
        return List.of(new Piece(limits[node - 1], limits[node], kind == 0 ? new double[]{0.5, 0.75, 0.0, -0.25} : new double[]{-0.25 * before, -0.25 * before, 0.25 * before, 0.25 * before}, 0, 0.0),
                new Piece(limits[node], limits[node + 1], getFalling(kind, after), 0, 0.0));
    }

    /**
     * Hermite-Polynome für Verschiebung und Neigung am Rand, soweit sie dort
     * frei sind, die nur bis zum Abstand size reichen. In Ecken, in denen die
     * Momente unendlich werden, konvergieren Polynome allein nur langsam.
     */
    private void addEdges(double size, int start) {
        for (int kind = Math.min(ends[0], ends[1]); kind < 2; kind++) {
            List<Piece> pieces = List.of(new Piece(0.0, size, getFalling(kind, 0.5 * size), 0, 0.0));
            if (ends[0] == ends[1]) {
                addPair(start, 0, pieces, mirror(pieces, 1.0));
                continue;
            }
            if (kind >= ends[0]) {
                locals.add(new Local(start, pieces.toArray(new Piece[0]), 0));
            }
            if (kind >= ends[1]) {
                locals.add(new Local(start, mirror(pieces, 1.0).toArray(new Piece[0]), 0));
            }
        }
    }

    /** Verschiebung 1 (kind = 0) oder Neigung 1 (kind = 1) am linken Ende, am rechten beide null. */
    private static double[] getFalling(int kind, double h) {
        return kind == 0 ? new double[]{0.5, -0.75, 0.0, 0.25} : new double[]{0.25 * h, -0.25 * h, -0.25 * h, 0.25 * h};
    }

    /**
     * Zwei Funktionen an gespiegelten Stellen als Summe und Differenz. So
     * bekommen eine Platte und ihr Spiegelbild denselben Ansatz, auch wenn die
     * Terme nur für die Summe reichen.
     *
     * @param step Polynome zwischen den beiden
     */
    private void addPair(int start, int step, List<Piece> pieces, List<Piece> opposite) {
        for (int sign = 1; sign >= -1; sign -= 2) {
            List<Piece> both = new ArrayList<>(pieces);
            both.addAll(scale(opposite, sign));
            locals.add(new Local(sign > 0 ? start : start + step, both.toArray(new Piece[0]), sign));
        }
    }

    private static List<Piece> mirror(List<Piece> pieces, double sign) {
        return pieces.stream().map(p -> p.mirror(sign)).toList();
    }

    private static List<Piece> scale(List<Piece> pieces, double factor) {
        return pieces.stream().map(p -> new Piece(p.low(), p.high(), Arrays.stream(p.cubic()).map(c -> factor * c).toArray(), p.degree(), factor * p.factor())).toList();
    }

    /** Stellen, zwischen denen alle Funktionen Polynome sind. */
    private double[] getLimits() {
        double[] all = Arrays.stream(functions).flatMap(Arrays::stream).flatMapToDouble(p -> DoubleStream.of(p.low(), p.high())).sorted().toArray();
        List<Double> limits = new ArrayList<>();
        for (double limit : all) {
            // Gespiegelte Stellen unterscheiden sich durch Rundung
            if (limits.isEmpty() || limit - limits.getLast() > TOLERANCE) {
                limits.add(limit);
            }
        }
        return limits.stream().mapToDouble(d -> d).toArray();
    }

    private void integrate() {
        int m = functions.length;
        double[] limits = getLimits();
        double[][] rule = getGaussRule(m + 6);
        int points = rule[0].length;
        double[] weights = new double[points * (limits.length - 1)];
        double[][][] f = new double[3][m][weights.length];
        for (int section = 0; section < limits.length - 1; section++) {
            double h = 0.5 * (limits[section + 1] - limits[section]);
            double middle = 0.5 * (limits[section + 1] + limits[section]);
            for (int q = 0; q < points; q++) {
                int point = section * points + q;
                weights[point] = rule[1][q] * h;
                double s = middle + h * rule[0][q];
                double[] legendre = getLegendre(2.0 * s - 1.0, m + 4);
                for (int i = 0; i < m; i++) {
                    for (int d = 0; d < 3; d++) {
                        f[d][i][point] = evaluate(functions[i], s, legendre, d);
                    }
                }
            }
        }
        orthogonalize(f, weights);

        IX_ = new double[m];
        IXX_ = new double[m][m];
        IXdX_ = new double[m][m];
        IXdX2_ = new double[m][m];
        IdXdX_ = new double[m][m];
        IdXdX2_ = new double[m][m];
        IdX2dX2_ = new double[m][m];
        for (int i = 0; i < m; i++) {
            double[][] g = new double[3][weights.length];
            for (int d = 0; d < 3; d++) {
                for (int q = 0; q < weights.length; q++) {
                    g[d][q] = weights[q] * f[d][i][q];
                }
            }
            IX_[i] = Arrays.stream(g[0]).sum();
            for (int p = 0; p < m; p++) {
                // Gerade mal ungerade ergibt null
                int product = parities[i] * parities[p];
                if (product >= 0) {
                    IXdX2_[i][p] = dot(g[0], f[2][p]);
                    if (p <= i) {
                        IXX_[i][p] = dot(g[0], f[0][p]);
                        IdXdX_[i][p] = dot(g[1], f[1][p]);
                        IdX2dX2_[i][p] = dot(g[2], f[2][p]);
                    }
                }
                if (product <= 0) {
                    IXdX_[i][p] = dot(g[0], f[1][p]);
                    IdXdX2_[i][p] = dot(g[1], f[2][p]);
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
     * Zieht von den örtlichen Funktionen die Anteile der Funktionen davor ab, so
     * dass die Integrale über das Produkt der zweiten Ableitungen verschwinden.
     * Dargestellt werden dieselben Verformungen, aber ohne fast gleiche
     * Funktionen, etwa an zwei Steifen dicht nebeneinander. Die Polynome haben
     * diese Eigenschaft schon.
     */
    private void orthogonalize(double[][][] f, double[] weights) {
        int m = functions.length;
        double[] norms = new double[m];
        for (int i = 0; i < m; i++) {
            if (i >= polynomials) {
                coefficients[i] = new double[m];
                coefficients[i][i] = 1.0;
                // Zweimal wegen der Rundung
                for (int pass = 0; pass < 2; pass++) {
                    for (int p = 0; p < i; p++) {
                        if (norms[p] > 0.0 && parities[i] * parities[p] >= 0) {
                            add(f, i, p, -product(f[2][i], f[2][p], weights) / norms[p]);
                        }
                    }
                }
                add(f, i, i, 1.0 / Math.sqrt(product(f[2][i], f[2][i], weights)) - 1.0);
            }
            norms[i] = product(f[2][i], f[2][i], weights);
        }
    }

    /** Addiert zur Funktion i das Vielfache der Funktion p. */
    private void add(double[][][] f, int i, int p, double factor) {
        for (double[][] values : f) {
            for (int q = 0; q < values[i].length; q++) {
                values[i][q] += factor * values[p][q];
            }
        }
        if (coefficients[p] == null) {
            coefficients[i][p] += factor;
        } else {
            for (int k = 0; k <= p; k++) {
                coefficients[i][k] += factor * coefficients[p][k];
            }
        }
    }

    private static double product(double[] a, double[] b, double[] weights) {
        double sum = 0.0;
        for (int q = 0; q < weights.length; q++) {
            sum += weights[q] * a[q] * b[q];
        }
        return sum;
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

    /**
     * Ableitung der Ordnung 0 bis 3 an der Stelle s (0 bis 1).
     *
     * @param legendre Legendre-Polynome an der Stelle 2s - 1
     */
    private static double evaluate(Piece[] function, double s, double[] legendre, int derivative) {
        double sum = 0.0;
        for (Piece piece : function) {
            if (piece.contains(s)) {
                double h = 0.5 * (piece.high() - piece.low());
                double value = evaluate(piece, (s - piece.low()) / h - 1.0, legendre, derivative);
                for (int d = 0; d < derivative; d++) {
                    value /= h;
                }
                sum += value;
            }
        }
        return sum;
    }

    private static double evaluate(Piece piece, double x, double[] p, int derivative) {
        double[] c = piece.cubic();
        int k = piece.degree();
        if (k == 0) {
            return switch (derivative) {
                case 0 -> c[0] + x * (c[1] + x * (c[2] + x * c[3]));
                case 1 -> c[1] + x * (2.0 * c[2] + x * 3.0 * c[3]);
                case 2 -> 2.0 * c[2] + 6.0 * c[3] * x;
                default -> 6.0 * c[3];
            };
        }
        return piece.factor() * switch (derivative) {
            case 0 -> p[k + 2] / ((2 * k + 1) * (2 * k + 3)) - 2.0 * p[k] / ((2 * k - 1) * (2 * k + 3)) + p[k - 2] / ((2 * k + 1) * (2 * k - 1));
            case 1 -> (p[k + 1] - p[k - 1]) / (2 * k + 1);
            case 2 -> p[k];
            default -> getDerivative(p, k);
        };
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
        double[] legendre = getLegendre(2.0 * s - 1.0, functions.length + 4);
        double value = 0.0;
        if (coefficients[i] == null) {
            value = evaluate(functions[i], s, legendre, derivative);
        } else {
            for (int k = 0; k <= i; k++) {
                if (coefficients[i][k] != 0.0) {
                    value += coefficients[i][k] * evaluate(functions[k], s, legendre, derivative);
                }
            }
        }
        for (int d = 0; d < derivative; d++) {
            value /= a_;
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

    /** An einem Sprung gilt der Wert links davon. */
    @Override
    public double wdx2(int i, double x) {
        return evaluate(i, x, 2);
    }

    /** An einem Sprung gilt der Wert links davon. */
    @Override
    public double wdx3(int i, double x) {
        return evaluate(i, x, 3);
    }

    @Override
    public double IX(int i, double x2, double x1) {
        double[] limits = getLimits();
        double[][] rule = getGaussRule(functions.length + 4);
        double sum = 0.0;
        for (int section = 0; section < limits.length - 1; section++) {
            // Außerhalb der Platte laufen die Funktionen am Rand weiter
            double low = section == 0 ? x1 : Math.max(x1, limits[section] * a_);
            double high = section == limits.length - 2 ? x2 : Math.min(x2, limits[section + 1] * a_);
            if (high > low) {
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
