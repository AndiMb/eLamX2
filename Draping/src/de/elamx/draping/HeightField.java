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

/** Fläche z = f(x, y) über einem Rechteck oder einem Kreis. */
abstract class HeightField extends Surface {

    /** Halbe Kantenlängen, beim Kreis beide gleich dem Radius */
    private final double a;
    private final double b;
    private final boolean disc;

    HeightField(double a, double b, boolean disc) {
        this.a = a;
        this.b = b;
        this.disc = disc;
    }

    /** @param d nimmt f, fx, fy, fxx, fxy, fyy auf */
    abstract void height(double x, double y, double[] d);

    @Override
    double value(double x, double y, double z, double[] g) {
        double[] d = new double[6];
        height(x, y, d);
        g[0] = -d[1];
        g[1] = -d[2];
        g[2] = 1.0;
        return z - d[0];
    }

    @Override
    void hessian(double x, double y, double z, double[] h) {
        double[] d = new double[6];
        height(x, y, d);
        h[0] = -d[3];
        h[1] = -d[5];
        h[2] = 0.0;
        h[3] = -d[4];
        h[4] = 0.0;
        h[5] = 0.0;
    }

    @Override
    double getMargin(double x, double y, double z) {
        return disc ? a - Math.hypot(x, y) : Math.min(a - Math.abs(x), b - Math.abs(y));
    }

    @Override
    boolean isUsable(double x, double y, double z, double reach) {
        return getMargin(x, y, z) > -reach * Math.max(a, b);
    }

    @Override
    public double[] getPoint(double u, double v) {
        double[] p = disc ? toDisc(clamp(u), clamp(v)) : new double[]{clamp(u), clamp(v)};
        double[] d = new double[6];
        height(a * p[0], b * p[1], d);
        return new double[]{a * p[0], b * p[1], d[0]};
    }

    @Override
    public double[] getCoordinates(double[] p) {
        return disc ? toSquare(p[0] / a, p[1] / a) : new double[]{clamp(p[0] / a), clamp(p[1] / b)};
    }

    @Override
    public double getSize() {
        return 2.0 * Math.max(a, b);
    }

    /** z = 0 */
    static final class Plane extends HeightField {

        Plane(double length, double width) {
            super(length / 2.0, width / 2.0, false);
        }

        @Override
        void height(double x, double y, double[] d) {
            // Alles null
        }
    }

    /** z = H (1 - r²/R²) */
    static final class Paraboloid extends HeightField {

        private final double height;
        private final double c;

        Paraboloid(double radius, double height) {
            super(radius, radius, true);
            this.height = height;
            c = height / (radius * radius);
        }

        @Override
        void height(double x, double y, double[] d) {
            d[0] = height - c * (x * x + y * y);
            d[1] = -2.0 * c * x;
            d[2] = -2.0 * c * y;
            d[3] = -2.0 * c;
            d[4] = 0.0;
            d[5] = -2.0 * c;
        }
    }

    /** z = x²/(2 Rx) - y²/(2 Ry), so verschoben, dass der tiefste Punkt bei z = 0 liegt */
    static final class Saddle extends HeightField {

        private final double cx;
        private final double cy;
        private final double offset;

        Saddle(double length, double width, double radiusX, double radiusY) {
            super(length / 2.0, width / 2.0, false);
            cx = 1.0 / radiusX;
            cy = 1.0 / radiusY;
            offset = cy * width * width / 8.0;
        }

        @Override
        void height(double x, double y, double[] d) {
            d[0] = offset + (cx * x * x - cy * y * y) / 2.0;
            d[1] = cx * x;
            d[2] = -cy * y;
            d[3] = cx;
            d[4] = 0.0;
            d[5] = -cy;
        }
    }

    /** z = A (1 + cos(2πx/λx) cos(2πy/λy)) */
    static final class Wave extends HeightField {

        private final double amplitude;
        private final double kx;
        private final double ky;

        Wave(double length, double width, double amplitude, double waveX, double waveY) {
            super(length / 2.0, width / 2.0, false);
            this.amplitude = amplitude;
            kx = 2.0 * Math.PI / waveX;
            ky = 2.0 * Math.PI / waveY;
        }

        @Override
        void height(double x, double y, double[] d) {
            double cx = Math.cos(kx * x), sx = Math.sin(kx * x), cy = Math.cos(ky * y), sy = Math.sin(ky * y);
            d[0] = amplitude * (1.0 + cx * cy);
            d[1] = -amplitude * kx * sx * cy;
            d[2] = -amplitude * ky * cx * sy;
            d[3] = -amplitude * kx * kx * cx * cy;
            d[4] = amplitude * kx * ky * sx * sy;
            d[5] = -amplitude * ky * ky * cx * cy;
        }
    }

    /**
     * Eine oder zwei Kugelkuppen, die mit einem Übergangsradius tangential in
     * einen ebenen Flansch laufen. Der Meridian besteht aus zwei Kreisbögen mit
     * gemeinsamer Tangente beim Wandwinkel α. Zwei Kuppen a und b verbindet das
     * glatte Maximum (a + b + √((a - b)² + k²) - k) / 2; dazwischen entsteht ein
     * Sattel, der mit k weicher wird. Es senkt die Kuppen ab, deshalb wird die Höhe
     * danach wieder auf die der einzelnen Kuppel gestreckt.
     */
    static final class Dome extends HeightField {

        private final double radius;
        private final double fillet;
        private final double top;
        private final double inner;
        private final double outer;
        private final double center;
        private final double blend;
        private final double stretch;

        /**
         * @param wallAngle größte Neigung der Wand in Grad
         * @param distance Abstand der beiden Kuppen, 0 für eine einzelne
         * @param blend Ausrundung k des Sattels zwischen zwei Kuppen
         * @param flange Breite des Flansches um den Übergangsradius herum
         */
        Dome(double radius, double fillet, double wallAngle, double distance, double blend, double flange) {
            super((radius + fillet) * Math.sin(Math.toRadians(wallAngle)) + distance / 2.0 + flange,
                    (radius + fillet) * Math.sin(Math.toRadians(wallAngle)) + flange, false);
            this.radius = radius;
            this.fillet = fillet;
            double s = Math.sin(Math.toRadians(wallAngle)), c = Math.cos(Math.toRadians(wallAngle));
            top = (radius + fillet) * (1.0 - c);
            inner = radius * s;
            outer = (radius + fillet) * s;
            center = distance / 2.0;
            this.blend = blend;
            if (distance > 0.0) {
                // Höhe über der Kuppe, zu der auch die andere noch etwas beiträgt
                double[] d = new double[6];
                single(distance, 0.0, d);
                stretch = top / merge(top, d[0]);
            } else {
                stretch = 1.0;
            }
        }

        private double merge(double a, double b) {
            return 0.5 * (a + b + Math.sqrt((a - b) * (a - b) + blend * blend) - blend);
        }

        private void single(double x, double y, double[] d) {
            double r = Math.hypot(x, y);
            if (r >= outer) {
                java.util.Arrays.fill(d, 0.0);
                return;
            }
            // f'(r)/r und f''(r)
            double slope, second;
            if (r < inner) {
                double w = Math.sqrt(radius * radius - r * r);
                d[0] = w + top - radius;
                slope = -1.0 / w;
                second = -radius * radius / (w * w * w);
            } else {
                double t = outer - r;
                double w = Math.sqrt(fillet * fillet - t * t);
                d[0] = fillet - w;
                slope = -t / (w * r);
                second = fillet * fillet / (w * w * w);
            }
            double q = r == 0.0 ? 0.0 : (second - slope) / (r * r);
            d[1] = slope * x;
            d[2] = slope * y;
            d[3] = slope + q * x * x;
            d[4] = q * x * y;
            d[5] = slope + q * y * y;
        }

        @Override
        void height(double x, double y, double[] d) {
            if (center == 0.0) {
                single(x, y, d);
                return;
            }
            double[] b = new double[6];
            single(x - center, y, d);
            single(x + center, y, b);
            double t = d[0] - b[0];
            double s = Math.sqrt(t * t + blend * blend);
            double wa = 0.5 * (1.0 + t / s), wb = 0.5 * (1.0 - t / s), c = 0.5 * blend * blend / (s * s * s);
            double tx = d[1] - b[1], ty = d[2] - b[2];
            d[0] = merge(d[0], b[0]);
            d[1] = wa * d[1] + wb * b[1];
            d[2] = wa * d[2] + wb * b[2];
            d[3] = wa * d[3] + wb * b[3] + c * tx * tx;
            d[4] = wa * d[4] + wb * b[4] + c * tx * ty;
            d[5] = wa * d[5] + wb * b[5] + c * ty * ty;
            for (int i = 0; i < 6; i++) {
                d[i] *= stretch;
            }
        }
    }
}
