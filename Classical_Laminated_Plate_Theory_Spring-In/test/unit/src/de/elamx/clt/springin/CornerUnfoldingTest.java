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
package de.elamx.clt.springin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Interlaminar;
import de.elamx.laminate.Laminat;
import java.util.UUID;
import org.junit.Test;

/** Aufreißen des Radius; Vergleichswerte aus eigener Rechnung mit finiten Elementen mit linearem Ansatz. */
public class CornerUnfoldingTest {

    private static DefaultMaterial material(double e1, double e2, double nu, double g12) {
        return new DefaultMaterial(UUID.randomUUID().toString(), "M", e1, e2, nu, g12, 0.0, false);
    }

    private static CLT_Laminate laminate(DefaultMaterial material, double thickness, double... angles) {
        Laminat laminate = new Laminat(UUID.randomUUID().toString(), "L", false);
        for (double angle : angles) {
            laminate.addLayer(new DataLayer(UUID.randomUUID().toString(), "", material, angle, thickness));
        }
        return new CLT_Laminate(laminate);
    }

    /** @param counts Zahl gleicher Lagen von 0,125 mm und ihr Winkel im Wechsel, von außen */
    private static CLT_Laminate blocks(DefaultMaterial material, double... counts) {
        double[] angles = new double[0];
        for (int i = 0; i < counts.length; i += 2) {
            int old = angles.length;
            angles = java.util.Arrays.copyOf(angles, old + (int) counts[i]);
            java.util.Arrays.fill(angles, old, angles.length, counts[i + 1]);
        }
        return laminate(material, 0.125, angles);
    }

    private static SpringInInput input(double innerRadius, CLT_Laminate laminate, double moment) {
        SpringInInput input = new SpringInInput();
        input.setRadius(innerRadius + 0.5 * laminate.getTges());
        input.setOpeningMoment(moment);
        return input;
    }

    private static CornerUnfolding.Result calc(double innerRadius, CLT_Laminate laminate, double moment) {
        return CornerUnfolding.calc(laminate, input(innerRadius, laminate, moment));
    }

    private static double raw(CornerUnfolding.Result result, String id) {
        return result.raw().quantities().stream().filter(quantity -> quantity.id().equals(id)).findFirst().get().values()[0][0];
    }

    /** Eine homogene Schicht: Lagenrechnung und geschlossene Lösung sind dasselbe. */
    @Test
    public void homogeneous() {
        double[][] cases = {{6.4, 4.0, 140000.0, 10000.0, 1000.0, 45.5067, 8.008}, {5.0, 3.0, 54300.0, 10300.0, 100.0, 7.90267, 6.212}};
        for (double[] c : cases) {
            CornerUnfolding.Result result = calc(c[0], laminate(material(c[2], c[3], 0.0, 5000.0), c[1], 0.0), c[4]);
            assertEquals(c[5], result.maximum(), 1.0e-5 * c[5]);
            assertEquals(c[6], result.radius(), 1.0e-3);
            assertEquals(c[5], raw(result, "corner.sigma_r_max_smeared"), 1.0e-5 * c[5]);
        }
    }

    @Test
    public void isotropic() {
        CornerUnfolding.Result result = calc(1.0, laminate(material(70000.0, 70000.0, 0.0, 35000.0), 1.0, 0.0), 1.0);
        // Timoshenko: σr(r) für a = 1, b = 2
        double n = 9.0 - 16.0 * Math.log(2.0) * Math.log(2.0);
        double r = result.radius();
        double exact = 4.0 / n * (4.0 / (r * r) * Math.log(2.0) + 4.0 * Math.log(r / 2.0) - Math.log(r));
        assertEquals(Math.abs(exact), result.maximum(), 1.0e-4 * result.maximum());
    }

    /** Hier liegt die verschmierte Rechnung weit auf der unsicheren Seite. */
    @Test
    public void layered() {
        DefaultMaterial material = material(181000.0, 10300.0, 0.0, 5000.0);
        double[][] blocks = {{4, 90, 8, 0, 4, 90}, {8, 90, 8, 0}, {8, 0, 8, 90}};
        double[] stresses = {20.8943, 20.1040, 16.0988};
        double[] smeared = {12.6913, 12.6870, 12.6870};
        for (int i = 0; i < blocks.length; i++) {
            CornerUnfolding.Result result = calc(5.0, blocks(material, blocks[i]), 100.0);
            assertEquals(stresses[i], result.maximum(), 2.0e-4);
            assertEquals(smeared[i], raw(result, "corner.sigma_r_max_smeared"), 1.0e-4);
        }
    }

    /** Für große Radien gilt r·σr = M·F11 mit F11 aus der Querschubrechnung, hier mit gekoppelten Lagen (max F11 = 1,22448). */
    @Test
    public void largeRadius() {
        CLT_Laminate laminate = laminate(material(181000.0, 10300.0, 0.28, 7170.0), 0.125, 0.0, 45.0, -45.0, 90.0, 90.0, -45.0, 45.0, 0.0);
        CornerUnfolding.Result result = calc(1.0e4, laminate, 100.0);
        assertEquals(1.22448, result.maximum() * result.radius() / 100.0, 1.0e-4);
    }

    @Test
    public void circumferentialDirection() {
        DefaultMaterial material = material(181000.0, 10300.0, 0.28, 7170.0);
        CLT_Laminate turned = laminate(material, 0.25, 90.0, 60.0, 20.0);
        SpringInInput input = input(4.0, turned, 100.0);
        input.setZeroDegAsCircumDir(false);
        assertEquals(calc(4.0, laminate(material, 0.25, 0.0, -30.0, -70.0), 100.0).maximum(), CornerUnfolding.calc(turned, input).maximum(), 1.0e-9);
    }

    @Test
    public void reserveFactorAndDirection() {
        DefaultMaterial material = material(181000.0, 10300.0, 0.28, 7170.0);
        CLT_Laminate laminate = blocks(material, 4, 0, 4, 90, 4, 0);
        CornerUnfolding.Result unknown = calc(5.0, laminate, 100.0);
        assertTrue(Double.isNaN(unknown.reserveFactor()));
        material.putAdditionalValue(Interlaminar.R33T, 40.0);
        CornerUnfolding.Result opening = calc(5.0, laminate, 100.0);
        assertEquals(40.0 / opening.maximum(), opening.reserveFactor(), 0.0);
        assertEquals(unknown.raw().notes().size() - 1, opening.raw().notes().size());
        CornerUnfolding.Result closing = calc(5.0, laminate, -100.0);
        assertEquals(0.0, closing.maximum(), 0.0);
        assertTrue(Double.isNaN(closing.reserveFactor()));
        assertEquals(0.0, calc(5.0, laminate, 0.0).maximum(), 0.0);
        assertThrows(ArithmeticException.class, () -> calc(0.0, laminate, 100.0));
    }
}
