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

/** Oberer Teil eines Ellipsoids, abgeschnitten in der Höhe {@code cut}; der Schnitt liegt bei z = 0. */
final class Ellipsoid extends Surface {

    private final double a;
    private final double b;
    private final double c;
    /** Schnitthöhe über dem Mittelpunkt im Verhältnis zu c */
    private final double cut;
    private final double scale;

    Ellipsoid(double a, double b, double c, double cut) {
        this.a = a;
        this.b = b;
        this.c = c;
        this.cut = cut;
        scale = Math.min(a, Math.min(b, c)) / 2.0;
    }

    @Override
    double value(double x, double y, double z, double[] g) {
        double w = z + cut * c;
        g[0] = 2.0 * scale * x / (a * a);
        g[1] = 2.0 * scale * y / (b * b);
        g[2] = 2.0 * scale * w / (c * c);
        return scale * (sq(x / a) + sq(y / b) + sq(w / c) - 1.0);
    }

    @Override
    void hessian(double x, double y, double z, double[] h) {
        h[0] = 2.0 * scale / (a * a);
        h[1] = 2.0 * scale / (b * b);
        h[2] = 2.0 * scale / (c * c);
        h[3] = 0.0;
        h[4] = 0.0;
        h[5] = 0.0;
    }

    @Override
    double getMargin(double x, double y, double z) {
        return z;
    }

    @Override
    boolean isUsable(double x, double y, double z, double reach) {
        return z > -0.6 * c && z + cut * c > -0.95 * c;
    }

    @Override
    public double[] getPoint(double u, double v) {
        double[] d = toDisc(clamp(u), clamp(v));
        double r = Math.hypot(d[0], d[1]);
        double t = r * Math.acos(cut);
        double s = r == 0.0 ? 0.0 : Math.sin(t) / r;
        return new double[]{a * s * d[0], b * s * d[1], c * (Math.cos(t) - cut)};
    }

    @Override
    public double[] getCoordinates(double[] p) {
        double x = p[0] / a, y = p[1] / b;
        double s = Math.hypot(x, y);
        double r = Math.acos(clamp(p[2] / c + cut)) / Math.acos(cut);
        return s == 0.0 ? new double[]{0.0, 0.0} : toSquare(r * x / s, r * y / s);
    }

    @Override
    public double getSize() {
        return 2.0 * Math.acos(cut) * Math.max(a, Math.max(b, c));
    }

    @Override
    double getSmallestRadius() {
        return 2.0 * scale;
    }
}
