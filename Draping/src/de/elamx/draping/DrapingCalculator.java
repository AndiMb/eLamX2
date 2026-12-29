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
 * Legt ein Netz aus gleich langen Maschen auf eine Oberfläche.
 * <p>
 * <b>Gewebe.</b> Kinematisches Verfahren (Fischnetz) nach C. Mack, H. M. Taylor:
 * The fitting of woven cloth to surfaces, J. Textile Inst. 47 (1956), T477. Vom
 * Startpunkt aus laufen Kette und Schuss auf geodätischen Linien oder auf ebenen
 * Schnitten ({@link StartLine}). Jeder weitere
 * Knoten hat von zwei schon bekannten Nachbarn den Abstand der Maschenweite. Er
 * liegt damit auf dem Schnittkreis zweier Kugeln um diese Nachbarn (R. E.
 * Robertson u. a., Polymer Composites 2 (1981) 126) und auf der Fläche; gesucht
 * ist also nur ein Winkel auf diesem Kreis. Ihn liefert das Newton-Verfahren mit
 * dem Gradienten der Fläche in zwei bis vier Schritten.
 * <p>
 * <b>UD.</b> Die erste Faser läuft ebenfalls auf einer solchen Linie. Von ihr gehen
 * senkrecht geodätische Linien aus; Punkte in gleichem Abstand darauf bilden die
 * weiteren Fasern. Ihr Abstand bleibt so überall erhalten (parallele Kurven, wie
 * bei M. Bruyneel u. a., SAMPE Europe 2013, mit Fast Marching), und die
 * Bogenlänge jeder Faser gibt an, wie weit sie an der Nachbarfaser entlang
 * gleitet.
 * <p>
 * Beide Verfahren sind von zweiter Ordnung in der Maschenweite.
 */
public final class DrapingCalculator {

    /**
     * Unter diesem Winkel zwischen den Fäden (oder über 180° minus diesem) endet
     * das Netz. Alle Gewebe sperren viel früher.
     */
    private static final double MIN_FIBRE_ANGLE = Math.toRadians(10.0);
    /** Wird die UD-Masche in Faserrichtung auf diesen Teil gestaucht, endet die Lage. */
    private static final double MIN_STRETCH = 0.17;
    /** Mehr Maschen in einer Richtung als dieses Vielfache der Körpergröße gibt es nicht. */
    private static final double MAX_REACH = 2.0;
    /** Knoten gelten als übereinander, wenn sie näher sind als dieses Vielfache der Maschenweite ... */
    private static final double OVERLAP = 0.75;
    /** ... und im Gewebe mehr als so viele Maschen auseinander liegen. */
    private static final int OVERLAP_DISTANCE = 8;

    private final DrapingInput input;
    private final Surface surface;
    private final double h;
    private final double reach;
    /** Gradient der zuletzt berechneten Stelle, auf Länge 1 gebracht */
    private final double[] g = new double[3];
    private final double[] found = new double[3];

    /** Anzahl der Knoten in Kett- und Schussrichtung und Lage des Startpunkts */
    private int ni;
    private int nj;
    private int i0;
    private int j0;
    private double[] nodes;
    private double[] normals;
    /** Winkel, um den die Masche am Knoten aus der Ebene ihrer drei anderen Knoten kippt */
    private double[] tilt;
    private boolean[] valid;
    private int[] heads;
    private int[] next;

    private DrapingCalculator(DrapingInput input) {
        this.input = input;
        this.surface = input.surface();
        this.h = input.spacing();
        this.reach = 0.5 + 0.5 * Math.max(Math.abs(input.startU()), Math.abs(input.startV()));
    }

    /** Rechnet immer zu Ende; wo keine Masche mehr passt, hört das Netz auf. */
    public static DrapedNet drape(DrapingInput input) {
        DrapingCalculator c = new DrapingCalculator(input);
        if (input.fabric() == Fabric.WOVEN) {
            c.weave();
        } else {
            c.layUnidirectional();
        }
        return new DrapedNet(input, c.ni, c.nj, c.i0, c.j0, c.nodes, c.normals, c.valid);
    }

    // ---- Startlinien ------------------------------------------------------

    /** Eine geodätische Linie aus Sehnen gleicher Länge */
    private static final class Line {
        double[] points = new double[96];
        double[] normals = new double[96];
        int count;

        void add(double[] p, double[] n) {
            if (3 * count == points.length) {
                points = Arrays.copyOf(points, 2 * points.length);
                normals = Arrays.copyOf(normals, 2 * normals.length);
            }
            System.arraycopy(p, 0, points, 3 * count, 3);
            System.arraycopy(n, 0, normals, 3 * count, 3);
            count++;
        }
    }

    /**
     * Geodätische Linie: Ihre Hauptnormale steht überall senkrecht auf der Fläche.
     * Jede Sehne liegt deshalb in der Ebene aus der Flächennormale und der
     * vorherigen Sehne.
     *
     * @param section legt die Sehnen stattdessen in die Ebene aus Startnormale und Startrichtung
     */
    private Line trace(double[] start, double[] normal, double[] direction, int sign, int limit, boolean section) {
        double[] p = start.clone(), n = normal.clone();
        double[] t = {sign * direction[0], sign * direction[1], sign * direction[2]};
        double[] across = {n[1] * t[2] - n[2] * t[1], n[2] * t[0] - n[0] * t[2], n[0] * t[1] - n[1] * t[0]};
        // Zweite Richtung der Ebene, in der die Sehne liegt
        double[] q = n.clone();
        Line line = new Line();
        line.add(p, n);
        double angle = 0.0;
        while (line.count <= limit) {
            angle = intersect(p[0], p[1], p[2], t[0], t[1], t[2], q[0], q[1], q[2], h, angle);
            if (Double.isNaN(angle) || !surface.isUsable(found[0], found[1], found[2], reach)) {
                break;
            }
            for (int k = 0; k < 3; k++) {
                t[k] = found[k] - p[k];
                p[k] = found[k];
                n[k] = g[k];
            }
            if (section) {
                double l = Math.sqrt(t[0] * t[0] + t[1] * t[1] + t[2] * t[2]);
                for (int k = 0; k < 3; k++) {
                    t[k] /= l;
                }
                q[0] = t[1] * across[2] - t[2] * across[1];
                q[1] = t[2] * across[0] - t[0] * across[2];
                q[2] = t[0] * across[1] - t[1] * across[0];
            } else {
                Surface.project(t, n);
                System.arraycopy(n, 0, q, 0, 3);
            }
            line.add(p, n);
        }
        return line;
    }

    // ---- Gewebe -----------------------------------------------------------

    private void weave() {
        double[] start = surface.getPoint(input.startU(), input.startV());
        double[] normal = surface.getNormal(start);
        double[] reference = surface.getReferenceDirection(start);
        double[] warp = rotate(reference, normal, input.warpAngle());
        double[] weft = rotate(reference, normal, input.warpAngle() + input.weaveAngle());
        int limit = (int) Math.ceil(MAX_REACH * surface.getSize() / h);
        boolean section = input.startLine() == StartLine.SECTION;
        Line[] arms = {trace(start, normal, warp, 1, limit, section), trace(start, normal, warp, -1, limit, section),
            trace(start, normal, weft, 1, limit, section), trace(start, normal, weft, -1, limit, section)};
        allocate(arms[1].count - 1, arms[0].count - 1, arms[3].count - 1, arms[2].count - 1);
        put(i0, j0, start, normal);
        // Von innen nach außen, damit bei einer Überdeckung der kürzere Weg gilt
        int last = ni + nj;
        for (int level = 1; level < last; level++) {
            for (int a = 0; a < 4; a++) {
                int step = a % 2 == 0 ? level : -level;
                int before = a % 2 == 0 ? level - 1 : 1 - level;
                boolean isWarp = a < 2;
                if (level < arms[a].count && valid[isWarp ? index(i0 + before, j0) : index(i0, j0 + before)]) {
                    System.arraycopy(arms[a].points, 3 * level, found, 0, 3);
                    System.arraycopy(arms[a].normals, 3 * level, g, 0, 3);
                    putIfFree(isWarp ? i0 + step : i0, isWarp ? j0 : j0 + step);
                }
            }
            for (int si = -1; si <= 1; si += 2) {
                for (int sj = -1; sj <= 1; sj += 2) {
                    int ci = si > 0 ? ni - 1 - i0 : i0;
                    int cj = sj > 0 ? nj - 1 - j0 : j0;
                    for (int i = Math.max(1, level - cj); i <= Math.min(ci, level - 1); i++) {
                        close(i0 + si * i, j0 + sj * (level - i), si, sj);
                    }
                }
            }
        }
    }

    /** Setzt den vierten Knoten einer Masche, wenn die drei anderen liegen. */
    private void close(int i, int j, int si, int sj) {
        int a = index(i - si, j), b = index(i, j - sj), c = index(i - si, j - sj);
        if (!valid[a] || !valid[b] || !valid[c]) {
            return;
        }
        a *= 3;
        b *= 3;
        c *= 3;
        double wx = nodes[b] - nodes[a], wy = nodes[b + 1] - nodes[a + 1], wz = nodes[b + 2] - nodes[a + 2];
        double mx = 0.5 * (nodes[a] + nodes[b]), my = 0.5 * (nodes[a + 1] + nodes[b + 1]), mz = 0.5 * (nodes[a + 2] + nodes[b + 2]);
        double ex = mx - nodes[c], ey = my - nodes[c + 1], ez = mz - nodes[c + 2];
        double w = Math.sqrt(wx * wx + wy * wy + wz * wz), e = Math.sqrt(ex * ex + ey * ey + ez * ez);
        // Öffnungswinkel der Masche an der bekannten Ecke
        double opening = 2.0 * Math.atan2(0.5 * w, e);
        if (!(opening > MIN_FIBRE_ANGLE && opening < Math.PI - MIN_FIBRE_ANGLE)) {
            return;
        }
        ex /= e;
        ey /= e;
        ez /= e;
        double nx = (wy * ez - wz * ey) / w, ny = (wz * ex - wx * ez) / w, nz = (wx * ey - wy * ex) / w;
        double angle = intersect(mx, my, mz, ex, ey, ez, nx, ny, nz, e, si * sj * tilt[index(i - si, j)]);
        if (Double.isNaN(angle) || !surface.isUsable(found[0], found[1], found[2], reach)) {
            return;
        }
        double dx = found[0] - nodes[c], dy = found[1] - nodes[c + 1], dz = found[2] - nodes[c + 2];
        double closed = 2.0 * Math.atan2(w, Math.sqrt(dx * dx + dy * dy + dz * dz));
        if (closed > MIN_FIBRE_ANGLE && closed < Math.PI - MIN_FIBRE_ANGLE) {
            tilt[index(i, j)] = si * sj * angle;
            putIfFree(i, j);
        }
    }

    // ---- UD ---------------------------------------------------------------

    private void layUnidirectional() {
        double[] start = surface.getPoint(input.startU(), input.startV());
        double[] normal = surface.getNormal(start);
        double[] fibre = rotate(surface.getReferenceDirection(start), normal, input.warpAngle());
        int limit = (int) Math.ceil(MAX_REACH * surface.getSize() / h);
        boolean section = input.startLine() == StartLine.SECTION;
        Line forward = trace(start, normal, fibre, 1, limit, section);
        Line backward = trace(start, normal, fibre, -1, limit, section);
        int before = backward.count - 1;
        int count = before + forward.count;
        // Senkrechte Linien in beide Richtungen
        Line[][] across = new Line[2][count];
        int[] rows = new int[2];
        double[] p = new double[3], n = new double[3], t = new double[3];
        for (int i = 0; i < count; i++) {
            Line line = i < before ? backward : forward;
            int k = Math.abs(i - before);
            System.arraycopy(line.points, 3 * k, p, 0, 3);
            System.arraycopy(line.normals, 3 * k, n, 0, 3);
            // Tangente der ersten Faser aus den Nachbarn
            for (int d = 0; d < 3; d++) {
                t[d] = lineValue(backward, forward, before, Math.min(i + 1, count - 1), d) - lineValue(backward, forward, before, Math.max(i - 1, 0), d);
            }
            if (count == 1) {
                System.arraycopy(fibre, 0, t, 0, 3);
            }
            Surface.project(t, n);
            double[] c = {n[1] * t[2] - n[2] * t[1], n[2] * t[0] - n[0] * t[2], n[0] * t[1] - n[1] * t[0]};
            for (int side = 0; side < 2; side++) {
                across[side][i] = trace(p, n, c, side == 0 ? 1 : -1, limit, false);
                rows[side] = Math.max(rows[side], across[side][i].count - 1);
            }
        }
        allocate(before, count - 1 - before, rows[1], rows[0]);
        for (int k = 0; k <= Math.max(rows[0], rows[1]); k++) {
            for (int side = 0; side < (k == 0 ? 1 : 2); side++) {
                int s = side == 0 ? 1 : -1;
                if (k > rows[side]) {
                    continue;
                }
                for (int i = 0; i < count; i++) {
                    Line line = across[side][i];
                    if (k < line.count && (k == 0 || valid[index(i, j0 + s * (k - 1))])) {
                        System.arraycopy(line.points, 3 * k, found, 0, 3);
                        System.arraycopy(line.normals, 3 * k, g, 0, 3);
                        putIfFree(i, j0 + s * k);
                    }
                }
                if (k > 0) {
                    removeFolds(j0 + s * k, s);
                }
            }
        }
    }

    private static double lineValue(Line backward, Line forward, int before, int i, int d) {
        return i < before ? backward.points[3 * (before - i) + d] : forward.points[3 * (i - before) + d];
    }

    /** Wo sich die senkrechten Linien schneiden, enden sie: Dort bekäme die Faser einen Knick. */
    private void removeFolds(int j, int s) {
        boolean[] folded = new boolean[ni];
        for (int i = 0; i + 1 < ni; i++) {
            int a = index(i, j), b = index(i + 1, j), c = index(i, j - s), d = index(i + 1, j - s);
            if (valid[a] && valid[b]) {
                double dot = 0.0;
                double before = 0.0;
                for (int k = 0; k < 3; k++) {
                    double old = nodes[3 * d + k] - nodes[3 * c + k];
                    dot += (nodes[3 * b + k] - nodes[3 * a + k]) * old;
                    before += old * old;
                }
                if (!(dot > MIN_STRETCH * h * Math.sqrt(before))) {
                    folded[i] = true;
                    folded[i + 1] = true;
                }
            }
        }
        for (int i = 0; i < ni; i++) {
            if (folded[i]) {
                valid[index(i, j)] = false;
            }
        }
    }

    // ---- Schnitt mit der Fläche -------------------------------------------

    /**
     * Sucht auf dem Kreis m + r (cos φ e + sin φ q) die Stelle auf der Fläche, die
     * φ = 0 am nächsten liegt. Punkt und Normale stehen danach in {@link #found}
     * und {@link #g}.
     *
     * @return φ oder {@code NaN}, wenn es zwischen -100° und 100° keine gibt
     */
    private double intersect(double mx, double my, double mz, double ex, double ey, double ez, double qx, double qy, double qz, double r, double guess) {
        double phi = guess;
        for (int k = 0; k < 12; k++) {
            double c = r * Math.cos(phi), s = r * Math.sin(phi);
            double f = surface.value(mx + c * ex + s * qx, my + c * ey + s * qy, mz + c * ez + s * qz, g);
            double slope = g[0] * (c * qx - s * ex) + g[1] * (c * qy - s * ey) + g[2] * (c * qz - s * ez);
            double step = f / slope;
            phi -= step;
            if (!(Math.abs(phi) < 1.2)) {
                break;
            }
            // Quadratische Konvergenz: Der nächste Schritt wäre kleiner als 1e-11
            if (Math.abs(step) < 1.0e-6) {
                return set(mx, my, mz, ex, ey, ez, qx, qy, qz, r, phi);
            }
        }
        return search(mx, my, mz, ex, ey, ez, qx, qy, qz, r);
    }

    /** Langsamer, aber sicher: erster Vorzeichenwechsel von φ = 0 nach beiden Seiten, dann Halbierung. */
    private double search(double mx, double my, double mz, double ex, double ey, double ez, double qx, double qy, double qz, double r) {
        int steps = 20;
        double width = Math.toRadians(100.0) / steps;
        double zero = on(mx, my, mz, ex, ey, ez, qx, qy, qz, r, 0.0);
        double up = zero, down = zero;
        for (int k = 1; k <= steps; k++) {
            double a = on(mx, my, mz, ex, ey, ez, qx, qy, qz, r, k * width);
            double b = on(mx, my, mz, ex, ey, ez, qx, qy, qz, r, -k * width);
            boolean above = up * a <= 0.0;
            if (above || down * b <= 0.0) {
                double from = above ? (k - 1) * width : -(k - 1) * width;
                double to = above ? k * width : -k * width;
                double value = above ? up : down;
                for (int i = 0; i < 48; i++) {
                    double middle = 0.5 * (from + to);
                    double f = on(mx, my, mz, ex, ey, ez, qx, qy, qz, r, middle);
                    if (value * f <= 0.0) {
                        to = middle;
                    } else {
                        from = middle;
                        value = f;
                    }
                }
                return set(mx, my, mz, ex, ey, ez, qx, qy, qz, r, 0.5 * (from + to));
            }
            up = a;
            down = b;
        }
        return Double.NaN;
    }

    private double on(double mx, double my, double mz, double ex, double ey, double ez, double qx, double qy, double qz, double r, double phi) {
        double c = r * Math.cos(phi), s = r * Math.sin(phi);
        return surface.value(mx + c * ex + s * qx, my + c * ey + s * qy, mz + c * ez + s * qz, g);
    }

    private double set(double mx, double my, double mz, double ex, double ey, double ez, double qx, double qy, double qz, double r, double phi) {
        double c = r * Math.cos(phi), s = r * Math.sin(phi);
        found[0] = mx + c * ex + s * qx;
        found[1] = my + c * ey + s * qy;
        found[2] = mz + c * ez + s * qz;
        surface.value(found[0], found[1], found[2], g);
        double l = Math.sqrt(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]);
        if (!(l > 0.0 && Double.isFinite(l + found[0] + found[1] + found[2]))) {
            return Double.NaN;
        }
        g[0] /= l;
        g[1] /= l;
        g[2] /= l;
        return phi;
    }

    private static double[] rotate(double[] t, double[] n, double degrees) {
        double c = Math.cos(Math.toRadians(degrees)), s = Math.sin(Math.toRadians(degrees));
        return new double[]{
            c * t[0] + s * (n[1] * t[2] - n[2] * t[1]),
            c * t[1] + s * (n[2] * t[0] - n[0] * t[2]),
            c * t[2] + s * (n[0] * t[1] - n[1] * t[0])};
    }

    // ---- Knoten und Überdeckung -------------------------------------------

    private void allocate(int left, int right, int below, int above) {
        i0 = left;
        j0 = below;
        ni = left + right + 1;
        nj = below + above + 1;
        nodes = new double[3 * ni * nj];
        normals = new double[3 * ni * nj];
        tilt = new double[ni * nj];
        valid = new boolean[ni * nj];
        next = new int[ni * nj];
        heads = new int[Integer.highestOneBit(Math.max(16, ni * nj)) * 2];
        Arrays.fill(heads, -1);
    }

    private int index(int i, int j) {
        return i * nj + j;
    }

    private void put(int i, int j, double[] p, double[] n) {
        System.arraycopy(p, 0, found, 0, 3);
        System.arraycopy(n, 0, g, 0, 3);
        putIfFree(i, j);
    }

    /**
     * Übernimmt den Knoten, wenn dort noch kein weit entfernter Teil des Netzes
     * liegt. Ohne diese Prüfung läge auf der Rückseite eines Körpers Stoff doppelt.
     */
    private void putIfFree(int i, int j) {
        double size = 2.0 * OVERLAP * h;
        double fx = found[0] / size, fy = found[1] / size, fz = found[2] / size;
        int cx = (int) Math.floor(fx), cy = (int) Math.floor(fy), cz = (int) Math.floor(fz);
        // Umkreis von einer halben Zellbreite: Es genügen die acht nächsten Zellen
        int ox = fx - cx > 0.5 ? 1 : -1, oy = fy - cy > 0.5 ? 1 : -1, oz = fz - cz > 0.5 ? 1 : -1;
        for (int k = 0; k < 8; k++) {
            int b = bucket((k & 1) == 0 ? cx : cx + ox, (k & 2) == 0 ? cy : cy + oy, (k & 4) == 0 ? cz : cz + oz);
            for (int q = heads[b]; q >= 0; q = next[q]) {
                int di = Math.abs(q / nj - i), dj = Math.abs(q % nj - j);
                if (di + dj > OVERLAP_DISTANCE) {
                    double dx = nodes[3 * q] - found[0], dy = nodes[3 * q + 1] - found[1], dz = nodes[3 * q + 2] - found[2];
                    double side = normals[3 * q] * g[0] + normals[3 * q + 1] * g[1] + normals[3 * q + 2] * g[2];
                    if (side > 0.0 && dx * dx + dy * dy + dz * dz < OVERLAP * OVERLAP * h * h) {
                        return;
                    }
                }
            }
        }
        int q = index(i, j);
        System.arraycopy(found, 0, nodes, 3 * q, 3);
        System.arraycopy(g, 0, normals, 3 * q, 3);
        valid[q] = true;
        int b = bucket(cx, cy, cz);
        next[q] = heads[b];
        heads[b] = q;
    }

    private int bucket(int x, int y, int z) {
        int k = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        return (k ^ k >>> 15) & heads.length - 1;
    }
}
