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
package de.elamx.clt;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Interlaminar;
import de.elamx.laminate.Laminat;
import java.util.UUID;
import org.junit.Test;

/** Vergleichswerte aus eigener Rechnung mit numerischem Gleichgewicht auf feinem Raster und Schubsteifigkeit aus der Energie. */
public class InterlaminarShearTest {

    private static final double[] QUASI_ISOTROPIC = {0.0, 45.0, -45.0, 90.0, 90.0, -45.0, 45.0, 0.0};

    private static DefaultMaterial material(double e1, double e2, double nu, double g12, double g13, double g23) {
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "M", e1, e2, nu, g12, 0.0, false);
        material.setG13(g13);
        material.setG23(g23);
        return material;
    }

    private static CLT_Laminate laminate(DefaultMaterial material, double thickness, double... angles) {
        Laminat laminate = new Laminat(UUID.randomUUID().toString(), "L", false);
        for (double angle : angles) {
            laminate.addLayer(new DataLayer(UUID.randomUUID().toString(), "", material, angle, thickness));
        }
        return new CLT_Laminate(laminate);
    }

    private static DefaultMaterial simple() {
        return material(25.0, 1.0, 0.0, 0.5, 0.5, 0.2);
    }

    private static DefaultMaterial t300() {
        return material(181000.0, 10300.0, 0.28, 7170.0, 7170.0, 3433.0);
    }

    @Test
    public void singleLayer() {
        InterlaminarShear.Result result = InterlaminarShear.calc(laminate(material(1000.0, 1000.0, 0.0, 500.0, 5000.0, 3000.0), 1.0, 0.0), 10.0, 0.0);
        InterlaminarShear.Ply ply = result.plies().get(0);
        assertEquals(15.0, ply.getExtremeStress(InterlaminarShear.XZ), 1.0e-9);
        assertEquals(0.0, ply.getStress(InterlaminarShear.XZ, 1.0), 1.0e-9);
        assertEquals(5.0 / 6.0 * 5000.0, result.stiffness()[0][0], 1.0e-6);
        assertEquals(5.0 / 6.0 * 3000.0, result.stiffness()[1][1], 1.0e-6);
        assertEquals(5.0 / 6.0, result.correction()[0], 1.0e-9);
    }

    @Test
    public void crossPly() {
        InterlaminarShear.Result result = InterlaminarShear.calc(laminate(simple(), 1.0, 0.0, 90.0, 0.0), 1.0, 0.0);
        assertEquals(25.0 / 54.25, result.plies().get(0).getStress(InterlaminarShear.XZ, -1.0), 1.0e-9);
        assertEquals(25.125 / 54.25, result.plies().get(1).getStress(InterlaminarShear.XZ, 0.0), 1.0e-9);
        assertEquals(0.582779, result.correction()[0], 1.0e-6);
        assertEquals(0.802777, result.correction()[1], 1.0e-6);
        assertEquals(1.38940, InterlaminarShear.calc(laminate(simple(), 1.0 / 3.0, 0.0, 90.0, 0.0), 1.0, 0.0).plies().get(1)
                .getExtremeStress(InterlaminarShear.XZ), 1.0e-5);
    }

    /** Ohne die Koppelmatrix wäre die größte Spannung falsch. */
    @Test
    public void unsymmetric() {
        InterlaminarShear.Result result = InterlaminarShear.calc(laminate(simple(), 0.5, 0.0, 90.0), 1.0, 0.0);
        double max = Math.max(result.plies().get(0).getExtremeStress(InterlaminarShear.XZ), result.plies().get(1).getExtremeStress(InterlaminarShear.XZ));
        assertEquals(2.31715, max, 1.0e-5);
        assertEquals(1, result.raw().notes().size() - InterlaminarShear.calc(laminate(simple(), 0.5, 0.0, 0.0), 1.0, 0.0).raw().notes().size());
    }

    @Test
    public void quasiIsotropic() {
        CLT_Laminate laminate = laminate(t300(), 0.125, QUASI_ISOTROPIC);
        InterlaminarShear.Result result = InterlaminarShear.calc(laminate, 1.0, 0.0);
        assertEquals(1.22448, result.plies().stream().mapToDouble(ply -> ply.getExtremeStress(InterlaminarShear.XZ)).max().getAsDouble(), 1.0e-5);
        assertEquals(2.20681, InterlaminarShear.calc(laminate, 0.0, 1.0).plies().get(3).getStress(InterlaminarShear.YZ, -1.0), 1.0e-5);
        assertEquals(3892.37, result.stiffness()[0][0], 0.01);
        assertEquals(-167.10, result.stiffness()[0][1], 0.01);
        assertEquals(-167.10, result.stiffness()[1][0], 0.01);
        assertEquals(3909.24, result.stiffness()[1][1], 0.01);
        assertEquals(0.734202, result.correction()[0], 1.0e-6);
    }

    /** Der Reservefaktor gilt für die ungünstigste Höhe in der Lage, nicht nur für Ränder und Scheitel. */
    @Test
    public void reserveFactor() {
        DefaultMaterial material = t300();
        material.putAdditionalValue(Interlaminar.R13, 90.0);
        material.putAdditionalValue(Interlaminar.R23, 40.0);
        InterlaminarShear.Result result = InterlaminarShear.calc(laminate(material, 0.125, 30.0, -50.0, 80.0, 10.0), 12.0, -7.0);
        double min = Double.POSITIVE_INFINITY;
        for (InterlaminarShear.Ply ply : result.plies()) {
            double effort = 0.0;
            for (int i = 0; i <= 20000; i++) {
                double s = i / 10000.0 - 1.0;
                effort = Math.max(effort, Math.hypot(ply.getStress(InterlaminarShear.S13, s) / 90.0, ply.getStress(InterlaminarShear.S23, s) / 40.0));
            }
            assertEquals(1.0 / effort, ply.reserveFactor(), 1.0e-6 / effort);
            min = Math.min(min, ply.reserveFactor());
        }
        assertEquals(min, result.getMinimalReserveFactor(), 0.0);
    }

    @Test
    public void missingProperties() {
        CLT_Laminate laminate = laminate(material(181000.0, 10300.0, 0.28, 7170.0, 7170.0, 0.0), 0.125, QUASI_ISOTROPIC);
        InterlaminarShear.Result result = InterlaminarShear.calc(laminate, 1.0, 0.0);
        assertNull(result.stiffness());
        assertTrue(Double.isNaN(result.getMinimalReserveFactor()));
        assertEquals(1.22448, result.plies().get(3).getExtremeStress(InterlaminarShear.XZ), 1.0e-5);
        assertEquals(3, result.raw().notes().size());
    }

    /** Die Rohdaten reichen, um die Schubspannung aus F und den Querkräften nachzurechnen. */
    @Test
    public void rawData() {
        InterlaminarShear.Result result = InterlaminarShear.calc(laminate(t300(), 0.125, QUASI_ISOTROPIC), 3.0, 5.0);
        double[] f = result.raw().quantities().stream().filter(quantity -> quantity.id().equals("ilss.f_matrix")).findFirst().get().values()[2];
        assertEquals(3.0 * f[9] + 5.0 * f[9 + 7], result.plies().get(2).getStress(InterlaminarShear.XZ, 0.0), 1.0e-12);
        assertEquals(3.0 * f[18 + 6] + 5.0 * f[18 + 4], result.plies().get(2).getStress(InterlaminarShear.YZ, -1.0), 1.0e-12);
    }
}
