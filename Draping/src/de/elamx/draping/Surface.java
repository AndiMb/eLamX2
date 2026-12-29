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

/**
 * Oberfläche eines Körpers als Nullstelle F(x, y, z) = 0. In dieser Form gibt es
 * keine ausgezeichneten Punkte wie die Pole einer Kugel in Kugelkoordinaten, und
 * Normale und Krümmung folgen exakt aus den Ableitungen von F. F wächst nach
 * außen, sein Gradient hat auf der Fläche etwa die Länge 1.
 * <p>
 * Die Fläche ist glatt über den Rand des Bauteils hinaus fortgesetzt: Ein
 * Zuschnitt ist in der Regel größer als das Bauteil, und ohne den Überstand
 * erreichte das Netz schräg liegende Ecken nicht.
 */
public abstract class Surface {

    /** Unterteilung je Richtung bei der numerischen Berechnung des Flächeninhalts */
    private static final int AREA_STEPS = 120;

    private double area = Double.NaN;

    /**
     * @param g nimmt den Gradienten auf
     * @return F(x, y, z)
     */
    abstract double value(double x, double y, double z, double[] g);

    /** @param h nimmt die zweiten Ableitungen auf: xx, yy, zz, xy, xz, yz */
    abstract void hessian(double x, double y, double z, double[] h);

    /** @return Abstand zum Rand des Bauteils in mm, etwa; stetig, innen positiv */
    abstract double getMargin(double x, double y, double z);

    /**
     * @param reach Größe des Überstands: 0,5 für einen Start in der Mitte, 1 für einen am Rand
     * @return {@code true}, wenn hier noch Maschen gelegt werden dürfen, auch jenseits des Randes
     */
    abstract boolean isUsable(double x, double y, double z, double reach);

    /**
     * Bildet das Quadrat [-1, 1]² auf das Bauteil ab, (0, 0) auf seine Mitte.
     *
     * @return Punkt der Fläche
     */
    public abstract double[] getPoint(double u, double v);

    /** Umkehrung von {@link #getPoint}; Punkte außerhalb des Bauteils kommen auf den Rand. */
    public abstract double[] getCoordinates(double[] p);

    /** @return größte Abmessung in mm, über die Fläche gemessen */
    public abstract double getSize();

    /** @return Radius der schmalsten Stelle in mm; gröbere Maschen gäben den Körper nicht mehr wieder */
    double getSmallestRadius() {
        return getSize();
    }

    /**
     * Richtung, deren Projektion auf die Tangentialebene die Bezugsrichtung ist.
     * Vorgabe ist die x-Achse.
     */
    void getReference(double x, double y, double z, double[] r) {
        r[0] = 1.0;
        r[1] = 0.0;
        r[2] = 0.0;
    }

    /** @return äußere Normale, Länge 1 */
    public double[] getNormal(double[] p) {
        double[] g = new double[3];
        value(p[0], p[1], p[2], g);
        double l = Math.sqrt(g[0] * g[0] + g[1] * g[1] + g[2] * g[2]);
        return new double[]{g[0] / l, g[1] / l, g[2] / l};
    }

    /**
     * Bezugsrichtung: die x-Achse, senkrecht auf die Tangentialebene projiziert;
     * beim Rohrbogen die Richtung der Rohrachse. Wo die x-Achse auf der Fläche
     * senkrecht steht, tritt die negative z-Achse an ihre Stelle.
     */
    public double[] getReferenceDirection(double[] p) {
        double[] r = new double[3];
        double[] n = getNormal(p);
        getReference(p[0], p[1], p[2], r);
        project(r, n);
        return r;
    }

    /** Macht aus r einen Einheitsvektor in der Ebene senkrecht zu n. */
    static void project(double[] r, double[] n) {
        double s = r[0] * n[0] + r[1] * n[1] + r[2] * n[2];
        double x = r[0] - s * n[0], y = r[1] - s * n[1], z = r[2] - s * n[2];
        double l = Math.sqrt(x * x + y * y + z * z);
        if (l < 1.0e-6) {
            x = n[2] * n[0];
            y = n[2] * n[1];
            z = n[2] * n[2] - 1.0;
            l = Math.sqrt(x * x + y * y + z * z);
        }
        r[0] = x / l;
        r[1] = y / l;
        r[2] = z / l;
    }

    /**
     * Gauß-Krümmung einer implizit gegebenen Fläche: ∇F · adj(H) · ∇F / |∇F|⁴.
     *
     * @return in 1/mm², an Übergangsradien springt der Wert
     */
    public double getGaussianCurvature(double[] p) {
        double[] g = new double[3];
        double[] h = new double[6];
        value(p[0], p[1], p[2], g);
        hessian(p[0], p[1], p[2], h);
        double xx = h[1] * h[2] - h[5] * h[5], yy = h[0] * h[2] - h[4] * h[4], zz = h[0] * h[1] - h[3] * h[3];
        double xy = h[4] * h[5] - h[3] * h[2], xz = h[3] * h[5] - h[4] * h[1], yz = h[3] * h[4] - h[5] * h[0];
        double s = g[0] * g[0] + g[1] * g[1] + g[2] * g[2];
        return (g[0] * g[0] * xx + g[1] * g[1] * yy + g[2] * g[2] * zz
                + 2.0 * (g[0] * g[1] * xy + g[0] * g[2] * xz + g[1] * g[2] * yz)) / (s * s);
    }

    /** @return Inhalt der Fläche des Bauteils in mm² */
    public double getArea() {
        if (Double.isNaN(area)) {
            int n = AREA_STEPS;
            double sum = 0.0;
            double[][] last = null;
            for (int i = 0; i <= n; i++) {
                double[][] row = new double[n + 1][];
                for (int j = 0; j <= n; j++) {
                    row[j] = getPoint(2.0 * i / n - 1.0, 2.0 * j / n - 1.0);
                }
                for (int j = 0; j < n && last != null; j++) {
                    sum += quadArea(last[j], row[j], row[j + 1], last[j + 1]);
                }
                last = row;
            }
            area = sum;
        }
        return area;
    }

    private static double quadArea(double[] a, double[] b, double[] c, double[] d) {
        double px = c[0] - a[0], py = c[1] - a[1], pz = c[2] - a[2];
        double qx = d[0] - b[0], qy = d[1] - b[1], qz = d[2] - b[2];
        return 0.5 * Math.sqrt(sq(py * qz - pz * qy) + sq(pz * qx - px * qz) + sq(px * qy - py * qx));
    }

    static double sq(double a) {
        return a * a;
    }

    /** Bildet das Quadrat auf den Einheitskreis ab, indem es jeden Strahl aus der Mitte staucht. */
    static double[] toDisc(double u, double v) {
        double l = Math.hypot(u, v);
        double r = Math.max(Math.abs(u), Math.abs(v));
        return l == 0.0 ? new double[]{0.0, 0.0} : new double[]{r * u / l, r * v / l};
    }

    static double[] toSquare(double x, double y) {
        double r = Math.hypot(x, y);
        double m = Math.max(Math.abs(x), Math.abs(y));
        double f = m == 0.0 ? 0.0 : Math.min(1.0, r) / m;
        return new double[]{f * x, f * y};
    }

    static double clamp(double value) {
        return Math.clamp(value, -1.0, 1.0);
    }
}
