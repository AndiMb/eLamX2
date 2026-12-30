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
package de.elamx.clt.cutout;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.core.RawResult;
import de.elamx.core.RawQuantity;
import de.elamx.laminate.DefaultMaterial;
import org.junit.Test;

/** Prüfwerte aus einer unabhängigen Lösung des Randwertproblems durch Kollokation am Lochrand. */
public class NotchStrengthTest {

    private static final double[] QUASI_ISOTROPIC = {0.0, 45.0, -45.0, 90.0, 90.0, -45.0, 45.0, 0.0};
    private static final double[] CROSS_PLY = {0.0, 90.0, 90.0, 0.0};

    static CLT_Laminate t300(double... angles) {
        return Sample.laminate(new DefaultMaterial("t300", "T300/5208", 181000.0, 10300.0, 0.28, 7170.0, 1.6e-9, false), angles);
    }

    private static CutoutInput input(double diameter, NotchInput.Method method, double distance) {
        CutoutInput input = new CutoutInput(new CircularCutoutGeometry("Kreis", diameter), 100.0, 0.0, 0.0, 0.0, 0.0, 0.0, 91);
        input.getNotch().set(NotchQuantity.STRENGTH, 500.0);
        input.getNotch().setMethod(method);
        input.getNotch().set(NotchQuantity.DISTANCE, distance);
        return input;
    }

    @Test
    public void stressConcentrationAtTheEdge() {
        CLT_Laminate ud = Sample.laminate(new DefaultMaterial("ud", "UD", 140000.0, 10000.0, 0.3, 5000.0, 1.6e-9, false), 0.0, 0.0);
        assertEquals(6.9062098, new HoleStress(ud).getStress(1.0), 1.0e-6);
        assertEquals(4.9150485, new HoleStress(t300(CROSS_PLY)).getStress(1.0), 1.0e-6);
        assertEquals(3.0, new HoleStress(t300(QUASI_ISOTROPIC)).getStress(1.0), 1.0e-6);
        assertEquals(3.0, new HoleStress(Sample.aluminium()).getStress(1.0), 1.0e-6);
    }

    @Test
    public void stressAheadOfTheHole() {
        double[] distances = {0.5, 1.0, 1.5, 3.0};
        double[][] expected = {{2.177010, 1.755859, 1.518519, 1.218750}, {2.120742, 1.641405, 1.432955, 1.193867}};
        CLT_Laminate[] laminates = {t300(QUASI_ISOTROPIC), t300(CROSS_PLY)};
        for (int l = 0; l < laminates.length; l++) {
            HoleStress field = new HoleStress(laminates[l]);
            for (int d = 0; d < distances.length; d++) {
                assertEquals(expected[l][d], field.getStress(1.0 + distances[d] / 3.0), 2.0e-6);
            }
        }
    }

    /** Das Feld ist dasselbe wie im vorhandenen Lochrand, auch für ein Laminat ohne Orthotropieachsen. */
    @Test
    public void agreesWithTheEdgeOfTheCutout() {
        CLT_Laminate laminate = t300(30.0, 30.0);
        CutoutResult result = Sample.calc(laminate, Sample.circle(), laminate.getTges(), 0.0, 0.0, 0.0, 0.0, 0.0);
        int top = 180; // 90 Grad
        assertEquals(90.0, result.getAlpha()[top], 1.0e-9);
        assertEquals(result.getNxx()[top] / laminate.getTges(), new HoleStress(laminate).getStress(1.0), 1.0e-9);
    }

    /** Das Kriterium wertet nur bei 90 Grad aus; liegt die Spitze woanders, muss das Ergebnis es sagen. */
    @Test
    public void warnsIfTheStressPeakIsElsewhere() {
        double[][] angles = {{30.0, 30.0}, {45.0, -45.0, -45.0, 45.0}, {60.0, 60.0}, QUASI_ISOTROPIC, {0.0, 0.0, 45.0, -45.0, -45.0, 45.0, 0.0, 0.0}};
        double[] factors = {2.338, 1.646, 1.268, 1.0, 1.0};
        double[] places = {114.8, 53.5, 157.3, 90.0, 90.0};
        DefaultMaterial material = new DefaultMaterial("cfk", "CFK", 141000.0, 9340.0, 0.35, 4500.0, 1.7e-9, false);
        for (int i = 0; i < angles.length; i++) {
            for (double load : new double[]{100.0, -100.0}) {
                CutoutInput input = input(6.0, NotchInput.Method.PSC, 1.0);
                input.setNXX(load);
                RawResult raw = NotchStrength.calc(Sample.laminate(material, angles[i]), input).raw();
                assertEquals(factors[i], value(raw, "notch.peak_factor"), 6.0e-4);
                assertEquals(places[i], value(raw, "notch.peak_angle"), 0.06);
                assertEquals(factors[i] > 1.05, raw.notes().stream().anyMatch(note -> note.contains("90\u00b0")));
            }
        }
    }

    private static double value(RawResult raw, String id) {
        return raw.quantities().stream().filter(quantity -> quantity.id().equals(id)).findFirst().orElseThrow().values()[0][0];
    }

    @Test
    public void averageIsTheIntegralOfTheStress() {
        HoleStress field = new HoleStress(t300(20.0, -50.0, -50.0, 20.0));
        int n = 2000;
        double sum = field.getStress(1.0) + field.getStress(2.0);
        for (int i = 1; i < n; i++) {
            sum += (i % 2 == 0 ? 2.0 : 4.0) * field.getStress(1.0 + (double) i / n);
        }
        assertEquals(sum / (3.0 * n), field.getAverage(2.0), 1.0e-10);
    }

    @Test
    public void strengthRatios() {
        assertEquals(0.5695217, Cutout.calc(t300(QUASI_ISOTROPIC), input(6.0, NotchInput.Method.PSC, 1.0)).getNotch().ratio(), 1.0e-6);
        assertEquals(0.6327884, Cutout.calc(t300(QUASI_ISOTROPIC), input(6.0, NotchInput.Method.ASC, 3.81)).getNotch().ratio(), 1.0e-6);
        assertEquals(0.6126593, Cutout.calc(t300(CROSS_PLY), input(6.0, NotchInput.Method.PSC, 1.016)).getNotch().ratio(), 1.0e-6);
        assertEquals(0.6318078, Cutout.calc(t300(CROSS_PLY), input(6.0, NotchInput.Method.ASC, 3.81)).getNotch().ratio(), 1.0e-6);
    }

    @Test
    public void limitsOfTheHoleSize() {
        CLT_Laminate laminate = t300(CROSS_PLY);
        for (NotchInput.Method method : NotchInput.Method.values()) {
            assertEquals(1.0, NotchStrength.calc(laminate, input(1.0e-6, method, 1.0)).ratio(), 1.0e-6);
            assertEquals(1.0 / 4.9150485, NotchStrength.calc(laminate, input(1.0e7, method, 1.0)).ratio(), 1.0e-5);
        }
    }

    @Test
    public void widthFactor() {
        double[] ratios = {2.0, 3.0, 4.0, 6.0};
        double[] expected = {1.41667, 1.14815, 1.07639, 1.03148};
        for (int i = 0; i < ratios.length; i++) {
            assertEquals(expected[i], NotchStrength.getWidthFactor(6.0, 6.0 * ratios[i]), 5.0e-6);
        }
        assertEquals(1.0, NotchStrength.getWidthFactor(6.0, Double.NaN), 0.0);
        CutoutInput input = input(6.0, NotchInput.Method.PSC, 1.0);
        input.getNotch().set(NotchQuantity.WIDTH, 12.0);
        NotchResult result = NotchStrength.calc(t300(QUASI_ISOTROPIC), input);
        assertEquals(500.0 * 0.5695217 / 1.4166667, result.strength(), 1.0e-4);
        assertEquals(1, result.raw().notes().size());
        // Laminatdicke 1 mm, 100 N/mm
        assertEquals(result.strength() / 100.0, result.reserveFactor(), 1.0e-12);
    }

    @Test
    public void defaultDistances() {
        NotchInput notch = new NotchInput();
        assertEquals(1.0, notch.getDistance(), 0.0);
        notch.setMethod(NotchInput.Method.ASC);
        assertEquals(3.8, notch.getDistance(), 0.0);
        notch.set(NotchQuantity.DISTANCE, 2.0);
        assertEquals(2.0, notch.getDistance(), 0.0);
        for (double value : new double[]{0.0, -1.0, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> notch.set(NotchQuantity.DISTANCE, value));
        }
    }

    @Test
    public void calibrationReturnsTheDistance() {
        for (NotchInput.Method method : NotchInput.Method.values()) {
            CutoutInput input = input(6.0, method, 1.7);
            input.getNotch().set(NotchQuantity.WIDTH, 30.0);
            CLT_Laminate laminate = t300(CROSS_PLY);
            double measured = NotchStrength.calc(laminate, input).strength();
            assertEquals(1.7, NotchStrength.calibrateDistance(laminate, input, measured), 1.0e-9);
            assertThrows(ArithmeticException.class, () -> NotchStrength.calibrateDistance(laminate, input, 500.0));
            assertThrows(ArithmeticException.class, () -> NotchStrength.calibrateDistance(laminate, input, 50.0));
        }
    }

    @Test
    public void saysWhyThereIsNoStrength() {
        CLT_Laminate laminate = t300(CROSS_PLY);
        CutoutInput unused = new CutoutInput();
        assertNull(Cutout.calc(laminate, unused).getNotch());

        CutoutInput shear = input(6.0, NotchInput.Method.PSC, 1.0);
        shear.setNXY(1.0);
        CutoutInput narrow = input(6.0, NotchInput.Method.PSC, 1.0);
        narrow.getNotch().set(NotchQuantity.WIDTH, 6.0);
        CutoutInput square = new CutoutInput(Sample.square(), 1.0, 0.0, 0.0, 0.0, 0.0, 0.0, 91);
        square.getNotch().set(NotchQuantity.STRENGTH, 500.0);
        for (NotchResult result : new NotchResult[]{Cutout.calc(laminate, shear).getNotch(), Cutout.calc(laminate, narrow).getNotch(),
            Cutout.calc(laminate, square).getNotch(), Cutout.calc(t300(0.0, 90.0), input(6.0, NotchInput.Method.PSC, 1.0)).getNotch()}) {
            assertNotNull(result.problem());
            assertTrue(Double.isNaN(result.reserveFactor()));
        }
        CutoutInput unloaded = input(6.0, NotchInput.Method.PSC, 1.0);
        unloaded.setNXX(0.0);
        assertTrue(Double.isNaN(NotchStrength.calc(laminate, unloaded).reserveFactor()));
    }

    @Test
    public void compressionUsesTheAmountOfTheLoad() {
        CutoutInput input = input(6.0, NotchInput.Method.PSC, 1.0);
        input.setNXX(-100.0);
        assertEquals(500.0 * 0.6092342 * 0.5 / 100.0, NotchStrength.calc(t300(CROSS_PLY), input).reserveFactor(), 1.0e-5);
    }

    @Test
    public void inputIsCopiedAndObserved() {
        CutoutInput input = input(6.0, NotchInput.Method.ASC, 2.5);
        CutoutInput copy = input.copy();
        assertEquals(2.5, copy.getNotch().getDistance(), 0.0);
        assertEquals(NotchInput.Method.ASC, copy.getNotch().getMethod());
        int[] events = new int[1];
        input.addPropertyChangeListener(evt -> events[0]++);
        copy.getNotch().set(NotchQuantity.DISTANCE, 9.0);
        assertEquals(0, events[0]);
        input.getNotch().set(NotchQuantity.DISTANCE, 3.0);
        assertEquals(1, events[0]);
    }

    @Test
    public void rawDataContainEveryStep() {
        String[] ids = Cutout.calc(t300(CROSS_PLY), input(6.0, NotchInput.Method.PSC, 1.0)).getNotch().raw().quantities().stream().map(RawQuantity::id).toArray(String[]::new);
        assertArrayEquals(new String[]{"notch.diameter", "notch.distance_d0", "notch.strength0", "notch.stress", "notch.kt", "notch.peak_factor", "notch.peak_angle", "notch.width_factor", "notch.ratio",
            "notch.sigma_n", "notch.rf", "notch.stress_ahead", "notch.ratio_over_radius"}, ids);
    }
}
