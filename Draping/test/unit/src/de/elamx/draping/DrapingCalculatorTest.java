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
import java.util.Random;
import org.junit.Test;

import static org.junit.Assert.*;

public class DrapingCalculatorTest {

    /** Kugel mit R = 100, deren Netz auch unter dem Äquator weiterläuft */
    private static final Surface SPHERE = new Ellipsoid(100.0, 100.0, 100.0, -0.9);

    private static DrapedNet drape(Surface s, double u, double v, double angle, double cells, Fabric fabric) {
        return DrapingCalculator.drape(new DrapingInput(s, u, v, angle, 90.0, s.getSize() / cells, fabric, StartLine.GEODESIC));
    }

    private static double distance(double[] a, double[] b) {
        return Math.sqrt(Math.pow(a[0] - b[0], 2) + Math.pow(a[1] - b[1], 2) + Math.pow(a[2] - b[2], 2));
    }

    // ---- Abwickelbare Flächen ---------------------------------------------

    @Test
    public void planeStaysUnsheared() {
        Surface plane = Body.PLANE.create(400.0, 250.0);
        for (Fabric fabric : Fabric.values()) {
            for (double angle : new double[]{0.0, 27.0, 45.0, -80.0}) {
                DrapedNet net = drape(plane, 0.4, -0.7, angle, 47.0, fabric);
                assertEquals(0.0, net.getMaximumShear(), 1.0e-5);
                assertEquals(0.0, net.getMaximumDeviation(), 1.0e-5);
                assertEquals(1.0, net.getCoverage(), 1.0e-3);
                assertEquals(100000.0, net.getPatternArea(), 100.0);
                assertEquals(1.0, net.getMaximumThicknessFactor(), 1.0e-9);
            }
        }
    }

    /** Zylinder und Kegel sind abwickelbar: Der Scherwinkel verschwindet mit dem Quadrat der Maschenweite. */
    @Test
    public void developableSurfacesConvergeToZeroShear() {
        for (Body body : new Body[]{Body.CYLINDER, Body.CONE}) {
            Surface s = SurfaceTest.create(body);
            for (Fabric fabric : Fabric.values()) {
                double coarse = drape(s, 0.0, 0.0, 30.0, 40.0, fabric).getMaximumShear();
                double fine = drape(s, 0.0, 0.0, 30.0, 80.0, fabric).getMaximumShear();
                assertTrue(body + " " + coarse, coarse < 0.6);
                if (coarse < 1.0e-6) {
                    // Auf dem Zylinder sind alle Maschen kongruent, das Gewebe schert auch mit groben Maschen nicht
                    continue;
                }
                assertEquals(body + " " + fabric + " " + coarse + " " + fine, 4.0, coarse / fine, 1.0);
            }
        }
        // Kette in Achsrichtung: exakt
        DrapedNet net = drape(SurfaceTest.create(Body.CYLINDER), 0.3, 0.2, 0.0, 50.0, Fabric.WOVEN);
        assertEquals(0.0, net.getMaximumShear(), 1.0e-4);
        assertEquals(0.0, net.getMaximumDeviation(), 1.0e-4);
        assertEquals(1.0, net.getCoverage(), 2.0e-3);
    }

    // ---- Kugel ------------------------------------------------------------

    /**
     * Winkel zwischen den Fäden auf der Einheitskugel, wenn Kette und Schuss im Pol
     * auf Großkreisen starten: ω hängt nur von s = u v ab und erfüllt
     * s ω'' + ω' + sin ω = 0 mit ω(0) = π/2 (P. D. Howell, H. Ockendon, J. R.
     * Ockendon: Draping woven sheets, ANZIAM J. 62 (2020) 355, Gl. 49).
     *
     * @return ω an den Stellen k · step
     */
    private static double[] similaritySolution(double step, int count) {
        double[] omega = new double[count];
        // Reihe um s = 0, danach Runge-Kutta
        double s = 1.0e-3;
        double w = Math.PI / 2.0 - s + s * s * s / 18.0;
        double d = -1.0 + s * s / 6.0;
        omega[0] = Math.PI / 2.0;
        int sub = 20;
        for (int k = 1; k < count; k++) {
            double h = (k * step - s) / sub;
            for (int i = 0; i < sub; i++) {
                double k1 = d, l1 = -(d + Math.sin(w)) / s;
                double k2 = d + h / 2 * l1, l2 = -(k2 + Math.sin(w + h / 2 * k1)) / (s + h / 2);
                double k3 = d + h / 2 * l2, l3 = -(k3 + Math.sin(w + h / 2 * k2)) / (s + h / 2);
                double k4 = d + h * l3, l4 = -(k4 + Math.sin(w + h * k3)) / (s + h);
                w += h / 6 * (k1 + 2 * k2 + 2 * k3 + k4);
                d += h / 6 * (l1 + 2 * l2 + 2 * l3 + l4);
                s += h;
            }
            omega[k] = w;
        }
        return omega;
    }

    /** @return größter Fehler des Scherwinkels in Grad gegen die Ähnlichkeitslösung, bis 60° Scherung */
    private static double sphereError(double cells) {
        DrapedNet net = drape(SPHERE, 0.0, 0.0, 0.0, cells, Fabric.WOVEN);
        double h = net.getInput().spacing() / 100.0;
        double step = 0.001;
        double[] exact = similaritySolution(step, 1500);
        double error = 0.0;
        for (int c = 0; c < net.getCellCount(); c++) {
            double s = Math.abs((net.getWarpIndex(c) + 0.5) * (net.getWeftIndex(c) + 0.5)) * h * h / step;
            int k = (int) s;
            if (s < 1400.0) {
                double w = exact[k] + (s - k) * (exact[k + 1] - exact[k]);
                double sign = Math.signum((net.getWarpIndex(c) + 0.5) * (net.getWeftIndex(c) + 0.5));
                error = Math.max(error, Math.abs(net.getShear(c) - sign * (90.0 - Math.toDegrees(w))));
            }
        }
        return error;
    }

    @Test
    public void sphereMatchesSineGordonSolution() {
        double coarse = sphereError(50.0);
        double fine = sphereError(100.0);
        double finest = sphereError(200.0);
        assertTrue("" + coarse, coarse < 0.5);
        assertEquals(coarse + " " + fine, 4.0, coarse / fine, 0.7);
        assertEquals(fine + " " + finest, 4.0, fine / finest, 0.7);
    }

    /**
     * Dieselbe Arbeit: ω wird null bei u = v = 1,3644 in der Höhe z = -0,6847. Das
     * Netz endet schon bei 10°, die letzten Maschen werden bis null fortgesetzt.
     */
    @Test
    public void netOnSphereRunsToThePublishedCusp() {
        DrapedNet net = drape(SPHERE, 0.0, 0.0, 0.0, 200.0, Fabric.WOVEN);
        double h = net.getInput().spacing() / 100.0;
        int k = 0;
        while (net.getCell(k, k) >= 0) {
            k++;
        }
        double[] s = new double[3], z = new double[3], w = new double[3];
        for (int i = 0; i < 3; i++) {
            int c = net.getCell(k - 1 - 2 * i, k - 1 - 2 * i);
            s[i] = Math.pow((k - 0.5 - 2 * i) * h, 2);
            z[i] = (net.getPoint(c, 0.5, 0.5)[2] - 90.0) / 100.0;
            w[i] = 90.0 - net.getShear(c);
        }
        assertEquals(1.3644, Math.sqrt(extrapolate(w, s)), 0.005);
        assertEquals(-0.6847, extrapolate(w, z), 0.01);
    }

    /** @return Wert der Parabel durch drei Punkte bei x = 0 */
    private static double extrapolate(double[] x, double[] y) {
        double sum = 0.0;
        for (int i = 0; i < 3; i++) {
            int a = (i + 1) % 3, b = (i + 2) % 3;
            sum += y[i] * x[a] * x[b] / ((x[i] - x[a]) * (x[i] - x[b]));
        }
        return sum;
    }

    /**
     * Scherwinkel auf der Diagonalen über dem Polwinkel nach K. Kim, T. Suzuki, M.
     * Takatera: Measurements and prediction of fabric surface fitting ability under
     * low tension (Shinshu University), Anhang 1.
     */
    @Test
    public void sphereMatchesPublishedTable() {
        double[][] table = {{5, 24.3}, {10, 34.8}, {15, 43.2}, {20, 50.7}, {25, 57.5}, {30, 63.9}};
        DrapedNet net = drape(SurfaceTest.create(Body.HEMISPHERE), 0.0, 0.0, 0.0, 200.0, Fabric.WOVEN);
        for (double[] row : table) {
            double last = 0.0, lastPolar = 0.0;
            for (int k = 0;; k++) {
                int c = net.getCell(k, k);
                double[] p = net.getPoint(c, 0.5, 0.5);
                double polar = Math.toDegrees(Math.atan2(Math.hypot(p[0], p[1]), p[2]));
                if (net.getShear(c) >= row[0]) {
                    double t = (row[0] - last) / (net.getShear(c) - last);
                    assertEquals(row[1], lastPolar + t * (polar - lastPolar), 0.15);
                    break;
                }
                last = net.getShear(c);
                lastPolar = polar;
            }
        }
    }

    /** Auf der Kugel ist der ebene Schnitt durch die Normale ein Großkreis, auf dem Zylinder schräg zur Achse nicht. */
    @Test
    public void sectionsAreGeodesicOnlyOnTheSphere() {
        for (Body body : new Body[]{Body.HEMISPHERE, Body.CYLINDER}) {
            Surface s = SurfaceTest.create(body);
            double geodesic = drape(s, 0.2, 0.3, 30.0, 60.0, Fabric.WOVEN).getMaximumShear();
            DrapingInput input = new DrapingInput(s, 0.2, 0.3, 30.0, 90.0, s.getSize() / 60.0, Fabric.WOVEN, StartLine.SECTION);
            double section = DrapingCalculator.drape(input).getMaximumShear();
            if (body == Body.HEMISPHERE) {
                assertEquals(geodesic, section, 1.0e-4);
            } else {
                assertTrue("" + section, section > 5.0);
            }
        }
    }

    // ---- Eigenschaften des Netzes auf allen Flächen --------------------------

    @Test
    public void edgesHaveTheMeshSize() {
        for (Body body : Body.values()) {
            DrapedNet net = drape(SurfaceTest.create(body), 0.3, -0.2, 20.0, 50.0, Fabric.WOVEN);
            double h = net.getInput().spacing();
            double[] g = new double[3];
            assertTrue(body.name(), net.getCellCount() > 100);
            for (int c = 0; c < net.getCellCount(); c++) {
                double[] p = net.getPoint(c, 0, 0);
                assertEquals(h, distance(p, net.getPoint(c, 1, 0)), 1.0e-9 * h);
                assertEquals(h, distance(p, net.getPoint(c, 0, 1)), 1.0e-9 * h);
                assertEquals(h, distance(net.getPoint(c, 1, 1), net.getPoint(c, 1, 0)), 1.0e-9 * h);
                assertEquals(0.0, net.getInput().surface().value(p[0], p[1], p[2], g), 1.0e-7);
            }
        }
    }

    /**
     * Für Fischnetze mit unendlich feinen Maschen gilt ∂²ω/∂u∂v = -K sin ω. Die
     * Abweichung des Netzes davon muss mit der Maschenweite verschwinden.
     */
    @Test
    public void netsObeyTheCurvatureEquation() {
        for (Body body : new Body[]{Body.HEMISPHERE, Body.ELLIPSOID, Body.PARABOLOID, Body.SADDLE, Body.PIPE_BEND, Body.WAVE}) {
            Surface s = SurfaceTest.create(body);
            double coarse = curvatureResidual(drape(s, 0.1, 0.2, 25.0, 50.0, Fabric.WOVEN));
            double fine = curvatureResidual(drape(s, 0.1, 0.2, 25.0, 100.0, Fabric.WOVEN));
            assertTrue(body + " " + coarse, coarse < 0.02);
            assertTrue(body + " " + coarse + " " + fine, fine < coarse / 3.0);
        }
    }

    /** @return mittlere Abweichung im Verhältnis zur mittleren Größe von K sin ω */
    private static double curvatureResidual(DrapedNet net) {
        double h = net.getInput().spacing();
        double sum = 0.0, scale = 0.0;
        for (int c = 0; c < net.getCellCount(); c++) {
            int i = net.getWarpIndex(c), j = net.getWeftIndex(c);
            int e = net.getCell(i + 1, j), n = net.getCell(i, j + 1), ne = net.getCell(i + 1, j + 1);
            if (e < 0 || n < 0 || ne < 0) {
                continue;
            }
            // ω = 90° - γ
            double mixed = -Math.toRadians(net.getShear(ne) - net.getShear(e) - net.getShear(n) + net.getShear(c)) / (h * h);
            double omega = Math.toRadians(90.0 - 0.25 * (net.getShear(ne) + net.getShear(e) + net.getShear(n) + net.getShear(c)));
            double k = net.getInput().surface().getGaussianCurvature(net.getPoint(c, 1, 1));
            sum += Math.abs(mixed + k * Math.sin(omega));
            scale += Math.abs(k * Math.sin(omega));
        }
        return sum / scale;
    }

    /** Mittiger Start auf Körpern mit zwei Symmetrieebenen: Alle vier Viertel sind gleich. */
    @Test
    public void netIsSymmetric() {
        for (Body body : new Body[]{Body.HEMISPHERE, Body.ELLIPSOID, Body.PARABOLOID, Body.SADDLE, Body.WAVE, Body.DOME, Body.DOUBLE_DOME, Body.CYLINDER}) {
            DrapedNet net = drape(SurfaceTest.create(body), 0.0, 0.0, 0.0, 41.0, Fabric.WOVEN);
            for (int c = 0; c < net.getCellCount(); c++) {
                int i = net.getWarpIndex(c), j = net.getWeftIndex(c);
                int other = net.getCell(-1 - i, j);
                int opposite = net.getCell(-1 - i, -1 - j);
                if (other >= 0 && opposite >= 0) {
                    assertEquals(body.name(), net.getShear(c), -net.getShear(other), 1.0e-3);
                    assertEquals(body.name(), net.getShear(c), net.getShear(opposite), 1.0e-3);
                }
            }
        }
    }

    /** Ein schräger Fadenwinkel: Auf der Ebene bleibt er erhalten, die Dicke bezieht sich auf ihn. */
    @Test
    public void weaveAngleIsKept() {
        Surface plane = SurfaceTest.create(Body.PLANE);
        DrapedNet net = DrapingCalculator.drape(new DrapingInput(plane, 0.0, 0.0, 10.0, 60.0, 6.0, Fabric.WOVEN, StartLine.GEODESIC));
        assertEquals(0.0, net.getMaximumShear(), 1.0e-5);
        assertEquals(0.0, net.getMaximumDeviation(), 1.0e-5);
        assertEquals(1.0, net.getCoverage(), 1.0e-3);
        assertEquals(1.0, net.getMaximumThicknessFactor(), 1.0e-6);
        assertEquals(plane.getArea(), net.getPatternArea(), 100.0);
    }

    @Test
    public void thicknessFollowsShear() {
        DrapedNet net = drape(SurfaceTest.create(Body.HEMISPHERE), 0.0, 0.0, 0.0, 60.0, Fabric.WOVEN);
        for (int c = 0; c < net.getCellCount(); c++) {
            assertEquals(1.0 / Math.cos(Math.toRadians(net.getShear(c))), net.getThicknessFactor(c), 1.0e-6);
        }
        assertTrue(net.getMaximumThicknessFactor() > 1.5);
        // Gleiches Volumen: Zuschnitt = Summe aus Fläche mal Dicke
        double volume = 0.0;
        for (int c = 0; c < net.getCellCount(); c++) {
            volume += net.getArea(c) * net.getThicknessFactor(c);
        }
        assertEquals(net.getPatternArea(), volume, 2.0e-3 * volume);
    }

    @Test
    public void netCoversTheBody() {
        for (Body body : Body.values()) {
            for (double angle : new double[]{0.0, 30.0}) {
                double coverage = drape(SurfaceTest.create(body), 0.0, 0.0, angle, 60.0, Fabric.WOVEN).getCoverage();
                assertTrue(body + " " + angle + " " + coverage, coverage > 0.98);
            }
        }
        // Von der Ecke aus erreicht es auch schräg die gegenüberliegende
        Surface plane = SurfaceTest.create(Body.PLANE), cylinder = Body.CYLINDER.create(300.0, 100.0, 90.0);
        for (double angle : new double[]{0.0, 20.0, 45.0}) {
            double coverage = drape(plane, 1.0, 1.0, angle, 60.0, Fabric.WOVEN).getCoverage();
            assertTrue(angle + " " + coverage, coverage > 0.98);
        }
        for (double angle : new double[]{0.0, 20.0}) {
            double coverage = drape(cylinder, 1.0, 1.0, angle, 60.0, Fabric.WOVEN).getCoverage();
            assertTrue(angle + " " + coverage, coverage > 0.98);
        }
        // Grenze des Verfahrens: Unter 45° bräuchte die Startlinie mehr Überstand,
        // als der geschlossene Zylinder ohne Überlappung hergibt. Der Rest bleibt unbedeckt.
        double coverage = drape(cylinder, 1.0, 1.0, 45.0, 60.0, Fabric.WOVEN).getCoverage();
        assertTrue("" + coverage, coverage > 0.94 && coverage < 0.98);
    }

    // ---- UD ---------------------------------------------------------------

    /**
     * Auf der Kugel sind die Parallelen zu einem Großkreis Breitenkreise. Mit der
     * Breite n und der Länge s der Querlinien ist die Bogenlänge s cos n, der
     * Schiebewinkel also tan γ = -s sin n.
     */
    @Test
    public void unidirectionalPlyOnSphere() {
        double coarse = unidirectionalError(50.0), fine = unidirectionalError(100.0);
        assertTrue("" + coarse, coarse < 0.1);
        assertTrue(coarse + " " + fine, fine < coarse / 3.0);
    }

    private static double unidirectionalError(double cells) {
        DrapedNet net = drape(SurfaceTest.create(Body.HEMISPHERE), 0.0, 0.0, 0.0, cells, Fabric.UNIDIRECTIONAL);
        double h = net.getInput().spacing() / 100.0;
        double error = 0.0;
        for (int c = 0; c < net.getCellCount(); c++) {
            double s = (net.getWarpIndex(c) + 0.5) * h, n = (net.getWeftIndex(c) + 0.5) * h;
            error = Math.max(error, Math.abs(net.getShear(c) - Math.toDegrees(Math.atan(-s * Math.sin(n)))));
        }
        assertEquals(1.0, net.getCoverage(), 0.02);
        return error;
    }

    /** Einfache Scherung: Fläche und Faserabstand bleiben erhalten. */
    @Test
    public void unidirectionalPlyKeepsItsArea() {
        for (Body body : Body.values()) {
            DrapedNet net = drape(SurfaceTest.create(body), 0.1, 0.1, 15.0, 60.0, Fabric.UNIDIRECTIONAL);
            assertTrue(body + " " + net.getCoverage(), net.getCoverage() > 0.6);
            assertEquals(body.name(), net.getCoveredArea(), net.getPatternArea(), 0.02 * net.getCoveredArea());
            assertEquals(1.0, net.getMaximumThicknessFactor(), 0.0);
            assertTrue(Double.isNaN(net.getWeftDeviation(0)));
        }
    }

    // ---- Robustheit -------------------------------------------------------

    @Test
    public void extremeInputEndsCleanly() {
        Random random = new Random(20261229);
        for (Body body : Body.values()) {
            for (int k = 0; k < 120; k++) {
                double[] v = body.getInitialValues();
                for (int i = 0; i < v.length; i++) {
                    Body.Parameter p = body.getParameters().get(i);
                    int choice = random.nextInt(4);
                    v[i] = choice == 0 ? p.minimum() : choice == 1 ? p.maximum() : p.minimum() + random.nextDouble() * (p.maximum() - p.minimum());
                }
                Surface s = body.create(v);
                double[] start = new double[2];
                for (int i = 0; i < 2; i++) {
                    start[i] = random.nextInt(3) == 0 ? (random.nextBoolean() ? 1.0 : -1.0) : 2.0 * random.nextDouble() - 1.0;
                }
                double largest = DrapingInput.getMaximumSpacing(s);
                double spacing = k % 10 == 0 ? DrapingInput.getMinimumSpacing(s) : largest * (1.0 - 0.8 * random.nextDouble());
                DrapingInput input = new DrapingInput(s, start[0], start[1], 360.0 * random.nextDouble() - 180.0,
                        30.0 + 120.0 * random.nextDouble(), Math.max(spacing, DrapingInput.getMinimumSpacing(s)), Fabric.values()[k % 2], StartLine.values()[k / 2 % 2]);
                check(body + " " + Arrays.toString(v) + " " + input, DrapingCalculator.drape(input));
            }
        }
    }

    private static void check(String message, DrapedNet net) {
        for (int c = 0; c < net.getCellCount(); c++) {
            double[] p = net.getPoint(c, 0.5, 0.5);
            assertTrue(message, Double.isFinite(p[0] + p[1] + p[2] + net.getShear(c) + net.getWarpDeviation(c) + net.getArea(c)
                    + net.getThicknessFactor(c) + net.getPatternPoint(c, 1, 1)[0]));
            assertTrue(message, Math.abs(net.getShear(c)) < 140.0);
        }
        assertTrue(message, Double.isFinite(net.getMaximumShear() + net.getMeanShear() + net.getMeanDeviation() + net.getMaximumThicknessFactor()));
        // Kein Stoff liegt doppelt; sehr grobe Maschen schneiden enge Rundungen ab
        double limit = net.getInput().surface().getSize() / net.getInput().spacing() > 30.0 ? 1.05 : 1.3;
        assertTrue(net.getCoveredArea() / net.getInput().surface().getArea() + " " + message,
                net.getCoveredArea() < limit * net.getInput().surface().getArea());
        if (net.getCellCount() > 0) {
            int c = net.getCellCount() / 2;
            double[] o = net.getOutline(c);
            double x = 0.0, y = 0.0;
            for (int k = 0; k < o.length; k += 2) {
                x += 2.0 * o[k] / o.length;
                y += 2.0 * o[k + 1] / o.length;
            }
            double[] q = net.getPatternPoint(c, x, y);
            if (net.getInput().fabric() == Fabric.WOVEN) {
                assertEquals(message, c, net.findCell(q[0], q[1]));
            }
        }
    }

    @Test
    public void wrapKeepsFibreDirection() {
        assertEquals(-5.0, DrapedNet.wrap(175.0), 1.0e-12);
        assertEquals(90.0, DrapedNet.wrap(-90.0), 1.0e-12);
        assertEquals(45.0, DrapedNet.wrap(-135.0), 1.0e-12);
        assertEquals(0.0, DrapedNet.wrap(360.0), 1.0e-12);
    }
}
