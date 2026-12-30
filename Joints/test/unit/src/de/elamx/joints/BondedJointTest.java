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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.core.RawQuantity;
import java.util.Set;
import org.junit.Test;

/** Prüfwerte aus einem getrennt gelösten Balkenmodell mit elastischer Klebschicht. */
public class BondedJointTest {

    private static BondedJointInput input(BondedJointInput.Type type, double load, double overlap) {
        BondedJointInput input = new BondedJointInput();
        input.setType(type);
        input.set(BondQuantity.LOAD, load);
        input.set(BondQuantity.OVERLAP, overlap);
        input.set(BondQuantity.ADHESIVE_E, 2800.0);
        input.set(BondQuantity.ADHESIVE_G, 1000.0);
        return input;
    }

    private static CLT_Laminate aluminium() {
        return Sample.isotropic(70000.0, 0.33, 1.6);
    }

    private static BondedJointResult single(CLT_Laminate laminate, double load, double overlap) {
        return BondedJoint.calc(laminate, laminate, input(BondedJointInput.Type.SINGLE, load, overlap));
    }

    /** Integral über die Fuge; die Stellen liegen bei -L/2 cos(phi). */
    private static double integrate(double[] positions, double[] values) {
        int n = positions.length - 1;
        double half = positions[n];
        double sum = 0.0;
        for (int i = 1; i < n; i++) {
            // Simpson in phi; an den Enden ist sin(phi) = 0
            sum += (i % 2 == 0 ? 2.0 : 4.0) * values[i] * Math.sin(Math.PI * i / n);
        }
        return sum * Math.PI / (3.0 * n) * half;
    }

    @Test
    public void singleLap() {
        double[][] expected = {{12.7, 0.70779, 63.7008, 26.0179, 35.5021}, {25.0, 0.53749, 48.3743, 21.5412, 27.0969}, {50.0, 0.34303, 30.8724, 16.4322, 17.4647}};
        for (double[] row : expected) {
            BondedJointResult result = single(aluminium(), 100.0, row[0]);
            assertEquals(row[1], result.momentFactor(), 5.0e-6);
            RawQuantity m0 = result.raw().quantities().stream().filter(q -> q.id().equals("bond.m0")).findFirst().orElseThrow();
            assertEquals(row[2], m0.values()[0][0], 5.0e-5);
            assertEquals(row[3], result.maxShear(), 5.0e-5);
            assertEquals(row[4], result.maxPeel(), 5.0e-5);
            assertEquals(100.0 / row[0], result.meanShear(), 1.0e-12);
        }
    }

    @Test
    public void singleLapOfLaminate() {
        BondedJointResult result = single(Sample.t300(0.25, Sample.QUASI_ISOTROPIC), 200.0, 25.0);
        assertEquals(0.60047, result.momentFactor(), 5.0e-6);
        assertEquals(36.0583, result.maxShear(), 5.0e-5);
        assertEquals(41.5540, result.maxPeel(), 5.0e-5);
    }

    @Test
    public void doubleLap() {
        BondedJointInput input = input(BondedJointInput.Type.DOUBLE, 100.0, 25.0);
        BondedJointResult balanced = BondedJoint.calc(Sample.isotropic(70000.0, 0.3, 4.0), Sample.isotropic(70000.0, 0.3, 2.0), input);
        assertEquals(6.69831, balanced.shear()[0], 5.0e-6);
        assertEquals(6.69831, balanced.maxShear(), 5.0e-6);
        assertNull(balanced.peel());
        BondedJointResult unbalanced = BondedJoint.calc(Sample.isotropic(70000.0, 0.3, 4.0), Sample.isotropic(70000.0, 0.3, 1.0), input);
        // Die Spitze liegt am Ende, an dem die weicheren Laschen belastet sind
        assertEquals(5.4615, unbalanced.shear()[0], 5.0e-5);
        assertEquals(10.9139, unbalanced.shear()[120], 5.0e-5);
    }

    /** Die Klebschicht überträgt genau die Last, und die Schälspannung hält das Gleichgewicht der Querkräfte. */
    @Test
    public void equilibrium() {
        for (double overlap : new double[]{2.0, 12.7, 25.0, 50.0}) {
            BondedJointResult single = single(aluminium(), 100.0, overlap);
            assertEquals(100.0, integrate(single.positions(), single.shear()), 1.0e-4);
            double k = single.momentFactor();
            assertTrue(k > 0.0 && k < 1.0);
            // Jedes Fügeteil ist an einem Ende frei, am anderen wirkt die Querkraft V
            double v = 2.0 * 100.0 * 0.9 * (1.0 - k) / overlap;
            assertEquals(v, integrate(single.positions(), single.peel()), 2.0e-4 * v);
            BondedJointResult two = BondedJoint.calc(aluminium(), Sample.isotropic(70000.0, 0.3, 1.0), input(BondedJointInput.Type.DOUBLE, 100.0, overlap));
            assertEquals(50.0, integrate(two.positions(), two.shear()), 1.0e-4);
        }
    }

    @Test
    public void extremeInputsStayFinite() {
        for (double overlap : new double[]{0.1, 1.0e4, 1.0e6}) {
            for (double thickness : new double[]{0.01, 5.0}) {
                for (BondedJointInput.Type type : BondedJointInput.Type.values()) {
                    BondedJointInput input = input(type, 1000.0, overlap);
                    input.set(BondQuantity.BOND_THICKNESS, thickness);
                    BondedJointResult result = BondedJoint.calc(aluminium(), aluminium(), input);
                    for (double value : result.shear()) {
                        assertTrue(Double.isFinite(value));
                    }
                    assertTrue(type == BondedJointInput.Type.DOUBLE || Double.isFinite(result.maxPeel()));
                }
            }
        }
    }

    @Test
    public void reserveFactors() {
        BondedJointInput input = input(BondedJointInput.Type.SINGLE, 100.0, 25.0);
        BondedJointResult none = BondedJoint.calc(aluminium(), aluminium(), input);
        assertTrue(Double.isNaN(none.getMinimalReserveFactor()));
        input.set(BondQuantity.ALLOW_SHEAR, 40.0);
        BondedJointResult shear = BondedJoint.calc(aluminium(), aluminium(), input);
        assertEquals(40.0 / 21.5412, shear.getMinimalReserveFactor(), 1.0e-5);
        assertTrue(Double.isNaN(shear.peelReserve()));
        input.set(BondQuantity.ALLOW_PEEL, 20.0);
        BondedJointResult both = BondedJoint.calc(aluminium(), aluminium(), input);
        assertEquals(20.0 / 27.0969, both.getMinimalReserveFactor(), 1.0e-5);
        assertEquals(none.raw().notes().size() - 1, both.raw().notes().size());
    }

    @Test
    public void rejectsWhatItCannotCalculate() {
        CLT_Laminate part = aluminium();
        for (double load : new double[]{0.0, -100.0}) {
            assertThrows(ArithmeticException.class, () -> BondedJoint.calc(part, part, input(BondedJointInput.Type.SINGLE, load, 25.0)));
        }
        BondedJointInput noModulus = new BondedJointInput();
        noModulus.set(BondQuantity.LOAD, 100.0);
        assertThrows(ArithmeticException.class, () -> BondedJoint.calc(part, part, noModulus));
        noModulus.set(BondQuantity.ADHESIVE_G, 1000.0);
        assertThrows(ArithmeticException.class, () -> BondedJoint.calc(part, part, noModulus));
        // Doppelt überlappt geht der E-Modul nicht ein
        noModulus.setType(BondedJointInput.Type.DOUBLE);
        BondedJoint.calc(part, part, noModulus);
        CLT_Laminate unsymmetric = Sample.t300(0.25, 0.0, 90.0);
        assertThrows(ArithmeticException.class, () -> BondedJoint.calc(unsymmetric, unsymmetric, input(BondedJointInput.Type.SINGLE, 100.0, 25.0)));
        assertThrows(IllegalArgumentException.class, () -> noModulus.set(BondQuantity.BOND_THICKNESS, 5.1));
        assertThrows(IllegalArgumentException.class, () -> noModulus.set(BondQuantity.BOND_THICKNESS, 0.009));
    }

    @Test
    public void rawData() {
        BondedJointInput input = input(BondedJointInput.Type.SINGLE, 100.0, 25.0);
        input.set(BondQuantity.ALLOW_SHEAR, 40.0);
        input.set(BondQuantity.ALLOW_PEEL, 20.0);
        Set<String> ids = Set.copyOf(BondedJoint.calc(aluminium(), aluminium(), input.copy()).raw().quantities().stream().map(RawQuantity::id).toList());
        assertTrue(ids.containsAll(Set.of("bond.k", "bond.m0", "bond.v", "bond.beta", "bond.chi", "bond.tau", "bond.sigma", "bond.tau_max", "bond.sigma_max",
                "bond.rf_shear", "bond.rf_peel")));
    }
}
