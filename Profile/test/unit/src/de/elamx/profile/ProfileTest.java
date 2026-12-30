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
package de.elamx.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.core.RawQuantity;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.Test;

/** Prüfwerte aus einer getrennten Streifenintegration und aus einem Ritz-Verfahren. */
public class ProfileTest {

    private static final double[] QUASI_ISOTROPIC = {0.0, 45.0, -45.0, 90.0, 90.0, -45.0, 45.0, 0.0};

    static CLT_Laminate laminate(DefaultMaterial material, double thickness, double... angles) {
        Laminat laminate = new Laminat("laminat", "Laminat", false);
        List<DataLayer> layers = new ArrayList<>();
        for (double angle : angles) {
            layers.add(new DataLayer("layer" + layers.size(), "Lage", material, angle, thickness));
        }
        laminate.addLayers(layers);
        return new CLT_Laminate(laminate);
    }

    private static CLT_Laminate cfrp() {
        return laminate(new DefaultMaterial("t300", "T300/5208", 181000.0, 10300.0, 0.28, 7170.0, 1.6E-9, false), 0.125, QUASI_ISOTROPIC);
    }

    /** E = 1000, nu = 0, damit EA/E genau die Fläche ist */
    private static CLT_Laminate isotropic(double thickness) {
        return laminate(new DefaultMaterial("iso", "isotrop", 1000.0, 1000.0, 0.0, 500.0, 1.0E-9, false), thickness, 0.0);
    }

    private static ProfileInput input(ProfileShape shape, double height, double top, double bottom) {
        ProfileInput input = new ProfileInput();
        input.setShape(shape);
        input.set(ProfileQuantity.WEB_HEIGHT, height);
        input.set(ProfileQuantity.FLANGE_WIDTH_TOP, top);
        input.set(ProfileQuantity.FLANGE_WIDTH_BOTTOM, bottom);
        input.set(ProfileQuantity.LENGTH, 1000.0);
        return input;
    }

    private static ProfileResult calc(CLT_Laminate laminate, ProfileInput input) {
        return Profile.calc(laminate, laminate, input);
    }

    private static ProfileResult.Wall wall(ProfileResult result, ProfileWall.Part part) {
        return result.walls().stream().filter(w -> w.wall().part() == part).findFirst().orElseThrow();
    }

    private static double neglected(ProfileResult result, ProfileWall.Part part) {
        RawQuantity raw = result.raw().quantities().stream().filter(q -> q.id().equals("profile.n_local")).findFirst().orElseThrow();
        return raw.values()[raw.rows().indexOf(part.name().toLowerCase(java.util.Locale.ROOT))][1];
    }

    @Test
    public void isotropicSections() {
        ProfileResult i = calc(isotropic(2.0), input(ProfileShape.I, 98.0, 50.0, 50.0));
        assertEquals(396.0, i.ea() / 1000.0, 1.0E-9);
        assertEquals(637132.0, i.eiY() / 1000.0, 1.0E-6);
        assertEquals(41732.0, i.eiZ() / 1000.0, 1.0E-6);
        assertEquals(528.0, i.gj() / 500.0, 1.0E-9);
        assertEquals(396.0E-9, i.mass(), 1.0E-18);
        ProfileResult box = calc(isotropic(2.0), input(ProfileShape.BOX, 98.0, 48.0, 1.0));
        assertEquals(606236.0, box.gj() / 500.0, 0.5);
        assertEquals(774786.67, box.eiY() / 1000.0, 0.01);
        ProfileResult rect = calc(isotropic(2.0), input(ProfileShape.RECT, 60.0, 1.0, 1.0));
        assertEquals(2.0 * 60.0 * 60.0 * 60.0 / 12.0, rect.eiY() / 1000.0, 1.0E-6);
        assertEquals(60.0 * 8.0 / 12.0, rect.eiZ() / 1000.0, 1.0E-9);
        assertTrue(Double.isNaN(rect.walls().get(0).bucklingLoad()));
    }

    @Test
    public void laminatedSection() {
        ProfileResult result = calc(cfrp(), input(ProfileShape.I, 98.0, 50.0, 50.0));
        assertEquals(1.37957967E7, result.ea(), 1.0E1);
        assertEquals(2.21949705E10, result.eiY(), 1.0E4);
        assertEquals(1.45252969E9, result.eiZ(), 1.0E3);
        assertEquals(1.39027718E6, result.gj(), 1.0E1);
        assertEquals(0.0, result.eiYZ(), 1.0E-3);
        assertEquals(Math.PI * Math.PI * 1.45252969E9 / 1.0E6, result.columnLoad(), 0.05);
    }

    /** Die üblichen Formeln und die Beullast mit D16 und D26 aus einem getrennten Ritz-Verfahren */
    @Test
    public void localBuckling() {
        ProfileResult result = calc(cfrp(), input(ProfileShape.I, 98.0, 50.0, 50.0));
        assertEquals(22.1275, neglected(result, ProfileWall.Part.WEB), 5.0E-5);
        assertEquals(37.2011, neglected(result, ProfileWall.Part.TOP_LEFT), 5.0E-5);
        assertEquals(21.0562, wall(result, ProfileWall.Part.WEB).bucklingLoad(), 5.0E-5);
        double flange = wall(result, ProfileWall.Part.TOP_LEFT).bucklingLoad();
        assertTrue("" + flange, flange < 33.951 && flange > 0.99 * 33.951);
    }

    @Test
    public void localBucklingWithoutCoupling() {
        double e = 70000.0;
        double nu = 0.3;
        CLT_Laminate plate = laminate(new DefaultMaterial("alu", "Alu", e, e, nu, e / 2.6, 0.0, false), 1.0, 0.0);
        double d = e / (12.0 * (1.0 - nu * nu));
        // Lehrbuch: k = 4 bei zwei gestützten Rändern
        assertEquals(4.0 * Math.PI * Math.PI * d / 2500.0, LocalBuckling.getBothEdges(plate.getDMatrix(), 50.0), 1.0E-6);
        double[][] orthotropic = {{9.0E4, 3.0E3, 0.0}, {3.0E3, 1.0E4, 0.0}, {0.0, 0.0, 4.0E3}};
        assertEquals(LocalBuckling.getBothEdgesOrthotropic(orthotropic, 37.0), LocalBuckling.getBothEdges(orthotropic, 37.0), 1.0E-8);
        // Das Vorzeichen der Kopplung ist gleichgültig, sie senkt die Last immer
        double[][] plus = {{9.0E4, 3.0E3, 8.0E3}, {3.0E3, 1.0E4, 2.0E3}, {8.0E3, 2.0E3, 4.0E3}};
        double[][] minus = {{9.0E4, 3.0E3, -8.0E3}, {3.0E3, 1.0E4, -2.0E3}, {-8.0E3, -2.0E3, 4.0E3}};
        assertEquals(LocalBuckling.getBothEdges(plus, 37.0), LocalBuckling.getBothEdges(minus, 37.0), 1.0E-8);
        assertTrue(LocalBuckling.getBothEdges(plus, 37.0) < LocalBuckling.getBothEdges(orthotropic, 37.0));
    }

    /** Die Wandkräfte ergeben wieder die äußeren Lasten, auch bei C und L mit Deviationsmoment und zwei verschiedenen Laminaten. */
    @Test
    public void equilibrium() {
        CLT_Laminate web = cfrp();
        CLT_Laminate flange = laminate(new DefaultMaterial("ud", "UD", 140000.0, 9000.0, 0.3, 4600.0, 0.0, false), 0.4, 0.0, 90.0, 0.0);
        for (ProfileShape shape : ProfileShape.values()) {
            ProfileInput input = input(shape, 60.0, 40.0, 25.0);
            input.set(ProfileQuantity.FORCE_N, -5000.0);
            input.set(ProfileQuantity.MOMENT_Y, 3.0E5);
            input.set(ProfileQuantity.MOMENT_Z, -1.0E5);
            input.set(ProfileQuantity.TORQUE, 2.0E4);
            ProfileResult result = Profile.calc(web, flange, input);
            double n = 0.0;
            double my = 0.0;
            double mz = 0.0;
            double torque = 0.0;
            for (ProfileResult.Wall wall : result.walls()) {
                ProfileWall w = wall.wall();
                double b = w.getWidth();
                double y1 = w.y1() - result.y();
                double y2 = w.y2() - result.y();
                double z1 = w.z1() - result.z();
                double z2 = w.z2() - result.z();
                n += b * (wall.n1() + wall.n2()) / 2.0;
                my += b / 6.0 * (wall.n1() * (2.0 * z1 + z2) + wall.n2() * (z1 + 2.0 * z2));
                mz += b / 6.0 * (wall.n1() * (2.0 * y1 + y2) + wall.n2() * (y1 + 2.0 * y2));
                torque += Math.abs(w.y1() * w.z2() - w.y2() * w.z1()) * wall.shear();
            }
            assertEquals(shape.name(), -5000.0, n, 1.0E-6);
            // Die Biegung der dünnen Wände um ihre eigene Achse trägt den kleinen Rest
            if (shape != ProfileShape.RECT) {
                assertEquals(shape.name(), 3.0E5, my, 0.01 * 3.0E5);
                assertEquals(shape.name(), -1.0E5, mz, 0.03 * 1.0E5);
            }
            if (shape.isClosed()) {
                assertEquals(2.0E4, torque, 1.0E-6);
            }
        }
    }

    @Test
    public void unsymmetricShapesBuckleAboutThePrincipalAxis() {
        ProfileResult angle = calc(isotropic(1.0), input(ProfileShape.L, 40.0, 1.0, 40.0));
        assertTrue(angle.eiMin() < 0.6 * Math.min(angle.eiY(), angle.eiZ()));
        // Gleichschenkliger Winkel: I_min = I - |I_yz|
        assertEquals(angle.eiY(), angle.eiZ(), 1.0E-6 * angle.eiY());
        assertEquals(angle.eiY() - Math.abs(angle.eiYZ()), angle.eiMin(), 1.0E-6 * angle.eiY());
        assertEquals(10.0, angle.y(), 1.0E-9);
        assertEquals(-10.0, angle.z(), 1.0E-9);
        ProfileInput fixed = input(ProfileShape.L, 40.0, 1.0, 40.0);
        fixed.set(ProfileQuantity.FIXITY, 4.0);
        assertEquals(4.0 * angle.columnLoad(), calc(isotropic(1.0), fixed).columnLoad(), 1.0E-6);
    }

    @Test
    public void reserveFactorsNeedLoads() {
        ProfileInput input = input(ProfileShape.I, 98.0, 50.0, 50.0);
        ProfileResult unloaded = calc(cfrp(), input);
        assertTrue(Double.isNaN(unloaded.getMinimalReserveFactor()));
        assertTrue(unloaded.raw().notes().isEmpty());

        input.set(ProfileQuantity.FORCE_N, -1000.0);
        ProfileResult pressed = calc(cfrp(), input);
        assertEquals(pressed.columnLoad() / 1000.0, pressed.columnReserve(), 1.0E-12);
        double n = 1000.0 / 198.0;
        assertEquals(21.0562 / n, wall(pressed, ProfileWall.Part.WEB).bucklingReserve(), 2.0E-5);
        // Ohne Kriterium gibt es keinen Reservefaktor der Festigkeit, sondern einen Hinweis
        assertTrue(Double.isNaN(wall(pressed, ProfileWall.Part.WEB).strengthReserve()));
        assertEquals(1, pressed.raw().notes().size());

        input.set(ProfileQuantity.FORCE_N, 1000.0);
        ProfileResult pulled = calc(cfrp(), input);
        assertTrue(Double.isNaN(pulled.columnReserve()));
        assertTrue(Double.isNaN(wall(pulled, ProfileWall.Part.WEB).bucklingReserve()));
    }

    /** E I, E A und G J bleiben beim Übernehmen als Steife erhalten. */
    @Test
    public void stiffener() {
        ProfileInput input = input(ProfileShape.HAT, 30.0, 25.0, 20.0);
        ProfileResult result = calc(cfrp(), input);
        ProfileResult.Stiffener s = result.stiffener();
        assertEquals(125.0, s.area(), 1.0E-9);
        assertEquals(result.ea(), s.e() * s.area(), 1.0E-6);
        assertEquals(result.gj(), s.g() * s.j(), 1.0E-6);
        assertEquals(result.eiY(), s.e() * s.ownI(), 1.0E-3);
        assertEquals(result.mass(), s.density() * s.area(), 1.0E-18);
        assertEquals(1.6E-9, s.density(), 1.0E-18);
        // Unterseite der Füße bei -15,5, Oberseite des Rückens bei 15,5
        assertEquals(result.z() + 15.5, s.lower(), 1.0E-9);
        assertEquals(31.0, s.lower() + s.upper(), 1.0E-9);
        assertEquals(result.eiY() + result.ea() * s.lower() * s.lower(), s.e() * s.getI(true), 1.0E-3);
        // Ein Steg endet an seinem Rand
        assertEquals(30.0, calc(cfrp(), input(ProfileShape.RECT, 60.0, 1.0, 1.0)).stiffener().lower(), 1.0E-9);
    }

    @Test
    public void rejectsUnsymmetricLaminates() {
        CLT_Laminate unsymmetric = laminate(new DefaultMaterial("ud", "UD", 140000.0, 9000.0, 0.3, 4600.0, 0.0, false), 0.5, 0.0, 90.0);
        assertThrows(ArithmeticException.class, () -> Profile.calc(cfrp(), unsymmetric, new ProfileInput()));
        assertThrows(ArithmeticException.class, () -> Profile.calc(unsymmetric, cfrp(), new ProfileInput()));
        // Ein Rechteck hat keine Flansche
        assertNotNull(Profile.calc(cfrp(), unsymmetric, input(ProfileShape.RECT, 60.0, 1.0, 1.0)));
        assertThrows(IllegalArgumentException.class, () -> new ProfileInput().set(ProfileQuantity.LENGTH, 0.0));
        assertThrows(IllegalArgumentException.class, () -> new ProfileInput().set(ProfileQuantity.FORCE_N, Double.NaN));
    }

    @Test
    public void extremeDimensionsStayFinite() {
        for (double height : new double[]{0.01, 1.0E5}) {
            for (double width : new double[]{0.01, 1.0E5}) {
                for (ProfileShape shape : ProfileShape.values()) {
                    ProfileInput input = input(shape, height, width, width);
                    input.set(ProfileQuantity.TORQUE, 1.0);
                    input.set(ProfileQuantity.FORCE_N, -1.0);
                    ProfileResult result = calc(cfrp(), input);
                    assertTrue(Double.isFinite(result.columnLoad()) && result.columnLoad() > 0.0);
                    for (ProfileResult.Wall wall : result.walls()) {
                        assertTrue(shape == ProfileShape.RECT || Double.isFinite(wall.bucklingLoad()) && wall.bucklingLoad() > 0.0);
                    }
                }
            }
        }
    }

    @Test
    public void rawData() {
        ProfileInput input = input(ProfileShape.C, 60.0, 30.0, 30.0);
        input.set(ProfileQuantity.FORCE_N, -10.0);
        Set<String> ids = Set.copyOf(calc(cfrp(), input.copy()).raw().quantities().stream().map(RawQuantity::id).toList());
        assertTrue(ids.containsAll(Set.of("profile.wall", "profile.ea", "profile.centroid", "profile.ei_y", "profile.ei_z", "profile.gj", "profile.p_column",
                "profile.n_local", "profile.wall_load", "profile.rf")));
    }
}
