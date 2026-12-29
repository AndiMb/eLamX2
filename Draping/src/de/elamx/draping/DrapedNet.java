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
package de.elamx.draping;

import java.util.Arrays;

/**
 * Ergebnis der Drapiersimulation: ein Netz aus Maschen auf der Oberfläche, am
 * Rand des Bauteils beschnitten. Unveränderlich.
 * <p>
 * <b>Winkel.</b> Der Scherwinkel ist beim Gewebe der ursprüngliche Winkel
 * zwischen Kette und Schuss minus dem jetzigen; er wird positiv, wo sich die
 * Fäden schließen. Bei UD ist er der Winkel, um den eine zur Faser senkrechte
 * Linie kippt, weil benachbarte Fasern aneinander entlang gleiten. Die
 * Abweichung einer Faserschar ist der Winkel von ihrer gewünschten zu ihrer
 * tatsächlichen Richtung, positiv um die äußere Normale. Gewünscht ist überall
 * derselbe Winkel gegen die Bezugsrichtung
 * ({@link Surface#getReferenceDirection}) wie am Startpunkt.
 */
public final class DrapedNet {

    /** Kleinster Anteil im Bauteil, ab dem eine Masche zu den größten Werten zählt */
    private static final double MIN_SHARE = 0.02;
    private static final double[] SQUARE = {0, 0, 1, 0, 1, 1, 0, 1};

    private final DrapingInput input;
    private final int ni;
    private final int nj;
    private final int i0;
    private final int j0;
    private final double[] nodes;
    private final double[] normals;
    private final boolean[] valid;
    /** Lage der Knoten im ebenen Zuschnitt */
    private final double[] pattern;
    /** Je Masche die Nummer des Knotens mit den kleinsten Indizes */
    private int[] cells;
    /** Nummer der Masche je Knoten oder -1 */
    private final int[] cellAt;
    private float[] shear;
    private float[] warp;
    private float[] weft;
    private double[] area;
    /** Beschnittene Maschen als Vieleck in den Koordinaten der Masche, sonst null */
    private double[][] outline;
    private double coveredArea;
    private double patternArea;

    DrapedNet(DrapingInput input, int ni, int nj, int i0, int j0, double[] nodes, double[] normals, boolean[] valid) {
        this.input = input;
        this.ni = ni;
        this.nj = nj;
        this.i0 = i0;
        this.j0 = j0;
        this.nodes = nodes;
        this.normals = normals;
        this.valid = valid;
        pattern = input.fabric() == Fabric.WOVEN ? wovenPattern() : fibrePattern();
        cellAt = new int[ni * nj];
        evaluate();
    }

    // ---- Zuschnitt --------------------------------------------------------

    private double[] wovenPattern() {
        double h = input.spacing();
        double c = Math.cos(Math.toRadians(input.weaveAngle())), s = Math.sin(Math.toRadians(input.weaveAngle()));
        double[] p = new double[2 * ni * nj];
        for (int i = 0; i < ni; i++) {
            for (int j = 0; j < nj; j++) {
                int n = i * nj + j;
                p[2 * n] = h * (i - i0 + (j - j0) * c);
                p[2 * n + 1] = h * (j - j0) * s;
            }
        }
        return p;
    }

    /** UD: Abstand der Fasern unverändert, in Faserrichtung zählt die Bogenlänge ab der mittleren Querlinie. */
    private double[] fibrePattern() {
        double[] p = new double[2 * ni * nj];
        for (int k = 0; k < Math.max(j0 + 1, nj - j0); k++) {
            for (int s = 1; s >= (k == 0 ? 1 : -1); s -= 2) {
                int j = j0 + s * k;
                if (j < 0 || j >= nj) {
                    continue;
                }
                for (int i = i0; i < ni; i++) {
                    layFibre(p, i, j, i > i0 && valid[(i - 1) * nj + j] ? i - 1 : -1, s, k, 1.0);
                }
                for (int i = i0 - 1; i >= 0; i--) {
                    layFibre(p, i, j, valid[(i + 1) * nj + j] ? i + 1 : -1, s, k, -1.0);
                }
            }
        }
        return p;
    }

    private void layFibre(double[] p, int i, int j, int from, int s, int k, double direction) {
        int n = i * nj + j;
        p[2 * n + 1] = input.spacing() * (j - j0);
        if (from >= 0) {
            p[2 * n] = p[2 * (from * nj + j)] + direction * distance(from * nj + j, n);
        } else {
            // Beginn einer Faser oder eines abgetrennten Stücks: bündig mit der Nachbarfaser
            p[2 * n] = i == i0 || k == 0 ? 0.0 : p[2 * (n - s)];
        }
    }

    private double distance(int a, int b) {
        double x = nodes[3 * a] - nodes[3 * b], y = nodes[3 * a + 1] - nodes[3 * b + 1], z = nodes[3 * a + 2] - nodes[3 * b + 2];
        return Math.sqrt(x * x + y * y + z * z);
    }

    // ---- Auswertung -------------------------------------------------------

    private void evaluate() {
        Surface surface = input.surface();
        double[] margin = new double[ni * nj];
        int count = 0;
        for (int n = 0; n < valid.length; n++) {
            if (valid[n]) {
                margin[n] = surface.getMargin(nodes[3 * n], nodes[3 * n + 1], nodes[3 * n + 2]);
                count++;
            }
        }
        cells = new int[count];
        shear = new float[count];
        warp = new float[count];
        weft = new float[count];
        area = new double[count];
        outline = new double[count][];
        Arrays.fill(cellAt, -1);
        count = 0;
        double[] d = new double[3], e = new double[3], normal = new double[3], reference = new double[3];
        boolean woven = input.fabric() == Fabric.WOVEN;
        for (int i = 0; i + 1 < ni; i++) {
            for (int j = 0; j + 1 < nj; j++) {
                int a = i * nj + j, b = a + nj, c = b + 1, f = a + 1;
                if (!valid[a] || !valid[b] || !valid[c] || !valid[f]
                        || !(Math.max(Math.max(margin[a], margin[b]), Math.max(margin[c], margin[f])) > 0.0)) {
                    continue;
                }
                double share = 1.0;
                if (Math.min(Math.min(margin[a], margin[b]), Math.min(margin[c], margin[f])) < 0.0) {
                    outline[count] = clip(margin[a], margin[b], margin[c], margin[f]);
                    share = getPolygonArea(outline[count]);
                    if (!(share > 1.0e-9)) {
                        outline[count] = null;
                        continue;
                    }
                }
                cells[count] = a;
                cellAt[a] = count;
                double cx = 0.0, cy = 0.0, cz = 0.0;
                for (int k = 0; k < 3; k++) {
                    // Diagonalen der Masche
                    d[k] = nodes[3 * c + k] - nodes[3 * a + k];
                    e[k] = nodes[3 * f + k] - nodes[3 * b + k];
                }
                cx = d[1] * e[2] - d[2] * e[1];
                cy = d[2] * e[0] - d[0] * e[2];
                cz = d[0] * e[1] - d[1] * e[0];
                area[count] = 0.5 * share * Math.sqrt(cx * cx + cy * cy + cz * cz);
                coveredArea += area[count];
                patternArea += share * getPatternCellArea(a, b, c, f);

                double x = 0.25 * (nodes[3 * a] + nodes[3 * b] + nodes[3 * c] + nodes[3 * f]);
                double y = 0.25 * (nodes[3 * a + 1] + nodes[3 * b + 1] + nodes[3 * c + 1] + nodes[3 * f + 1]);
                double z = 0.25 * (nodes[3 * a + 2] + nodes[3 * b + 2] + nodes[3 * c + 2] + nodes[3 * f + 2]);
                surface.value(x, y, z, normal);
                double l = Math.sqrt(normal[0] * normal[0] + normal[1] * normal[1] + normal[2] * normal[2]);
                normal[0] /= l;
                normal[1] /= l;
                normal[2] /= l;
                surface.getReference(x, y, z, reference);
                Surface.project(reference, normal);
                warp[count] = (float) wrap(angle(reference, normal, d, e, -1.0) - input.warpAngle());
                if (woven) {
                    double opening = 2.0 * Math.atan2(length(e), length(d));
                    shear[count] = (float) (input.weaveAngle() - Math.toDegrees(opening));
                    weft[count] = (float) wrap(angle(reference, normal, d, e, 1.0) - input.warpAngle() - input.weaveAngle());
                } else {
                    double slip = 0.5 * (pattern[2 * c] + pattern[2 * f] - pattern[2 * a] - pattern[2 * b]);
                    shear[count] = (float) Math.toDegrees(Math.atan(slip / input.spacing()));
                    weft[count] = Float.NaN;
                }
                count++;
            }
        }
        cells = Arrays.copyOf(cells, count);
        shear = Arrays.copyOf(shear, count);
        warp = Arrays.copyOf(warp, count);
        weft = Arrays.copyOf(weft, count);
        area = Arrays.copyOf(area, count);
        outline = Arrays.copyOf(outline, count);
    }

    private double getPatternCellArea(int a, int b, int c, int f) {
        return 0.5 * Math.abs((pattern[2 * c] - pattern[2 * a]) * (pattern[2 * f + 1] - pattern[2 * b + 1])
                - (pattern[2 * c + 1] - pattern[2 * a + 1]) * (pattern[2 * f] - pattern[2 * b]));
    }

    private static double length(double[] a) {
        return Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]);
    }

    /** @return Winkel von d + sign · e gegen die Bezugsrichtung in Grad; das sind die Richtungen von Kette (-1) und Schuss (1) */
    private static double angle(double[] reference, double[] n, double[] d, double[] e, double sign) {
        double x = d[0] + sign * e[0], y = d[1] + sign * e[1], z = d[2] + sign * e[2];
        double along = x * reference[0] + y * reference[1] + z * reference[2];
        double across = n[0] * (reference[1] * z - reference[2] * y) + n[1] * (reference[2] * x - reference[0] * z)
                + n[2] * (reference[0] * y - reference[1] * x);
        return Math.toDegrees(Math.atan2(across, along));
    }

    /** @return gleichwertiger Winkel einer Faser zwischen -90° (ausschließlich) und 90° */
    public static double wrap(double degrees) {
        double w = degrees - 180.0 * Math.rint(degrees / 180.0);
        return w <= -90.0 ? w + 180.0 : w;
    }

    /** Teil der Masche mit positivem Randabstand; dieser wird linear zwischen den Ecken angenommen. */
    private static double[] clip(double... m) {
        double[] p = new double[16];
        int n = 0;
        for (int k = 0; k < 4; k++) {
            int q = (k + 1) % 4;
            if (m[k] >= 0.0) {
                p[n++] = SQUARE[2 * k];
                p[n++] = SQUARE[2 * k + 1];
            }
            if (m[k] >= 0.0 != m[q] >= 0.0) {
                double t = m[k] / (m[k] - m[q]);
                p[n++] = SQUARE[2 * k] + t * (SQUARE[2 * q] - SQUARE[2 * k]);
                p[n++] = SQUARE[2 * k + 1] + t * (SQUARE[2 * q + 1] - SQUARE[2 * k + 1]);
            }
        }
        return Arrays.copyOf(p, n);
    }

    private static double getPolygonArea(double[] p) {
        double sum = 0.0;
        for (int k = 0; k < p.length; k += 2) {
            int q = (k + 2) % p.length;
            sum += p[k] * p[q + 1] - p[q] * p[k + 1];
        }
        return 0.5 * Math.abs(sum);
    }

    // ---- Maschen ----------------------------------------------------------

    public DrapingInput getInput() {
        return input;
    }

    /** @return Anzahl der Maschen, die ganz oder teilweise auf dem Bauteil liegen */
    public int getCellCount() {
        return cells.length;
    }

    /** @return Nummer der Masche, vom Startpunkt aus in Kettrichtung gezählt */
    public int getWarpIndex(int cell) {
        return cells[cell] / nj - i0;
    }

    public int getWeftIndex(int cell) {
        return cells[cell] % nj - j0;
    }

    /** @return Masche mit diesen Nummern oder -1 */
    public int getCell(int warpIndex, int weftIndex) {
        int i = warpIndex + i0, j = weftIndex + j0;
        return i < 0 || i >= ni || j < 0 || j >= nj ? -1 : cellAt[i * nj + j];
    }

    /** @return Scherwinkel in Grad */
    public double getShear(int cell) {
        return shear[cell];
    }

    /** @return Abweichung der Kett- oder UD-Fasern von der gewünschten Richtung in Grad */
    public double getWarpDeviation(int cell) {
        return warp[cell];
    }

    /** @return Abweichung der Schussfasern in Grad, bei UD {@code NaN} */
    public double getWeftDeviation(int cell) {
        return weft[cell];
    }

    /** @return Inhalt des Teils auf dem Bauteil in mm² */
    public double getArea(int cell) {
        return area[cell];
    }

    /**
     * Dicke im Verhältnis zur unverformten Lage. Das Garnvolumen bleibt gleich,
     * die Fläche der Masche ändert sich mit dem Sinus des Fadenwinkels: beim
     * 90°-Gewebe 1/cos γ. Eine UD-Lage behält bei einfacher Scherung ihre Dicke.
     */
    public double getThicknessFactor(int cell) {
        if (input.fabric() != Fabric.WOVEN) {
            return 1.0;
        }
        return Math.sin(Math.toRadians(input.weaveAngle())) / Math.sin(Math.toRadians(input.weaveAngle() - shear[cell]));
    }

    /**
     * @return Umriss der Masche als Vieleck, je Ecke zwei Koordinaten von 0 bis 1
     * in Kett- und Schussrichtung; am Rand des Bauteils beschnitten
     */
    public double[] getOutline(int cell) {
        return outline[cell] == null ? SQUARE.clone() : outline[cell].clone();
    }

    /** @return {@code true}, wenn die Masche ganz auf dem Bauteil liegt */
    public boolean isComplete(int cell) {
        return outline[cell] == null;
    }

    /** @return Punkt der Masche im Raum; xi und eta von 0 bis 1 in Kett- und Schussrichtung */
    public double[] getPoint(int cell, double xi, double eta) {
        return interpolate(nodes, 3, cell, xi, eta);
    }

    /** @return äußere Normale der Fläche */
    public double[] getNormal(int cell, double xi, double eta) {
        return interpolate(normals, 3, cell, xi, eta);
    }

    /** @return Punkt im ebenen Zuschnitt in mm, Startpunkt bei (0, 0), Kette in x-Richtung */
    public double[] getPatternPoint(int cell, double xi, double eta) {
        return interpolate(pattern, 2, cell, xi, eta);
    }

    private double[] interpolate(double[] values, int size, int cell, double xi, double eta) {
        int a = cells[cell], b = a + nj;
        double[] p = new double[size];
        for (int k = 0; k < size; k++) {
            p[k] = (1.0 - xi) * ((1.0 - eta) * values[size * a + k] + eta * values[size * (a + 1) + k])
                    + xi * ((1.0 - eta) * values[size * b + k] + eta * values[size * (b + 1) + k]);
        }
        return p;
    }

    /** @return Masche an dieser Stelle des Zuschnitts oder -1 */
    public int findCell(double x, double y) {
        for (int c = 0; c < cells.length; c++) {
            double[] p = getOutline(c);
            boolean inside = false;
            double[] a = getPatternPoint(c, p[p.length - 2], p[p.length - 1]);
            for (int k = 0; k < p.length; k += 2) {
                double[] b = getPatternPoint(c, p[k], p[k + 1]);
                if (a[1] > y != b[1] > y && x < a[0] + (y - a[1]) / (b[1] - a[1]) * (b[0] - a[0])) {
                    inside = !inside;
                }
                a = b;
            }
            if (inside) {
                return c;
            }
        }
        return -1;
    }

    // ---- Kennzahlen -------------------------------------------------------

    private double getMaximum(float[] values) {
        double cell = input.spacing() * input.spacing();
        double max = 0.0;
        for (int c = 0; c < values.length; c++) {
            if (outline[c] == null || area[c] > MIN_SHARE * cell) {
                max = Math.max(max, Math.abs(values[c]));
            }
        }
        return max;
    }

    private double getMean(float[] values) {
        double sum = 0.0;
        for (int c = 0; c < values.length; c++) {
            sum += area[c] * Math.abs(values[c]);
        }
        return coveredArea > 0.0 ? sum / coveredArea : 0.0;
    }

    /** @return größter Betrag des Scherwinkels in Grad */
    public double getMaximumShear() {
        return getMaximum(shear);
    }

    /** @return mittlerer Betrag des Scherwinkels in Grad, nach der Fläche gewichtet */
    public double getMeanShear() {
        return getMean(shear);
    }

    /** @return größter Betrag der Abweichung beider Faserscharen in Grad */
    public double getMaximumDeviation() {
        return input.fabric() == Fabric.WOVEN ? Math.max(getMaximum(warp), getMaximum(weft)) : getMaximum(warp);
    }

    /** @return mittlerer Betrag der Abweichung in Grad, über die Fläche und beide Faserscharen */
    public double getMeanDeviation() {
        return input.fabric() == Fabric.WOVEN ? 0.5 * (getMean(warp) + getMean(weft)) : getMean(warp);
    }

    /** @return Teil der belegten Fläche mit einem Scherwinkel über dem Sperrwinkel, 0 bis 1 */
    public double getShareAbove(double lockingAngle) {
        double sum = 0.0;
        for (int c = 0; c < shear.length; c++) {
            if (Math.abs(shear[c]) > lockingAngle) {
                sum += area[c];
            }
        }
        return coveredArea > 0.0 ? sum / coveredArea : 0.0;
    }

    /** @return größte Dicke im Verhältnis zur unverformten Lage */
    public double getMaximumThicknessFactor() {
        double max = 1.0;
        for (int c = 0; c < shear.length; c++) {
            if (outline[c] == null) {
                max = Math.max(max, getThicknessFactor(c));
            }
        }
        return max;
    }

    /** @return belegte Fläche in mm² */
    public double getCoveredArea() {
        return coveredArea;
    }

    /** @return Teil der Oberfläche, den das Netz erreicht, 0 bis 1 */
    public double getCoverage() {
        return Math.min(1.0, coveredArea / input.surface().getArea());
    }

    /** @return Flächeninhalt des Zuschnitts in mm² */
    public double getPatternArea() {
        return patternArea;
    }
}
