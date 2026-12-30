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

import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_Layer;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.Loads;
import de.elamx.clt.Strains;
import de.elamx.clt.pressurevessel.TubeBuckling.Load;
import de.elamx.clt.pressurevessel.TubeBuckling.Mode;
import de.elamx.clt.pressurevessel.TubeResult.Kind;
import de.elamx.clt.pressurevessel.TubeResult.Share;
import de.elamx.clt.pressurevessel.TubeResult.Side;
import de.elamx.core.RawQuantity;
import de.elamx.core.RawResult;
import de.elamx.laminate.StressStrainState;
import de.elamx.mathtools.MatrixTools;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.openide.util.NbBundle;

/**
 * Dünnwandiges Rohr unter Axialkraft, Biegung, Torsion und Druck. Abminderung und Interaktion nach NASA/SP-8007-2020/REV 2,
 * die klassischen Beullasten aus {@link TubeBuckling}. Die lineare Summe der Anteile ist sicher, denn der Bereich ohne Beulen
 * ist konvex; Zugkraft und Innendruck werden nicht zugunsten angesetzt.
 */
public final class Tube {

    /** Abminderung bei Außendruck nach SP-8007 */
    static final double KNOCKDOWN_PRESSURE = 0.75;
    /** Abminderung bei Torsion nach SP-8007 */
    static final double KNOCKDOWN_TORSION = 0.67;

    private Tube() {
    }

    /** @throws ArithmeticException mit Meldung, wenn sich das Rohr nicht berechnen lässt */
    public static TubeResult calc(CLT_Laminate laminate, PressureVesselInput input) {
        double t = laminate.getTges();
        input.checkInput(t);
        double r = input.getMeanRadius(t);
        TubeInput tube = input.getTube();
        double p = input.getPressure();
        double force = tube.get(TubeQuantity.AXIAL_FORCE);
        double moment = Math.abs(tube.get(TubeQuantity.BENDING_MOMENT));
        double torque = tube.get(TubeQuantity.TORQUE);

        List<String> notes = new ArrayList<>();
        List<RawQuantity> raw = new ArrayList<>();
        raw.add(RawQuantity.of("tube.input.pressure", "MPa", p));
        raw.add(RawQuantity.of("tube.input.radius", "mm", input.getRadius()));
        raw.add(RawQuantity.of("tube.input.radiustype", "", input.getRadiusType()));
        raw.addAll(tube.toRaw("tube"));
        raw.add(RawQuantity.of("tube.input.end_caps", "", tube.isEndCaps() ? 1.0 : 0.0));
        raw.add(RawQuantity.of("tube.mean_radius", "mm", r));

        Side tension = getSide(laminate, input, 1);
        Side compression = moment == 0.0 ? null : getSide(laminate, input, -1);
        double nForce = force / (2.0 * Math.PI * r);
        double nBending = moment / (Math.PI * r * r);
        double nShear = torque / (2.0 * Math.PI * r * r);
        raw.add(RawQuantity.of("tube.n", "N/mm", List.of("nx_force", "nx_bending", "nx_pressure", "ny_pressure", "nxy_torque"),
                nForce, nBending, tube.isEndCaps() ? 0.5 * p * r : 0.0, p * r, nShear));

        double[][] a = MatrixTools.getInverse(laminate.getAMatrix());
        double ea = 2.0 * Math.PI * r / a[0][0];
        double ei = Math.PI * r * r * r / a[0][0];
        double gj = 2.0 * Math.PI * r * r * r / a[2][2];
        double twist = torque / gj;
        raw.add(RawQuantity.of("tube.stiffness", "", List.of("EA [N]", "EI [Nmm^2]", "GJ [Nmm^2]"), ea, ei, gj));
        raw.add(RawQuantity.of("tube.twist", "rad/mm", twist));

        double[][] abd = getCentered(laminate);
        if (r < 10.0 * t) {
            notes.add(text("thick"));
        }
        if (isUnsymmetric(abd, t)) {
            notes.add(text("unsymmetric"));
        }

        List<Share> shares = new ArrayList<>();
        double reserve = Double.NaN;
        if (force < 0.0 || moment > 0.0 || torque != 0.0 || p < 0.0) {
            if (tube.isGiven(TubeQuantity.LENGTH)) {
                reserve = addBuckling(abd, r, tube, p, Math.max(0.0, -nForce), nBending, nShear, shares, raw, notes);
            } else {
                notes.add(text("noLength"));
            }
        }
        addLayers(raw, tension, compression);
        return new TubeResult(tension, compression, ea, ei, gj, twist, List.copyOf(shares), reserve, new RawResult(List.copyOf(raw), List.copyOf(notes)));
    }

    private static Side getSide(CLT_Laminate laminate, PressureVesselInput input, int side) {
        double t = laminate.getTges();
        Loads loads = new Loads();
        input.setLoads(loads, t, side);
        double nx = loads.getN_x();
        double ny = loads.getN_y();
        double nxy = loads.getN_xy();
        Strains strains = new Strains();
        CLT_Calculator.determineValues(laminate, loads, strains, input.isUseStrains());
        CLT_LayerResult[] layers = CLT_Calculator.getLayerResults_radial(laminate, loads, strains, input.getMeanRadius(t));
        double min = Double.POSITIVE_INFINITY;
        int layer = 0;
        for (int i = 0; i < layers.length; i++) {
            for (double value : new double[]{layers[i].getRr_lower().getMinimalReserveFactor(), layers[i].getRr_upper().getMinimalReserveFactor()}) {
                // Ein nicht bestimmbarer Reservefaktor darf nicht untergehen
                if (!Double.isNaN(min) && !(value >= min)) {
                    min = value;
                    layer = i + 1;
                }
            }
        }
        return new Side(nx, ny, nxy, strains.getEpsilon_x(), strains.getEpsilon_y(), layers, min, layer);
    }

    /** @return ABD-Matrix bezogen auf die Mitte der Wand statt auf die Bezugsebene des Laminats */
    static double[][] getCentered(CLT_Laminate laminate) {
        CLT_Layer top = laminate.getCLTLayers()[0];
        double offset = top.getZm() + 0.5 * (top.getLayer().getThickness() - laminate.getTges());
        double[][] a = laminate.getAMatrix();
        double[][] b = laminate.getBMatrix();
        double[][] d = laminate.getDMatrix();
        double[][] abd = new double[6][6];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                abd[i][j] = a[i][j];
                abd[i][j + 3] = b[i][j] - offset * a[i][j];
                abd[i + 3][j] = abd[i][j + 3];
                abd[i + 3][j + 3] = d[i][j] - 2.0 * offset * b[i][j] + offset * offset * a[i][j];
            }
        }
        return abd;
    }

    private static boolean isUnsymmetric(double[][] abd, double t) {
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (Math.abs(abd[i][j + 3]) > 1.0E-9 * abd[0][0] * t) {
                    return true;
                }
            }
        }
        return false;
    }

    /** @return D − B·A⁻¹·B, die Biegesteifigkeit ohne behinderte Dehnung */
    private static double[][] getReducedBending(double[][] abd) {
        double[][] a = new double[3][3];
        double[][] b = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                a[i][j] = abd[i][j];
                b[i][j] = abd[i][j + 3];
            }
        }
        double[][] bab = MatrixTools.MatMult(b, MatrixTools.MatMult(MatrixTools.getInverse(a), b));
        double[][] d = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                d[i][j] = abd[i + 3][j + 3] - bab[i][j];
            }
        }
        return d;
    }

    private static double addBuckling(double[][] abd, double r, TubeInput tube, double p, double nForce, double nBending, double nShear,
            List<Share> shares, List<RawQuantity> raw, List<String> notes) {
        double length = tube.get(TubeQuantity.LENGTH);
        TubeBuckling buckling = new TubeBuckling(abd, r, length);
        // Bei unsymmetrischem Aufbau ist die wirksame Biegesteifigkeit kleiner als D
        double[][] d = getReducedBending(abd);
        double ex = abd[0][0];
        double ey = abd[1][1];
        double exy = abd[0][1];
        double phi = Math.sqrt(r / Math.sqrt(Math.sqrt(d[0][0] * d[1][1] / (ex * ey)))) / 29.8;
        double gammaAxial = 1.0 - 0.901 * (1.0 - Math.exp(-phi));
        double gammaBending = 1.0 - 0.731 * (1.0 - Math.exp(-phi));
        raw.add(RawQuantity.of("tube.gamma", "", List.of("phi", "axial", "bending", "pressure", "torsion"), phi, gammaAxial, gammaBending, KNOCKDOWN_PRESSURE, KNOCKDOWN_TORSION));

        List<String> compared = List.of("coupled", "a16_a26_b16_b26_d16_d26_neglected");
        List<String> modes = new ArrayList<>();
        List<double[]> waves = new ArrayList<>();
        // Summe ohne die Kopplungen, nur zum Vergleich
        double simple = 0.0;
        if (nForce > 0.0 || nBending > 0.0) {
            Mode mode = buckling.critical(Load.AXIAL);
            Mode uncoupled = buckling.uncoupled(Load.AXIAL);
            raw.add(RawQuantity.of("tube.n_classic", "N/mm", compared, mode.load(), uncoupled.load()));
            addMode(modes, waves, "axial", mode, uncoupled);
            if (nForce > 0.0) {
                shares.add(new Share(Kind.AXIAL, nForce, mode.load(), gammaAxial, gammaAxial * mode.load(), mode.axial(), mode.circumferential()));
                simple += nForce / (gammaAxial * uncoupled.load());
            }
            if (nBending > 0.0) {
                shares.add(new Share(Kind.BENDING, nBending, mode.load(), gammaBending, gammaBending * mode.load(), mode.axial(), mode.circumferential()));
                simple += nBending / (gammaBending * uncoupled.load());
            }
            checkAccuracy(mode, uncoupled, notes);
        }
        if (nShear != 0.0) {
            Mode mode = buckling.critical(nShear > 0.0 ? Load.TORSION_POSITIVE : Load.TORSION_NEGATIVE);
            double c = (ex * ey - exy * exy) / ey;
            double area = 2.0 * Math.PI * r * r;
            double formula = KNOCKDOWN_TORSION * 21.75 * Math.pow(abd[4][4], 0.625) * Math.pow(c, 0.375) * Math.pow(r, 1.25) / Math.sqrt(length);
            double validity = Math.pow(abd[4][4] / abd[3][3], 5.0 / 6.0) * Math.sqrt(c / (12.0 * abd[3][3])) * length * length / r;
            double shell = KNOCKDOWN_TORSION * mode.load() * area;
            boolean valid = validity >= 500.0;
            double allowable = valid ? Math.min(formula, shell) : shell;
            raw.add(RawQuantity.of("tube.t_validity", "", validity));
            raw.add(RawQuantity.of("tube.t_allowable", "Nmm", List.of("used", "shell_theory", "sp8007"), allowable, shell, formula));
            addMode(modes, waves, "torsion", mode, null);
            shares.add(new Share(Kind.TORSION, Math.abs(nShear), allowable / area / KNOCKDOWN_TORSION, KNOCKDOWN_TORSION, allowable / area, mode.axial(), mode.circumferential()));
            simple += valid ? Math.abs(nShear) * area / formula : Double.NaN;
        }
        if (p < 0.0) {
            Load load = tube.isEndCaps() ? Load.HYDROSTATIC : Load.LATERAL;
            Mode mode = buckling.critical(load);
            Mode uncoupled = buckling.uncoupled(load);
            raw.add(RawQuantity.of("tube.p_classic", "MPa", compared, mode.load(), uncoupled.load()));
            addMode(modes, waves, "pressure", mode, uncoupled);
            shares.add(new Share(Kind.PRESSURE, -p, mode.load(), KNOCKDOWN_PRESSURE, KNOCKDOWN_PRESSURE * mode.load(), mode.axial(), mode.circumferential()));
            simple += -p / (KNOCKDOWN_PRESSURE * uncoupled.load());
        }
        raw.add(new RawQuantity("tube.modes", "", List.copyOf(modes), List.of("m", "n"), waves.toArray(new double[0][])));
        double sum = 0.0;
        List<String> names = new ArrayList<>();
        double[] ratios = new double[shares.size()];
        for (int i = 0; i < ratios.length; i++) {
            ratios[i] = shares.get(i).ratio();
            names.add(shares.get(i).kind().name().toLowerCase(Locale.ROOT));
            sum += ratios[i];
        }
        raw.add(RawQuantity.of("tube.ratio", "", names, ratios));
        raw.add(RawQuantity.of("tube.rf_buckling", "", compared, 1.0 / sum, 1.0 / simple));
        if (!Double.isFinite(sum)) {
            throw new ArithmeticException(text("noBuckling"));
        }
        return 1.0 / sum;
    }

    private static void addMode(List<String> names, List<double[]> waves, String name, Mode mode, Mode uncoupled) {
        names.add(name);
        waves.add(new double[]{mode.axial(), mode.circumferential()});
        if (uncoupled != null) {
            names.add(name + "_neglected");
            waves.add(new double[]{uncoupled.axial(), uncoupled.circumferential()});
        }
    }

    private static void checkAccuracy(Mode mode, Mode uncoupled, List<String> notes) {
        if (mode.load() < 0.95 * uncoupled.load()) {
            notes.add(NbBundle.getMessage(Tube.class, "Tube.coupling", Math.round(100.0 * (1.0 - mode.load() / uncoupled.load()))));
        }
    }

    private static void addLayers(List<RawQuantity> raw, Side tension, Side compression) {
        raw.add(RawQuantity.of("tube.strain", "", List.of("epsilon_x", "epsilon_y"), tension.epsilonX(), tension.epsilonY()));
        addLayers(raw, compression == null ? "tube.layers" : "tube.layers_tension_side", tension);
        if (compression != null) {
            addLayers(raw, "tube.layers_compression_side", compression);
        }
        double min = compression == null || Double.isNaN(tension.reserveFactor()) ? tension.reserveFactor()
                : compression.reserveFactor() >= tension.reserveFactor() ? tension.reserveFactor() : compression.reserveFactor();
        raw.add(RawQuantity.of("tube.rf_strength", "", min));
    }

    private static void addLayers(List<RawQuantity> raw, String id, Side side) {
        List<String> rows = new ArrayList<>();
        double[][] values = new double[2 * side.layers().length][];
        for (int i = 0; i < side.layers().length; i++) {
            CLT_LayerResult layer = side.layers()[i];
            rows.add((i + 1) + " upper");
            values[2 * i] = getValues(layer.getSss_upper(), layer.getRr_upper().getMinimalReserveFactor());
            rows.add((i + 1) + " lower");
            values[2 * i + 1] = getValues(layer.getSss_lower(), layer.getRr_lower().getMinimalReserveFactor());
        }
        raw.add(new RawQuantity(id, "", rows, List.of("sigma_par [MPa]", "sigma_nor [MPa]", "tau [MPa]", "rf"), values));
    }

    private static double[] getValues(StressStrainState state, double reserve) {
        double[] stress = state.getStress();
        return new double[]{stress[0], stress[1], stress[2], reserve};
    }

    private static String text(String key) {
        return NbBundle.getMessage(Tube.class, "Tube." + key);
    }
}
