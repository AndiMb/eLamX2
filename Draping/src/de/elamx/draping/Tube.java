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

/** Mantel eines liegenden Zylinders oder Kegelstumpfs mit der Achse in x-Richtung, oben die Mitte des Ausschnitts. */
final class Tube extends Surface {

    /** Halbe Länge der Achse */
    private final double a;
    private final double r0;
    /** Zunahme des Radius je Länge */
    private final double k;
    /** Halber Öffnungswinkel des Ausschnitts */
    private final double half;
    /** Höhe der Achse über z = 0 */
    private final double axis;
    private final double scale;

    /** @param sector Winkel des Ausschnitts um die Achse in Grad */
    Tube(double length, double radiusStart, double radiusEnd, double sector) {
        a = length / 2.0;
        r0 = (radiusStart + radiusEnd) / 2.0;
        k = (radiusEnd - radiusStart) / length;
        half = Math.toRadians(sector) / 2.0;
        double c = Math.cos(half);
        axis = -c * (c > 0.0 ? Math.min(radiusStart, radiusEnd) : Math.max(radiusStart, radiusEnd));
        scale = 0.5 / (r0 * Math.sqrt(1.0 + k * k));
    }

    @Override
    double value(double x, double y, double z, double[] g) {
        double r = r0 + k * x, w = z - axis;
        g[0] = -2.0 * scale * k * r;
        g[1] = 2.0 * scale * y;
        g[2] = 2.0 * scale * w;
        return scale * (y * y + w * w - r * r);
    }

    @Override
    void hessian(double x, double y, double z, double[] h) {
        h[0] = -2.0 * scale * k * k;
        h[1] = 2.0 * scale;
        h[2] = 2.0 * scale;
        h[3] = 0.0;
        h[4] = 0.0;
        h[5] = 0.0;
    }

    @Override
    double getMargin(double x, double y, double z) {
        return Math.min(a - Math.abs(x), (r0 + k * x) * (half - Math.abs(Math.atan2(y, z - axis))));
    }

    @Override
    boolean isUsable(double x, double y, double z, double reach) {
        double r = r0 + k * x;
        // Unten bleibt ein Spalt, damit das Netz den Körper nicht mehrfach umrundet
        double limit = Math.min(half + reach * Math.max(a, half * r0) / r0, (half + Math.PI) / 2.0);
        return r > 0.05 * r0 && Math.abs(x) < a + reach * Math.max(a, half * r0) && Math.abs(Math.atan2(y, z - axis)) < limit;
    }

    @Override
    public double[] getPoint(double u, double v) {
        double x = a * clamp(u), t = half * clamp(v), r = r0 + k * x;
        return new double[]{x, r * Math.sin(t), axis + r * Math.cos(t)};
    }

    @Override
    public double[] getCoordinates(double[] p) {
        return new double[]{clamp(p[0] / a), clamp(Math.atan2(p[1], p[2] - axis) / half)};
    }

    @Override
    public double getSize() {
        return 2.0 * Math.max(a * Math.sqrt(1.0 + k * k), half * (r0 + Math.abs(k) * a));
    }

    @Override
    double getSmallestRadius() {
        return r0 - Math.abs(k) * a;
    }
}
