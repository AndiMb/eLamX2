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
 * Obere Hälfte eines Rohrbogens, also eines Torus-Ausschnitts. Die Rohrachse
 * läuft in der Mitte in x-Richtung. Außen ist die Gauß-Krümmung positiv, innen
 * negativ.
 */
final class Bend extends Surface {

    /** Radius der Rohrachse */
    private final double axis;
    private final double r;
    /** Halber Winkel des Bogens */
    private final double half;

    Bend(double axisRadius, double pipeRadius, double sector) {
        axis = axisRadius;
        r = pipeRadius;
        half = Math.toRadians(sector) / 2.0;
    }

    @Override
    double value(double x, double y, double z, double[] g) {
        double w = y + axis;
        double rho = Math.max(1.0e-9 * axis, Math.hypot(x, w));
        double d = rho - axis;
        g[0] = d * x / (rho * r);
        g[1] = d * w / (rho * r);
        g[2] = z / r;
        return (d * d + z * z - r * r) / (2.0 * r);
    }

    @Override
    void hessian(double x, double y, double z, double[] h) {
        double w = y + axis;
        double rho = Math.hypot(x, w);
        double c = x / rho, s = w / rho;
        double t = (rho - axis) / rho;
        h[0] = (c * c + t * s * s) / r;
        h[1] = (s * s + t * c * c) / r;
        h[2] = 1.0 / r;
        h[3] = (1.0 - t) * c * s / r;
        h[4] = 0.0;
        h[5] = 0.0;
    }

    @Override
    void getReference(double x, double y, double z, double[] d) {
        double w = y + axis;
        double rho = Math.max(1.0e-9 * axis, Math.hypot(x, w));
        d[0] = w / rho;
        d[1] = -x / rho;
        d[2] = 0.0;
    }

    @Override
    double getMargin(double x, double y, double z) {
        return Math.min(z, axis * (half - Math.abs(Math.atan2(x, y + axis))));
    }

    @Override
    boolean isUsable(double x, double y, double z, double reach) {
        double limit = Math.min(half + 2.0 * r / axis, (half + Math.PI) / 2.0);
        return z > -0.7 * r && Math.abs(Math.atan2(x, y + axis)) < limit;
    }

    @Override
    public double[] getPoint(double u, double v) {
        double f = half * clamp(u), t = Math.PI / 2.0 * (1.0 - clamp(v));
        double rho = axis + r * Math.cos(t);
        return new double[]{rho * Math.sin(f), rho * Math.cos(f) - axis, r * Math.sin(t)};
    }

    @Override
    public double[] getCoordinates(double[] p) {
        double rho = Math.hypot(p[0], p[1] + axis);
        return new double[]{clamp(Math.atan2(p[0], p[1] + axis) / half),
            clamp(1.0 - Math.atan2(p[2], rho - axis) / (Math.PI / 2.0))};
    }

    @Override
    public double getSize() {
        return Math.max(2.0 * half * (axis + r), Math.PI * r);
    }

    @Override
    double getSmallestRadius() {
        return r;
    }
}
