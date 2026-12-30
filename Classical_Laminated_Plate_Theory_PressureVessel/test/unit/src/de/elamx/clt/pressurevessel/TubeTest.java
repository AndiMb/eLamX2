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
package de.elamx.clt.pressurevessel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.pressurevessel.TubeBuckling.Load;
import de.elamx.clt.pressurevessel.TubeBuckling.Mode;
import de.elamx.clt.pressurevessel.TubeResult.Kind;
import de.elamx.clt.pressurevessel.TubeResult.Share;
import de.elamx.clt.pressurevessel.optimization.MinimalReserveFactorImplementation;
import de.elamx.core.RawQuantity;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.failure.Puck;
import org.junit.Test;

/** Prüfwerte aus der Spezifikation und aus einer eigenen Ritz-Rechnung in Python mit komplexen Matrizen. */
public class TubeTest {

    private static final double[] QUASI_ISOTROPIC = {0.0, 45.0, -45.0, 90.0};
    private static final double[] EXAMPLE = {45.0, -45.0, 0.0, 90.0};

    private static DefaultMaterial createMaterial(double e1, double e2, double nu, double g) {
        DefaultMaterial material = new DefaultMaterial("m", "m", e1, e2, nu, g, 1.6E-9, false);
        material.setRParTen(1500.0);
        material.setRParCom(1500.0);
        material.setRNorTen(40.0);
        material.setRNorCom(246.0);
        material.setRShear(68.0);
        material.putAdditionalValue(Puck.PSPD, 0.3);
        material.putAdditionalValue(Puck.PSPZ, 0.35);
        material.putAdditionalValue(Puck.A0, 0.5);
        material.putAdditionalValue(Puck.LAMBDA_MIN, 0.5);
        return material;
    }

    private static Laminat createLaminat(DefaultMaterial material, double thickness, boolean symmetric, double... angles) {
        Laminat laminat = new Laminat("l", "l", false);
        for (double angle : angles) {
            laminat.addLayer(new DataLayer("", "", material, angle, thickness));
        }
        laminat.setSymmetric(symmetric);
        return laminat;
    }

    private static CLT_Laminate createLaminate(boolean symmetric, double... angles) {
        return new CLT_Laminate(createLaminat(createMaterial(181000.0, 10300.0, 0.28, 7170.0), 0.125, symmetric, angles));
    }

    private static CLT_Laminate createIsotropic() {
        return new CLT_Laminate(createLaminat(createMaterial(70000.0, 70000.0, 0.3, 35000.0 / 1.3), 1.0, false, 0.0));
    }

    private static TubeBuckling buckling(CLT_Laminate laminate, double r, double length) {
        return new TubeBuckling(Tube.getCentered(laminate), r, length);
    }

    private static void assertRelative(double expected, double actual, double tolerance) {
        assertEquals(expected, actual, tolerance * Math.abs(expected));
    }

    private static PressureVesselInput createInput(double r, double length, double force, double moment, double torque, double pressure) {
        PressureVesselInput input = new PressureVesselInput();
        input.setRadius(r);
        input.setPressure(pressure);
        input.getTube().set(TubeQuantity.LENGTH, length);
        input.getTube().set(TubeQuantity.AXIAL_FORCE, force);
        input.getTube().set(TubeQuantity.BENDING_MOMENT, moment);
        input.getTube().set(TubeQuantity.TORQUE, torque);
        return input;
    }

    private static double[][] raw(TubeResult result, String id) {
        return result.raw().quantities().stream().filter(q -> q.id().equals(id)).map(RawQuantity::values).findFirst().orElseThrow();
    }

    private static Share share(TubeResult result, Kind kind) {
        return result.shares().stream().filter(s -> s.kind() == kind).findFirst().orElseThrow();
    }

    /** Ohne die Kopplungen 16 und 26, wie in der Spezifikation */
    @Test
    public void uncoupledValues() {
        TubeBuckling isotropic = buckling(createIsotropic(), 250.0, 500.0);
        Mode axial = isotropic.uncoupled(Load.AXIAL);
        assertRelative(165.3270, axial.load(), 1.0E-6);
        assertEquals(2, axial.axial());
        assertEquals(9, axial.circumferential());
        assertRelative(0.034006, isotropic.uncoupled(Load.LATERAL).load(), 2.0E-5);
        assertRelative(0.033342, isotropic.uncoupled(Load.HYDROSTATIC).load(), 2.0E-5);
        assertRelative(211.94, buckling(createLaminate(true, QUASI_ISOTROPIC), 25.0, 1000.0).uncoupled(Load.AXIAL).load(), 3.0E-5);
        assertRelative(77.37, buckling(createLaminate(true, 45.0, -45.0, 45.0, -45.0), 25.0, 1000.0).uncoupled(Load.AXIAL).load(), 1.0E-4);
        Mode example = buckling(createLaminate(true, EXAMPLE), 50.0, 1000.0).uncoupled(Load.AXIAL);
        assertRelative(472.106, example.load(), 2.0E-6);
        assertEquals(2, example.axial());
        assertEquals(2, example.circumferential());
    }

    /** Ohne Kopplungen liefern beide Wege dasselbe. */
    @Test
    public void bothWaysAgreeWithoutCouplings() {
        for (Load load : new Load[]{Load.AXIAL, Load.LATERAL, Load.HYDROSTATIC}) {
            TubeBuckling isotropic = buckling(createIsotropic(), 250.0, 500.0);
            Mode mode = isotropic.critical(load);
            assertRelative(isotropic.uncoupled(load).load(), mode.load(), 1.0E-7);
            assertEquals(isotropic.uncoupled(load).axial(), mode.axial());
            assertEquals(isotropic.uncoupled(load).circumferential(), mode.circumferential());
            TubeBuckling crossPly = buckling(createLaminate(false, 0.0, 0.0, 0.0, 0.0, 90.0, 90.0, 90.0, 90.0), 50.0, 300.0);
            assertRelative(crossPly.uncoupled(load).load(), crossPly.critical(load).load(), 2.0E-3);
        }
    }

    /** Vernachlässigt lägen die Kopplungen auf der unsicheren Seite, bei unausgeglichenen Laminaten bis zu 45 %. */
    @Test
    public void couplingsReduceTheBucklingLoad() {
        TubeBuckling example = buckling(createLaminate(true, EXAMPLE), 50.0, 1000.0);
        assertRelative(470.08, example.critical(Load.AXIAL).load(), 1.0E-4);
        double[] unbalanced = {20.0, 20.0, 20.0, 20.0, 20.0, 20.0, 20.0, 20.0};
        TubeBuckling tube = buckling(createLaminate(false, unbalanced), 50.0, 300.0);
        assertRelative(461.89, tube.uncoupled(Load.AXIAL).load(), 1.0E-4);
        assertRelative(258.752, tube.critical(Load.AXIAL).load(), 1.0E-3);
        TubeBuckling antisymmetric = buckling(createLaminate(false, 45.0, 45.0, 45.0, 45.0, -45.0, -45.0, -45.0, -45.0), 50.0, 300.0);
        assertRelative(422.90, antisymmetric.uncoupled(Load.AXIAL).load(), 1.0E-4);
        // Ein kürzeres Stück wäre hier fast 2 % weicher; Vergleichswert aus ring_elements.py
        assertRelative(288.296, antisymmetric.critical(Load.AXIAL).load(), 1.0E-3);
        assertRelative(0.220960, antisymmetric.critical(Load.LATERAL).load(), 1.0E-3);
    }

    @Test
    public void limitsOfLongTubes() {
        // Ring unter Außendruck: p·r³/D = 3
        CLT_Laminate laminate = createIsotropic();
        double d = 70000.0 / (12.0 * 0.91);
        assertRelative(3.0, buckling(laminate, 100.0, 100000.0).critical(Load.LATERAL).load() * 1.0E6 / d, 1.0E-3);
        // Knicken nach Euler: N = π²·E·r²/(2·L²)·t
        double euler = Math.PI * Math.PI * 70000.0 * 25.0 * 25.0 / (2.0 * 2000.0 * 2000.0);
        assertRelative(euler, buckling(laminate, 25.0, 2000.0).critical(Load.AXIAL).load(), 5.0E-3);
        // Torsion sehr langer Rohre nach Timoshenko: τ = E/(3·√2·(1−ν²)^0,75)·(t/r)^1,5
        double torsion = 70000.0 / (3.0 * Math.sqrt(2.0) * Math.pow(0.91, 0.75)) * 1.0E-3;
        double actual = buckling(laminate, 100.0, 20000.0).critical(Load.TORSION_POSITIVE).load();
        assertTrue("" + actual, actual > torsion);
        // Die gelenkigen Ränder heben die Last bei L/r = 200 noch um 2 %; Vergleichswert aus ring_elements.py
        assertRelative(18.0745, actual, 2.0E-3);
    }

    /** Kleine Beulen eines langen Rohres brauchen nicht beliebig viele Glieder. */
    @Test
    public void localBucklesOfLongTubes() {
        TubeBuckling tube = buckling(createIsotropic(), 1000.0, 5000.0);
        assertRelative(tube.uncoupled(Load.AXIAL).load(), tube.critical(Load.AXIAL).load(), 3.0E-3);
        // Die Formel nach Donnell gilt nur für viele Wellen am Umfang. Hier sind es 6, sie liegt mit 42,366 um 6 % zu hoch;
        // Vergleichswert aus ring_elements.py
        assertRelative(40.0664, tube.critical(Load.AXIAL).load(), 1.0E-3);
    }

    @Test
    public void torsionDependsOnTheDirection() {
        TubeBuckling example = buckling(createLaminate(true, EXAMPLE), 50.0, 1000.0);
        double area = 2.0 * Math.PI * 2500.0;
        double positive = example.critical(Load.TORSION_POSITIVE).load() * area;
        double negative = example.critical(Load.TORSION_NEGATIVE).load() * area;
        assertRelative(1084306.0, positive, 2.0E-3);
        assertRelative(1190754.0, negative, 2.0E-3);
        TubeBuckling mirrored = buckling(createLaminate(true, -45.0, 45.0, 0.0, 90.0), 50.0, 1000.0);
        assertRelative(positive, mirrored.critical(Load.TORSION_NEGATIVE).load() * area, 1.0E-7);
    }

    @Test
    public void wholeExample() {
        TubeResult result = Tube.calc(createLaminate(true, EXAMPLE), createInput(50.0, 1000.0, -20000.0, 1.0E6, 5.0E5, 0.0));
        double[][] n = raw(result, "tube.n");
        assertRelative(-63.662, n[0][0], 1.0E-5);
        assertRelative(127.324, n[1][0], 1.0E-5);
        assertRelative(31.831, n[4][0], 1.0E-5);
        assertEquals(63.662, result.tension().nx(), 1.0E-3);
        assertEquals(-190.986, result.compression().nx(), 1.0E-3);
        assertRelative(0.663796, share(result, Kind.AXIAL).knockDown(), 2.0E-6);
        assertRelative(0.727230, share(result, Kind.BENDING).knockDown(), 2.0E-6);
        assertRelative(766264.0, raw(result, "tube.t_allowable")[2][0], 2.0E-6);
        assertRelative(2.18893E7, result.ea(), 1.0E-5);
        assertRelative(2.73616E10, result.ei(), 1.0E-5);
        assertRelative(2.11118E10, result.gj(), 1.0E-5);
        // Vergleichswert der Spezifikation ohne Kopplungen; gerechnet wird mit ihnen und liegt darunter
        assertRelative(0.815320, raw(result, "tube.rf_buckling")[1][0], 2.0E-6);
        assertEquals(raw(result, "tube.rf_buckling")[0][0], result.bucklingReserveFactor(), 0.0);
        assertRelative(0.79086, result.bucklingReserveFactor(), 1.0E-3);
        TubeResult reverse = Tube.calc(createLaminate(true, EXAMPLE), createInput(50.0, 1000.0, -20000.0, 1.0E6, -5.0E5, 0.0));
        assertRelative(766264.0, raw(reverse, "tube.t_allowable")[0][0], 2.0E-6);
        assertTrue(result.isBucklingCritical());
        assertEquals(result.bucklingReserveFactor(), result.reserveFactor(), 0.0);
    }

    /** Beide Seiten der Biegung werden nachgewiesen, ihr Vorzeichen spielt keine Rolle. */
    @Test
    public void strengthOfBothSides() {
        CLT_Laminate laminate = createLaminate(true, EXAMPLE);
        TubeResult plus = Tube.calc(laminate, createInput(50.0, 1000.0, 0.0, 1.0E6, 0.0, 0.0));
        TubeResult minus = Tube.calc(laminate, createInput(50.0, 1000.0, 0.0, -1.0E6, 0.0, 0.0));
        assertEquals(plus.reserveFactor(), minus.reserveFactor(), 0.0);
        double strength = plus.critical().reserveFactor();
        assertEquals(Math.min(plus.tension().reserveFactor(), plus.compression().reserveFactor()), strength, 0.0);
        assertTrue(plus.tension().reserveFactor() != plus.compression().reserveFactor());
        assertEquals(strength, raw(plus, "tube.rf_strength")[0][0], 0.0);
        assertEquals(16, raw(plus, "tube.layers_compression_side").length);
        // Doppelte Last, halber Reservefaktor
        TubeResult twice = Tube.calc(laminate, createInput(50.0, 1000.0, 0.0, 2.0E6, 0.0, 0.0));
        assertRelative(strength / 2.0, twice.critical().reserveFactor(), 1.0E-9);
        assertRelative(plus.bucklingReserveFactor() / 2.0, twice.bucklingReserveFactor(), 1.0E-9);
    }

    @Test
    public void vesselStaysAsItWas() {
        CLT_Laminate laminate = createLaminate(true, EXAMPLE);
        PressureVesselInput input = new PressureVesselInput();
        input.setRadius(50.0);
        input.setPressure(2.0);
        assertFalse(input.getTube().isUsed());
        double t = laminate.getTges();
        assertEquals(50.0, input.getLoad(t).getN_x(), 0.0);
        assertEquals(100.0, input.getLoad(t).getN_y(), 0.0);
        assertEquals(0.0, input.getLoad(t).getN_xy(), 0.0);
        TubeResult result = Tube.calc(laminate, input);
        assertNull(result.compression());
        assertTrue(result.shares().isEmpty());
        assertTrue(result.raw().notes().isEmpty());
        input.getTube().setEndCaps(false);
        assertEquals(0.0, Tube.calc(laminate, input).tension().nx(), 0.0);
        assertEquals(100.0, Tube.calc(laminate, input).tension().ny(), 0.0);
    }

    @Test
    public void externalPressureAndMissingLength() {
        CLT_Laminate laminate = createLaminate(true, EXAMPLE);
        PressureVesselInput input = createInput(50.0, 1000.0, 0.0, 0.0, 0.0, -0.02);
        TubeResult result = Tube.calc(laminate, input);
        assertRelative(0.75 * 0.1269, share(result, Kind.PRESSURE).allowable(), 1.0E-3);
        assertRelative(0.75 * 0.1269 / 0.02, result.bucklingReserveFactor(), 1.0E-3);
        input.getTube().setEndCaps(false);
        assertRelative(0.75 * 0.12756, share(Tube.calc(laminate, input), Kind.PRESSURE).allowable(), 1.0E-3);
        input.getTube().set(TubeQuantity.LENGTH, Double.NaN);
        TubeResult unchecked = Tube.calc(laminate, input);
        assertTrue(Double.isNaN(unchecked.bucklingReserveFactor()));
        assertEquals(1, unchecked.raw().notes().size());
    }

    /** Zug und Innendruck gehen nicht zugunsten ein. */
    @Test
    public void tensionDoesNotHelp() {
        CLT_Laminate laminate = createLaminate(true, EXAMPLE);
        double bending = Tube.calc(laminate, createInput(50.0, 1000.0, 0.0, 1.0E6, 0.0, 0.0)).bucklingReserveFactor();
        assertEquals(bending, Tube.calc(laminate, createInput(50.0, 1000.0, 10000.0, 1.0E6, 0.0, 3.0)).bucklingReserveFactor(), 0.0);
        assertTrue(Double.isNaN(Tube.calc(laminate, createInput(50.0, 1000.0, 10000.0, 0.0, 0.0, 3.0)).bucklingReserveFactor()));
    }

    /** Die Bezugsebene des Laminats ändert nichts am Rohr, sein Radius gilt für die Wandmitte. */
    @Test
    public void offsetHasNoInfluence() {
        PressureVesselInput input = createInput(50.0, 300.0, -20000.0, 1.0E6, 5.0E5, -0.01);
        double expected = Tube.calc(createLaminate(false, 30.0, 0.0, 90.0, 0.0), input).bucklingReserveFactor();
        Laminat moved = createLaminat(createMaterial(181000.0, 10300.0, 0.28, 7170.0), 0.125, false, 30.0, 0.0, 90.0, 0.0);
        moved.setOffset(0.4);
        assertRelative(expected, Tube.calc(new CLT_Laminate(moved), input).bucklingReserveFactor(), 1.0E-6);
    }

    @Test
    public void inputIsCheckedAndCopied() {
        PressureVesselInput input = createInput(5.0, 300.0, -1.0, 2.0, 3.0, 0.0);
        input.getTube().setEndCaps(false);
        TubeInput copy = input.copy().getTube();
        for (TubeQuantity quantity : TubeQuantity.values()) {
            assertEquals(input.getTube().get(quantity), copy.get(quantity), 0.0);
        }
        assertFalse(copy.isEndCaps());
        assertEquals(1, Tube.calc(createLaminate(true, EXAMPLE), input).raw().notes().size());
        input.setRadius(0.4);
        assertThrows(ArithmeticException.class, () -> Tube.calc(createLaminate(true, EXAMPLE), input));
        assertThrows(IllegalArgumentException.class, () -> input.getTube().set(TubeQuantity.LENGTH, 0.0));
        assertThrows(IllegalArgumentException.class, () -> input.getTube().set(TubeQuantity.TORQUE, Double.POSITIVE_INFINITY));
    }

    /** Als Nebenbedingung der Optimierung gelten dieselben Lasten. */
    @Test
    public void constraintUsesTheTube() {
        PressureVesselInput input = createInput(50.0, 1000.0, -20000.0, 1.0E6, 5.0E5, 0.0);
        Laminat laminat = createLaminat(createMaterial(181000.0, 10300.0, 0.28, 7170.0), 0.125, true, EXAMPLE);
        assertEquals(Tube.calc(createLaminate(true, EXAMPLE), input).reserveFactor(), new MinimalReserveFactorImplementation(input).getMinimalReserveFactor(laminat), 1.0E-9);
    }

    @Test
    public void extremeDimensions() {
        for (double r : new double[]{5.0, 50.0, 5000.0}) {
            for (double length : new double[]{1.0, 1000.0, 1.0E5}) {
                TubeResult result = Tube.calc(createLaminate(true, EXAMPLE), createInput(r, length, -1.0, 1.0, 1.0, -1.0E-6));
                assertTrue(r + " " + length, result.bucklingReserveFactor() > 0.0 && Double.isFinite(result.bucklingReserveFactor()));
            }
        }
    }
}
