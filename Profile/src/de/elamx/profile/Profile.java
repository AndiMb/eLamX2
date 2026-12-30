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

import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_LaminateResult;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.Loads;
import de.elamx.clt.Strains;
import de.elamx.core.RawQuantity;
import de.elamx.core.RawResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.openide.util.NbBundle;

/**
 * Dünnwandiges Profil aus symmetrischen Laminaten: Steifigkeiten, Wandkräfte, Knicken und örtliches Beulen. Vorgehen nach
 * L. P. Kollár, G. S. Springer: Mechanics of Composite Structures, Cambridge University Press 2003, Kapitel 6.
 */
public final class Profile {

    private Profile() {
    }

    private static String text(String key, Object... parameters) {
        return NbBundle.getMessage(Profile.class, "Profile." + key, parameters);
    }

    /** Laminat einer Wand; die Nachgiebigkeiten gelten in Richtung der Profilachse */
    private record Section(ProfileWall wall, CLT_Laminate laminate, double a11, double a66, double d11, double d66) {

        static Section of(ProfileWall wall, CLT_Laminate web, CLT_Laminate flange) {
            CLT_Laminate laminate = wall.part().isFlange() ? flange : web;
            double[][] compliance = laminate.getInvABDMatrix();
            return new Section(wall, laminate, compliance[0][0], compliance[2][2], compliance[3][3], compliance[5][5]);
        }
    }

    /**
     * @param web Laminat der Stege; x zeigt entlang des Profils
     * @param flange Laminat der Flansche
     * @throws ArithmeticException mit Meldung, wenn nicht gerechnet werden kann
     */
    public static ProfileResult calc(CLT_Laminate web, CLT_Laminate flange, ProfileInput input) {
        ProfileShape shape = input.getShape();
        if (!web.isSymmetric() || shape.hasFlanges() && !flange.isSymmetric()) {
            throw new ArithmeticException(text("error.unsymmetric"));
        }
        List<Section> sections = input.getWalls().stream().map(wall -> Section.of(wall, web, flange)).toList();

        double ea = 0.0;
        double sy = 0.0;
        double sz = 0.0;
        double area = 0.0;
        double mass = 0.0;
        for (Section section : sections) {
            double b = section.wall.getWidth();
            ea += b / section.a11;
            sy += b / section.a11 * section.wall.getY();
            sz += b / section.a11 * section.wall.getZ();
            area += b * section.laminate.getTges();
            mass += b * section.laminate.getAreaWeight();
        }
        double ys = sy / ea;
        double zs = sz / ea;

        double eiY = 0.0;
        double eiZ = 0.0;
        double eiYZ = 0.0;
        double openGJ = 0.0;
        double openJ = 0.0;
        double closedFlexibility = 0.0;
        double closedLength = 0.0;
        for (Section section : sections) {
            double b = section.wall.getWidth();
            double cos = section.wall.getCos();
            double sin = section.wall.getSin();
            double y = section.wall.getY() - ys;
            double z = section.wall.getZ() - zs;
            double t = section.laminate.getTges();
            // Verlauf entlang der Wand und Biegung der Wand selbst
            double length = b * b * b / 12.0 / section.a11;
            double thickness = b / section.d11;
            eiY += b * z * z / section.a11 + length * sin * sin + thickness * cos * cos;
            eiZ += b * y * y / section.a11 + length * cos * cos + thickness * sin * sin;
            eiYZ += b * y * z / section.a11 + (length - thickness) * sin * cos;
            openGJ += 4.0 * b / section.d66;
            openJ += b * t * t * t / 3.0;
            closedFlexibility += b * section.a66;
            closedLength += b / t;
        }
        double enclosed = shape.isClosed() ? input.get(ProfileQuantity.WEB_HEIGHT) * input.get(ProfileQuantity.FLANGE_WIDTH_TOP) : 0.0;
        double gj = shape.isClosed() ? 4.0 * enclosed * enclosed / closedFlexibility : openGJ;
        double j = shape.isClosed() ? 4.0 * enclosed * enclosed / closedLength : openJ;
        double eiMin = 0.5 * (eiY + eiZ) - Math.hypot(0.5 * (eiY - eiZ), eiYZ);
        double length = input.get(ProfileQuantity.LENGTH);
        double columnLoad = Math.PI * Math.PI * eiMin * input.get(ProfileQuantity.FIXITY) / (length * length);

        double force = input.get(ProfileQuantity.FORCE_N);
        double momentY = input.get(ProfileQuantity.MOMENT_Y);
        double momentZ = input.get(ProfileQuantity.MOMENT_Z);
        double torque = input.get(ProfileQuantity.TORQUE);
        boolean loaded = force != 0.0 || momentY != 0.0 || momentZ != 0.0 || torque != 0.0;
        double strain = force / ea;
        double det = eiY * eiZ - eiYZ * eiYZ;
        double kappaY = (momentY * eiZ - momentZ * eiYZ) / det;
        double kappaZ = (momentZ * eiY - momentY * eiYZ) / det;
        double shear = shape.isClosed() ? torque / (2.0 * enclosed) : 0.0;

        List<ProfileResult.Wall> walls = new ArrayList<>();
        List<Double> orthotropic = new ArrayList<>();
        String missing = null;
        boolean thick = false;
        for (Section section : sections) {
            ProfileWall wall = section.wall;
            double b = wall.getWidth();
            double n1 = (strain + kappaY * (wall.z1() - zs) + kappaZ * (wall.y1() - ys)) / section.a11;
            double n2 = (strain + kappaY * (wall.z2() - zs) + kappaZ * (wall.y2() - ys)) / section.a11;
            double bending = (kappaY * wall.getCos() - kappaZ * wall.getSin()) / section.d11;
            double twisting = shape.isClosed() ? 0.0 : 2.0 * torque / (gj * section.d66);

            double[][] d = section.laminate.getDMatrix();
            double bucklingLoad = switch (wall.support()) {
                case BOTH_EDGES -> LocalBuckling.getBothEdges(d, b);
                case ONE_EDGE -> LocalBuckling.getOneEdge(section.laminate, b, length);
                case NONE -> Double.NaN;
            };
            orthotropic.add(switch (wall.support()) {
                case BOTH_EDGES -> LocalBuckling.getBothEdgesOrthotropic(d, b);
                case ONE_EDGE -> LocalBuckling.getOneEdgeOrthotropic(d, b, length);
                case NONE -> Double.NaN;
            });
            double compression = -Math.min(n1, n2);
            double scale = Math.abs(force) / b + (Math.abs(momentY) + Math.abs(momentZ)) / (b * b);
            // Rundungsreste am neutralen Punkt sind kein Druck
            double bucklingReserve = compression > 1.0E-12 * scale ? bucklingLoad / compression : Double.NaN;

            double strength = Double.NaN;
            if (loaded) {
                double min = Double.POSITIVE_INFINITY;
                for (double n : new double[]{n1, n2}) {
                    // Das Vorzeichen des Schubs in der Wand hängt von der Blickrichtung ab, maßgebend ist das ungünstigere
                    for (double sign : torque == 0.0 ? new double[]{1.0} : new double[]{1.0, -1.0}) {
                        Loads loads = new Loads();
                        loads.setN_x(n);
                        loads.setN_xy(sign * shear);
                        loads.setM_x(bending);
                        loads.setM_xy(sign * twisting);
                        CLT_LaminateResult result = CLT_Calculator.calculate(section.laminate, loads, new Strains(), new boolean[6]);
                        for (CLT_LayerResult layer : CLT_Calculator.getLayerResults(section.laminate, result.getLoads(), result.getStrains())) {
                            // Math.min gibt NaN weiter
                            min = Math.min(min, Math.min(layer.getRr_lower().getMinimalReserveFactor(), layer.getRr_upper().getMinimalReserveFactor()));
                        }
                    }
                }
                strength = Double.isInfinite(min) ? Double.NaN : min;
                if (Double.isNaN(min)) {
                    missing = text("missing");
                }
            }
            thick |= b < 5.0 * section.laminate.getTges();
            walls.add(new ProfileResult.Wall(wall, n1, n2, shear, bucklingLoad, bucklingReserve, strength));
        }
        for (double value : new double[]{ea, eiY, eiZ, gj, columnLoad}) {
            if (!Double.isFinite(value) || value <= 0.0) {
                throw new ArithmeticException(text("error.stiffness"));
            }
        }

        double e = ea / area;
        ProfileResult.Stiffener stiffener = new ProfileResult.Stiffener(e, gj / j, area, eiY / e, j, mass / area,
                zs - getSide(sections, -1.0), getSide(sections, 1.0) - zs);

        List<String> notes = new ArrayList<>();
        if (missing != null) {
            notes.add(missing);
        }
        if (thick) {
            notes.add(text("warning.thick"));
        }
        if (force < 0.0 && (shape == ProfileShape.C || shape == ProfileShape.L || shape == ProfileShape.T)) {
            notes.add(text("flexuralTorsional"));
        }
        if (force < 0.0 && (momentY != 0.0 || momentZ != 0.0)) {
            notes.add(text("beamColumn"));
        }
        if (torque != 0.0) {
            notes.add(text(shape.isClosed() ? "torsion.closed" : "torsion.open"));
        }
        double columnReserve = force < 0.0 ? columnLoad / -force : Double.NaN;
        RawResult raw = new RawResult(createRaw(input, sections, walls, orthotropic, ea, ys, zs, eiY, eiZ, eiYZ, eiMin, gj, mass, columnLoad, columnReserve, stiffener), notes);
        return new ProfileResult(ea, ys, zs, eiY, eiZ, eiYZ, eiMin, gj, mass, columnLoad, List.copyOf(walls), columnReserve, stiffener, raw);
    }

    /** @return Höhe der äußersten Fläche unten (-1) oder oben (1) */
    private static double getSide(List<Section> sections, double sign) {
        double side = Double.NEGATIVE_INFINITY;
        for (Section section : sections) {
            double half = 0.5 * section.laminate.getTges() * Math.abs(section.wall.getCos());
            side = Math.max(side, Math.max(sign * section.wall.z1(), sign * section.wall.z2()) + half);
        }
        return sign * side;
    }

    private static List<RawQuantity> createRaw(ProfileInput input, List<Section> sections, List<ProfileResult.Wall> walls, List<Double> orthotropic, double ea,
            double ys, double zs, double eiY, double eiZ, double eiYZ, double eiMin, double gj, double mass, double columnLoad, double columnReserve,
            ProfileResult.Stiffener stiffener) {
        List<String> rows = walls.stream().map(wall -> wall.wall().part().name().toLowerCase(Locale.ROOT)).toList();
        double[][] geometry = new double[rows.size()][];
        double[][] buckling = new double[rows.size()][];
        double[][] loads = new double[rows.size()][];
        double[][] reserves = new double[rows.size()][];
        for (int i = 0; i < rows.size(); i++) {
            Section s = sections.get(i);
            ProfileResult.Wall wall = walls.get(i);
            geometry[i] = new double[]{s.wall.y1(), s.wall.z1(), s.wall.y2(), s.wall.z2(), s.laminate.getTges(), s.a11, s.a66, s.d11, s.d66};
            buckling[i] = new double[]{wall.bucklingLoad(), orthotropic.get(i)};
            loads[i] = new double[]{wall.n1(), wall.n2(), wall.shear()};
            reserves[i] = new double[]{wall.bucklingReserve(), wall.strengthReserve()};
        }
        List<RawQuantity> raw = new ArrayList<>(input.toRaw("profile"));
        raw.add(new RawQuantity("profile.wall", "", rows, List.of("y1", "z1", "y2", "z2", "t", "a11", "a66", "d11", "d66"), geometry));
        raw.add(RawQuantity.of("profile.ea", "N", ea));
        raw.add(RawQuantity.of("profile.centroid", "mm", List.of("y", "z"), ys, zs));
        raw.add(RawQuantity.of("profile.ei_y", "Nmm^2", eiY));
        raw.add(RawQuantity.of("profile.ei_z", "Nmm^2", eiZ));
        raw.add(RawQuantity.of("profile.ei_yz", "Nmm^2", eiYZ));
        raw.add(RawQuantity.of("profile.ei_min", "Nmm^2", eiMin));
        raw.add(RawQuantity.of("profile.gj", "Nmm^2", gj));
        raw.add(RawQuantity.of("profile.mass", "t/mm", mass));
        raw.add(RawQuantity.of("profile.p_column", "N", columnLoad));
        raw.add(new RawQuantity("profile.n_local", "N/mm", rows, List.of("n_local", "d16_d26_neglected"), buckling));
        raw.add(new RawQuantity("profile.wall_load", "N/mm", rows, List.of("n1", "n2", "shear"), loads));
        if (!Double.isNaN(columnReserve)) {
            raw.add(RawQuantity.of("profile.rf_column", "", columnReserve));
        }
        raw.add(new RawQuantity("profile.rf", "", rows, List.of("local_buckling", "strength"), reserves));
        raw.add(RawQuantity.of("profile.stiffener", "", List.of("E", "G", "A", "I_own", "I_lower_side", "I_upper_side", "J", "rho", "z_lower_side", "z_upper_side"),
                stiffener.e(), stiffener.g(), stiffener.area(), stiffener.ownI(), stiffener.getI(true), stiffener.getI(false), stiffener.j(), stiffener.density(),
                stiffener.lower(), stiffener.upper()));
        return raw;
    }
}
