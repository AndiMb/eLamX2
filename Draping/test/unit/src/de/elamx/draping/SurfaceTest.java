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

import java.util.Random;
import org.junit.Test;

import static org.junit.Assert.*;

public class SurfaceTest {

    private static final double[] SAMPLES = {-0.93, -0.51, -0.17, 0.0, 0.33, 0.71, 0.97};

    static Surface create(Body body) {
        return body.create(body.getInitialValues());
    }

    /** Punkte liegen auf der Fläche und im Bauteil, die Koordinaten führen zurück. */
    @Test
    public void pointsLieOnTheSurface() {
        for (Body body : Body.values()) {
            Surface s = create(body);
            double[] g = new double[3];
            for (double u : SAMPLES) {
                for (double v : SAMPLES) {
                    double[] p = s.getPoint(u, v);
                    assertEquals(body + " " + u + " " + v, 0.0, s.value(p[0], p[1], p[2], g), 1.0e-10 * s.getSize());
                    assertTrue(body.name(), s.getMargin(p[0], p[1], p[2]) > 0.0);
                    assertTrue(body.name(), s.isUsable(p[0], p[1], p[2], 0.5));
                    double[] c = s.getCoordinates(p);
                    assertEquals(body.name(), u, c[0], 1.0e-7);
                    assertEquals(body.name(), v, c[1], 1.0e-7);
                }
            }
        }
    }

    /** Gradient und zweite Ableitungen gegen Differenzenquotienten */
    @Test
    public void derivativesAreExact() {
        for (Body body : Body.values()) {
            Surface s = create(body);
            double e = 1.0e-4;
            double[] g = new double[3], a = new double[3], b = new double[3], h = new double[6];
            for (double u : SAMPLES) {
                for (double v : SAMPLES) {
                    double[] p = s.getPoint(u, v);
                    s.value(p[0], p[1], p[2], g);
                    s.hessian(p[0], p[1], p[2], h);
                    double[][] full = {{h[0], h[3], h[4]}, {h[3], h[1], h[5]}, {h[4], h[5], h[2]}};
                    for (int k = 0; k < 3; k++) {
                        double[] x = p.clone();
                        x[k] += e;
                        double up = s.value(x[0], x[1], x[2], a);
                        x[k] -= 2.0 * e;
                        double down = s.value(x[0], x[1], x[2], b);
                        assertEquals(body + " " + u + " " + v, g[k], (up - down) / (2.0 * e), 1.0e-5);
                        for (int m = 0; m < 3; m++) {
                            assertEquals(body + " " + u + " " + v, full[k][m], (a[m] - b[m]) / (2.0 * e), 1.0e-5);
                        }
                    }
                }
            }
        }
    }

    @Test
    public void curvatureMatchesKnownValues() {
        for (double u : SAMPLES) {
            for (double v : SAMPLES) {
                assertEquals(0.0, curvature(Body.PLANE, u, v), 1.0e-15);
                assertEquals(0.0, curvature(Body.CYLINDER, u, v), 1.0e-15);
                assertEquals(0.0, curvature(Body.CONE, u, v), 1.0e-15);
                assertEquals(1.0e-4, curvature(Body.HEMISPHERE, u, v), 1.0e-14);
                // Torus: cos θ / (r (R + r cos θ))
                double c = Math.cos(Math.PI / 2.0 * (1.0 - v));
                assertEquals(c / (70.0 * (200.0 + 70.0 * c)), curvature(Body.PIPE_BEND, u, v), 1.0e-14);
            }
        }
        // Scheitel: Produkt der Hauptkrümmungen
        assertEquals(-1.0 / (250.0 * 250.0), curvature(Body.SADDLE, 0.0, 0.0), 1.0e-14);
        assertEquals(Math.pow(2.0 * 80.0 / (150.0 * 150.0), 2), curvature(Body.PARABOLOID, 0.0, 0.0), 1.0e-14);
        assertEquals(Math.pow(70.0 / (160.0 * 160.0), 1) * (70.0 / (100.0 * 100.0)), curvature(Body.ELLIPSOID, 0.0, 0.0), 1.0e-14);
        assertEquals(1.0e-4, curvature(Body.DOME, 0.0, 0.0), 1.0e-14);
    }

    private static double curvature(Body body, double u, double v) {
        Surface s = create(body);
        return s.getGaussianCurvature(s.getPoint(u, v));
    }

    @Test
    public void areaMatchesKnownValues() {
        assertEquals(90000.0, create(Body.PLANE).getArea(), 1.0e-6);
        assertEquals(Math.PI * 100.0 * 300.0, create(Body.CYLINDER).getArea(), 10.0);
        assertEquals(2.0 * Math.PI * 1.0e4, create(Body.HEMISPHERE).getArea(), 20.0);
        // Obere Hälfte des Torus-Ausschnitts
        assertEquals(Math.PI / 2.0 * 200.0 * Math.PI * 70.0, create(Body.PIPE_BEND).getArea(), 20.0);
        assertEquals(Math.PI * (50.0 + 130.0) / 2.0 * Math.hypot(300.0, 80.0), create(Body.CONE).getArea(), 10.0);
    }

    /** Die Kreisbögen des Meridians treffen sich ohne Knick, der Flansch ist eben. */
    @Test
    public void domeIsSmooth() {
        Surface s = create(Body.DOME);
        double sin = Math.sin(Math.toRadians(70.0));
        double[] a = new double[3], b = new double[3];
        for (double r : new double[]{100.0 * sin, 125.0 * sin}) {
            double x = 1.0e-7;
            double d = s.value(r - x, 0.0, 0.0, a) - s.value(r + x, 0.0, 0.0, b);
            assertEquals(0.0, d, 1.0e-6);
            assertArrayEquals(a, b, 1.0e-4);
        }
        assertEquals(125.0 * (1.0 - Math.cos(Math.toRadians(70.0))), s.getPoint(0.0, 0.0)[2], 1.0e-9);
        assertEquals(0.0, s.getPoint(1.0, 1.0)[2], 0.0);
    }

    @Test
    public void limitsAreChecked() {
        for (Body body : Body.values()) {
            Random random = new Random(1);
            double[] v = body.getInitialValues();
            v[random.nextInt(v.length)] = Double.NaN;
            assertThrows(IllegalArgumentException.class, () -> body.create(v));
            assertThrows(IllegalArgumentException.class, () -> body.create());
        }
        Surface s = create(Body.PLANE);
        assertThrows(IllegalArgumentException.class, () -> new DrapingInput(s, 0, 0, 0, 90, 0.01, Fabric.WOVEN, StartLine.GEODESIC));
        assertThrows(IllegalArgumentException.class, () -> new DrapingInput(s, 1.1, 0, 0, 90, 5, Fabric.WOVEN, StartLine.GEODESIC));
        assertThrows(IllegalArgumentException.class, () -> new DrapingInput(s, 0, 0, 0, 10, 5, Fabric.WOVEN, StartLine.GEODESIC));
    }
}
