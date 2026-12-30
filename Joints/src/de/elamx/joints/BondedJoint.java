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

import de.elamx.clt.CLT_Laminate;
import de.elamx.core.RawQuantity;
import de.elamx.core.RawResult;
import java.util.ArrayList;
import java.util.List;
import org.openide.util.NbBundle;

/**
 * Schub- und Schälspannung in der Klebschicht, linear elastisch. Schub nach Volkersen (1938) und Goland/Reissner (1944),
 * Momentenfaktor nach L. J. Hart-Smith: Adhesive-Bonded Single-Lap Joints, NASA CR-112236 (1973); doppelt überlappt nach
 * NASA CR-112235. Anders als dort geht in die Schälspannung auch die Querkraft am Ende der Überlappung ein, sonst läge sie rund
 * ein Zehntel zu niedrig.
 */
public final class BondedJoint {

    private static final int POINTS = 121;

    private BondedJoint() {
    }

    private static String text(String key, Object... parameters) {
        return NbBundle.getMessage(BondedJoint.class, "BondedJoint." + key, parameters);
    }

    /** @return Meldung, warum nicht gerechnet werden kann, oder {@code null} */
    public static String getInputError(CLT_Laminate laminate, BondedJointInput input) {
        double load = input.get(BondQuantity.LOAD);
        if (Double.isNaN(load) || load == 0.0) {
            return text("error.load");
        }
        if (load < 0.0) {
            return text("error.compression");
        }
        List<String> missing = new ArrayList<>();
        if (!input.isGiven(BondQuantity.ADHESIVE_E) && input.getType() == BondedJointInput.Type.SINGLE) {
            missing.add(text("value.e"));
        }
        if (!input.isGiven(BondQuantity.ADHESIVE_G)) {
            missing.add(text("value.g"));
        }
        if (!missing.isEmpty()) {
            return text("missing", String.join(", ", missing));
        }
        if (input.getType() == BondedJointInput.Type.SINGLE && !laminate.isSymmetric()) {
            return text("error.unsymmetric");
        }
        return null;
    }

    /** @return cosh(x)/cosh(end) für |x| &lt;= end, ohne Überlauf */
    private static double coshByCosh(double x, double end) {
        return (Math.exp(x - end) + Math.exp(-x - end)) / (1.0 + Math.exp(-2.0 * end));
    }

    private static double sinhByCosh(double x, double end) {
        return Math.exp(Math.abs(x) - end) * -Math.expm1(-2.0 * Math.abs(x)) / (1.0 + Math.exp(-2.0 * end)) * Math.signum(x);
    }

    private static double coshBySinh(double x, double end) {
        return (Math.exp(x - end) + Math.exp(-x - end)) / -Math.expm1(-2.0 * end);
    }

    private static double[] getPositions(double overlap) {
        double[] positions = new double[POINTS];
        for (int i = 0; i < POINTS; i++) {
            // An den Enden dichter, dort liegen die Spannungsspitzen; beide Enden genau getroffen
            positions[i] = i == POINTS - 1 ? 0.5 * overlap : -0.5 * overlap * Math.cos(Math.PI * i / (POINTS - 1));
        }
        positions[POINTS / 2] = 0.0;
        return positions;
    }

    /**
     * @param laminate dieses Laminat; für x gilt die Lastrichtung
     * @param partner Laminat der Laschen, nur bei doppelter Überlappung
     * @throws ArithmeticException mit Meldung, wenn nicht gerechnet werden kann
     */
    public static BondedJointResult calc(CLT_Laminate laminate, CLT_Laminate partner, BondedJointInput input) {
        String error = getInputError(laminate, input);
        if (error != null) {
            throw new ArithmeticException(error);
        }
        List<RawQuantity> raw = new ArrayList<>(input.toRaw("bond"));
        BondedJointResult result = input.getType() == BondedJointInput.Type.SINGLE ? calcSingle(laminate, input, raw) : calcDouble(laminate, partner, input, raw);
        if (!Double.isFinite(result.maxShear()) || result.peel() != null && !Double.isFinite(result.maxPeel())) {
            throw new ArithmeticException(text("error.stiffness"));
        }
        return result;
    }

    private static BondedJointResult calcSingle(CLT_Laminate laminate, BondedJointInput input, List<RawQuantity> raw) {
        double p = input.get(BondQuantity.LOAD);
        double length = input.get(BondQuantity.OVERLAP);
        double eta = input.get(BondQuantity.BOND_THICKNESS);
        double ea = input.get(BondQuantity.ADHESIVE_E);
        double g = input.get(BondQuantity.ADHESIVE_G);
        double t = laminate.getTges();
        double d = laminate.getDMatrix()[0][0];
        double a11 = laminate.getInvABDMatrix()[0][0];
        double c = length / 2.0;
        double e = (t + eta) / 2.0;
        double xi = Math.sqrt(p / d);
        double k = 1.0 / (1.0 + xi * c + xi * c * xi * c / 6.0);
        double m0 = k * p * e;
        double v = (2.0 * p * e - 2.0 * m0) / length;

        double beta = Math.sqrt(g / eta * (2.0 * a11 + 2.0 * e * e / d));
        // Anstieg der Schubspannung am Ende; tau = slope/beta * cosh(beta s)/sinh(beta c) + constant
        double slope = g / eta * (a11 * p + e * m0 / d);
        double constant = (p - 2.0 * slope / (beta * beta)) / length;

        double chi = Math.pow(ea / (2.0 * eta * d), 0.25);
        double x = chi * c;
        double sin = Math.sin(x);
        double cos = Math.cos(x);
        double tanh = Math.tanh(x);
        // Beiwerte, mit cosh(x) multipliziert, damit lange Fugen nicht überlaufen
        double r1 = v * chi;
        double r2 = ea * m0 / (eta * d) / (2.0 * chi * chi);
        double m11 = sin + cos * tanh;
        double m12 = sin - cos * tanh;
        double m21 = -sin * tanh;
        double m22 = cos;
        double det = m11 * m22 - m12 * m21;
        double a = (r1 * m22 - m12 * r2) / det;
        double b = (m11 * r2 - m21 * r1) / det;

        double[] positions = getPositions(length);
        double[] shear = new double[positions.length];
        double[] peel = new double[positions.length];
        double maxShear = 0.0;
        double maxPeel = 0.0;
        for (int i = 0; i < positions.length; i++) {
            double s = positions[i];
            shear[i] = slope / beta * coshBySinh(beta * s, beta * c) + constant;
            peel[i] = a * Math.cos(chi * s) * coshByCosh(chi * s, x) + b * Math.sin(chi * s) * sinhByCosh(chi * s, x);
            maxShear = Math.max(maxShear, Math.abs(shear[i]));
            maxPeel = Math.max(maxPeel, peel[i]);
        }

        raw.add(RawQuantity.of("bond.a11", "mm/N", a11));
        raw.add(RawQuantity.of("bond.d11", "Nmm", d));
        raw.add(RawQuantity.of("bond.e", "mm", e));
        raw.add(RawQuantity.of("bond.xi", "1/mm", xi));
        raw.add(RawQuantity.of("bond.k", "", k));
        raw.add(RawQuantity.of("bond.m0", "N", m0));
        raw.add(RawQuantity.of("bond.v", "N/mm", v));
        raw.add(RawQuantity.of("bond.beta", "1/mm", beta));
        raw.add(RawQuantity.of("bond.chi", "1/mm", chi));
        List<String> notes = new ArrayList<>();
        notes.add(text("elastic"));
        if (t > 3.0) {
            notes.add(text("warning.thick"));
        }
        return finish(input, positions, shear, peel, k, p / length, maxShear, maxPeel, raw, notes);
    }

    private static BondedJointResult calcDouble(CLT_Laminate laminate, CLT_Laminate partner, BondedJointInput input, List<RawQuantity> raw) {
        // Halbes Modell: eine Lasche und die halbe Mitte
        double p = input.get(BondQuantity.LOAD) / 2.0;
        double length = input.get(BondQuantity.OVERLAP);
        double s1 = 1.0 / partner.getInvABDMatrix()[0][0];
        double s2 = 0.5 / laminate.getInvABDMatrix()[0][0];
        double lambda = Math.sqrt(input.get(BondQuantity.ADHESIVE_G) / input.get(BondQuantity.BOND_THICKNESS) * (1.0 / s1 + 1.0 / s2));
        double x = lambda * length / 2.0;
        double imbalance = (s1 - s2) / (s1 + s2);
        double[] positions = getPositions(length);
        double[] shear = new double[positions.length];
        double maxShear = 0.0;
        for (int i = 0; i < positions.length; i++) {
            double s = lambda * positions[i];
            shear[i] = p * lambda / 2.0 * (coshBySinh(s, x) - imbalance * sinhByCosh(s, x));
            maxShear = Math.max(maxShear, Math.abs(shear[i]));
        }
        raw.add(RawQuantity.of("bond.stiffness", "N/mm", List.of("lap", "half middle"), s1, s2));
        raw.add(RawQuantity.of("bond.beta", "1/mm", lambda));
        List<String> notes = new ArrayList<>();
        notes.add(text("elastic"));
        notes.add(text("noPeel"));
        if (!laminate.isSymmetric() || !partner.isSymmetric()) {
            notes.add(text("warning.unsymmetric"));
        }
        if (laminate.getTges() > 3.0 || partner.getTges() > 3.0) {
            notes.add(text("warning.thick"));
        }
        return finish(input, positions, shear, null, Double.NaN, p / length, maxShear, Double.NaN, raw, notes);
    }

    private static BondedJointResult finish(BondedJointInput input, double[] positions, double[] shear, double[] peel, double k, double meanShear,
            double maxShear, double maxPeel, List<RawQuantity> raw, List<String> notes) {
        double shearReserve = input.get(BondQuantity.ALLOW_SHEAR) / maxShear;
        double peelReserve = input.get(BondQuantity.ALLOW_PEEL) / maxPeel;
        List<String> missing = new ArrayList<>();
        if (Double.isNaN(shearReserve)) {
            missing.add(text("value.shear"));
        }
        if (peel != null && Double.isNaN(peelReserve)) {
            missing.add(text("value.peel"));
        }
        if (!missing.isEmpty()) {
            notes.add(0, text("missing", String.join(", ", missing)));
        }

        List<String> rows = new ArrayList<>();
        double[][] tau = new double[positions.length][];
        double[][] sigma = new double[positions.length][];
        for (int i = 0; i < positions.length; i++) {
            rows.add(Integer.toString(i + 1));
            tau[i] = new double[]{positions[i], shear[i]};
            if (peel != null) {
                sigma[i] = new double[]{positions[i], peel[i]};
            }
        }
        raw.add(new RawQuantity("bond.tau", "", rows, List.of("s [mm]", "tau [MPa]"), tau));
        if (peel != null) {
            raw.add(new RawQuantity("bond.sigma", "", rows, List.of("s [mm]", "sigma [MPa]"), sigma));
        }
        raw.add(RawQuantity.of("bond.tau_mean", "MPa", meanShear));
        raw.add(RawQuantity.of("bond.tau_max", "MPa", maxShear));
        if (peel != null) {
            raw.add(RawQuantity.of("bond.sigma_max", "MPa", maxPeel));
        }
        if (!Double.isNaN(shearReserve)) {
            raw.add(RawQuantity.of("bond.rf_shear", "", shearReserve));
        }
        if (!Double.isNaN(peelReserve)) {
            raw.add(RawQuantity.of("bond.rf_peel", "", peelReserve));
        }
        return new BondedJointResult(positions, shear, peel, k, meanShear, maxShear, maxPeel, shearReserve, peelReserve, new RawResult(raw, notes));
    }
}
