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
package de.elamx.joints;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.core.RawQuantity;
import java.util.Arrays;
import java.util.Set;
import org.junit.Test;
import org.openide.util.NbBundle;

/** Prüfwerte aus einem getrennt gelösten Federmodell und aus NASA CR-144899. */
public class BoltedJointTest {

    private static BoltedJointInput input(double load, int bolts) {
        BoltedJointInput input = new BoltedJointInput();
        input.set(BoltQuantity.LOAD, load);
        input.setBolts(bolts);
        input.set(BoltQuantity.PITCH_WIDTH, 24.0);
        input.set(BoltQuantity.PITCH_LENGTH, 24.0);
        input.set(BoltQuantity.EDGE_DISTANCE, 24.0);
        input.set(BoltQuantity.RELIEF_C, 0.269);
        return input;
    }

    private static CLT_Laminate part() {
        return Sample.isotropic(54300.0, 0.3, 4.0);
    }

    private static void allowables(BoltedJointInput input) {
        input.set(BoltQuantity.ALLOW_TENSION, 500.0);
        input.set(BoltQuantity.ALLOW_BEARING, 400.0);
        input.set(BoltQuantity.ALLOW_SHEAROUT, 60.0);
        input.set(BoltQuantity.ALLOW_BOLT_SHEAR, 450.0);
    }

    private static double sum(double[] values) {
        return Arrays.stream(values).sum();
    }

    @Test
    public void loadDistribution() {
        assertArrayEquals(new double[]{3000.0, 4000.0}, BoltedJoint.distribute(2, 2.0e5, 1.0e5, 1.0e5, 7000.0), 1.0e-9);
        assertArrayEquals(new double[]{3375.0, 2250.0, 3375.0}, BoltedJoint.distribute(3, 2.0e5, 2.0e5, 1.0e5, 9000.0), 1.0e-9);
        assertArrayEquals(new double[]{500.0}, BoltedJoint.distribute(1, 1.0, 1.0, 1.0, 500.0), 0.0);
    }

    /** Sehr steife und sehr weiche Bolzen, verschiedene Teile: Summe und Verträglichkeit in jedem Abschnitt. */
    @Test
    public void loadDistributionFulfilsEveryEquation() {
        for (int bolts = 2; bolts <= BoltedJointInput.MAX_BOLTS; bolts++) {
            for (double bolt : new double[]{1.0e-3, 1.0e5, 1.0e9}) {
                double k1 = 3.0e5;
                double k2 = 7.0e4;
                double[] loads = BoltedJoint.distribute(bolts, k1, k2, bolt, 1000.0);
                assertEquals(1000.0, sum(loads), 1.0e-9);
                double other = 0.0;
                for (int i = 0; i < bolts - 1; i++) {
                    other += loads[i];
                    double left = loads[i + 1] - loads[i];
                    assertEquals(left, bolt * (other / k2 - (1000.0 - other) / k1), 1.0e-6 * Math.max(1.0, bolt / k2));
                }
                if (bolt < 1.0) {
                    assertEquals(1000.0 / bolts, loads[0], 1.0e-3);
                }
            }
        }
    }

    @Test
    public void flexibility() {
        assertEquals(2.00111e-5, BoltedJoint.getFlexibility(BoltedJointInput.Fastener.METAL_BOLTED, 1, 6.0, 110000.0, 5.0, 70000.0, 5.0, 70000.0), 5.0e-11);
        assertEquals(3.64227e-5, BoltedJoint.getFlexibility(BoltedJointInput.Fastener.COMPOSITE_BOLTED, 1, 6.0, 110000.0, 4.0, 55000.0, 4.0, 55000.0), 5.0e-11);
    }

    @Test
    public void elasticStressConcentration() {
        assertEquals(4.1, BoltedJoint.getLoadedHoleFactor(4.0, 1.0), 1.0e-12);
        assertEquals(4.1, BoltedJoint.getLoadedHoleFactor(4.0, 3.0), 1.0e-12);
        assertEquals(2.421875, BoltedJoint.getOpenHoleFactor(4.0), 1.0e-12);
        // Theta = 0,5 bei e/w = 0,5
        assertEquals(4.55, BoltedJoint.getLoadedHoleFactor(4.0, 0.5), 1.0e-12);
    }

    @Test
    public void wholeJoint() {
        BoltedJointInput input = input(7200.0, 3);
        allowables(input);
        BoltedJointResult result = BoltedJoint.calc(part(), part(), input);
        assertArrayEquals(new double[]{2492.38654, 2215.22691, 2492.38654}, result.loads(), 1.0e-5);
        assertArrayEquals(new double[]{4707.61346, 2492.38654, 0.0}, result.bypass(), 1.0e-5);
        assertArrayEquals(new double[]{153.8749, 104.2804, 63.4832}, result.stresses().get(BoltCheck.NET_TENSION), 5.0e-5);
        assertEquals(103.84944, result.stresses().get(BoltCheck.BEARING)[0], 1.0e-5);
        assertEquals(12.98118, result.stresses().get(BoltCheck.SHEAROUT)[0], 1.0e-5);
        assertEquals(88.15014, result.stresses().get(BoltCheck.BOLT_SHEAR)[0], 1.0e-5);
        assertEquals(500.0 / 153.8749, result.reserveFactors().get(BoltCheck.NET_TENSION)[0], 1.0e-5);
        assertEquals(BoltCheck.NET_TENSION, result.criticalCheck());
        assertEquals(0, result.criticalBolt());
        assertEquals(500.0 / 153.8749, result.getMinimalReserveFactor(), 1.0e-5);
    }

    @Test
    public void singleBolt() {
        BoltedJointInput input = input(12451.0, 1);
        input.set(BoltQuantity.DIAMETER, 5.0);
        input.set(BoltQuantity.ALLOW_BEARING, 772.0);
        BoltedJointResult result = BoltedJoint.calc(Sample.isotropic(54300.0, 0.3, 7.62), part(), input);
        assertEquals(326.7979, result.stresses().get(BoltCheck.BEARING)[0], 1.0e-4);
        assertEquals(2.36232, result.getMinimalReserveFactor(), 1.0e-5);

        BoltedJointInput shear = input(2100.0, 1);
        assertEquals(74.2723, BoltedJoint.calc(part(), part(), shear).stresses().get(BoltCheck.BOLT_SHEAR)[0], 1.0e-4);
        shear.setShearPlanes(2);
        assertEquals(74.2723 / 2.0, BoltedJoint.calc(part(), part(), shear).stresses().get(BoltCheck.BOLT_SHEAR)[0], 1.0e-4);
    }

    /** Zwei Laschen halber Dicke sind so steif wie das mittlere Teil. */
    @Test
    public void doubleShearUsesBothLaps() {
        BoltedJointInput input = input(9000.0, 3);
        input.setShearPlanes(2);
        input.setPartnerPlate(true);
        input.set(BoltQuantity.PARTNER_E, 54300.0);
        input.set(BoltQuantity.PARTNER_T, 2.0);
        BoltedJointResult result = BoltedJoint.calc(part(), null, input);
        assertEquals(result.loads()[0], result.loads()[2], 1.0e-9);
        assertEquals(9000.0, sum(result.loads()), 1.0e-9);
    }

    /** Fehlende Festigkeiten zählen nicht als 0 und nicht als erfüllt. */
    @Test
    public void missingAllowables() {
        BoltedJointInput input = input(7200.0, 2);
        BoltedJointResult none = BoltedJoint.calc(part(), part(), input);
        assertTrue(none.reserveFactors().isEmpty());
        assertTrue(Double.isNaN(none.getMinimalReserveFactor()));
        String all = none.raw().notes().get(0);
        assertEquals(NbBundle.getMessage(BoltedJoint.class, "BoltedJoint.scope.single"), none.raw().notes().getLast());
        input.set(BoltQuantity.ALLOW_BEARING, 400.0);
        BoltedJointResult one = BoltedJoint.calc(part(), part(), input);
        assertEquals(Set.of(BoltCheck.BEARING), one.reserveFactors().keySet());
        assertEquals(4, one.stresses().size());
        assertTrue(one.raw().notes().get(0).length() < all.length());
    }

    @Test
    public void compressionChecksBearingAndBoltOnly() {
        BoltedJointInput input = input(-7200.0, 3);
        allowables(input);
        BoltedJointResult result = BoltedJoint.calc(part(), part(), input);
        assertEquals(Set.of(BoltCheck.BEARING, BoltCheck.BOLT_SHEAR), result.stresses().keySet());
        assertEquals(-2492.38654, result.loads()[0], 1.0e-5);
        assertEquals(103.84944, result.stresses().get(BoltCheck.BEARING)[0], 1.0e-5);
    }

    @Test
    public void rejectsImpossibleGeometry() {
        BoltQuantity[] quantities = {BoltQuantity.PITCH_WIDTH, BoltQuantity.EDGE_DISTANCE, BoltQuantity.PITCH_LENGTH, BoltQuantity.PITCH_WIDTH, BoltQuantity.LOAD};
        double[] values = {6.0, 5.9, 11.9, 73.0, 0.0};
        for (int i = 0; i < quantities.length; i++) {
            BoltedJointInput input = input(1000.0, 2);
            input.set(quantities[i], values[i]);
            assertThrows(quantities[i] + "", ArithmeticException.class, () -> BoltedJoint.calc(part(), part(), input));
        }
        BoltedJointInput empty = new BoltedJointInput();
        assertThrows(ArithmeticException.class, () -> BoltedJoint.calc(part(), part(), empty));
        assertThrows(IllegalArgumentException.class, () -> empty.setBolts(0));
        assertThrows(IllegalArgumentException.class, () -> empty.setBolts(11));
        assertThrows(IllegalArgumentException.class, () -> empty.setShearPlanes(3));
        assertThrows(IllegalArgumentException.class, () -> empty.set(BoltQuantity.RELIEF_C, 1.1));
    }

    @Test
    public void diagonalPliesCountInBothDirections() {
        int quasiIsotropic = BoltedJoint.calc(Sample.t300(0.5, Sample.QUASI_ISOTROPIC), part(), input(1000.0, 1)).raw().notes().size();
        int turned = BoltedJoint.calc(Sample.t300(0.5, 0.0, 135.0, -135.0, 90.0, 90.0, -135.0, 135.0, 0.0), part(), input(1000.0, 1)).raw().notes().size();
        int crossPly = BoltedJoint.calc(Sample.t300(0.5, 0.0, 90.0, 90.0, 0.0), part(), input(1000.0, 1)).raw().notes().size();
        assertEquals(quasiIsotropic, turned);
        // d/t = 3 beim Kreuzverbund, also kommt nur der Hinweis auf die Lagen dazu
        assertEquals(quasiIsotropic + 1, crossPly);
    }

    @Test
    public void copyAndRawData() {
        BoltedJointInput input = input(7200.0, 3);
        allowables(input);
        input.setFastener(BoltedJointInput.Fastener.METAL_RIVETED);
        input.setPartnerUuid("x");
        BoltedJointInput copy = input.copy();
        for (BoltQuantity quantity : BoltQuantity.values()) {
            assertEquals(input.get(quantity), copy.get(quantity), 0.0);
        }
        assertEquals(3, copy.getBolts());
        assertEquals("x", copy.getPartnerUuid());
        assertEquals("metal_riveted", copy.getFastener().getKey());
        BoltedJointResult result = BoltedJoint.calc(part(), part(), input);
        Set<String> ids = Set.copyOf(result.raw().quantities().stream().map(RawQuantity::id).toList());
        assertTrue(ids.containsAll(Set.of("bolt.flexibility", "bolt.plate_stiffness", "bolt.load", "bolt.bypass", "bolt.kte_loaded", "bolt.kte_open", "bolt.ktc",
                "bolt.stress_net", "bolt.stress_bearing", "bolt.stress_shearout", "bolt.stress_shear", "bolt.rf")));
        assertFalse(result.raw().quantities().get(0).toLines().isEmpty());
    }
}
