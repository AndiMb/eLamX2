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

import de.elamx.core.RawQuantity;
import de.elamx.core.RawResult;
import de.elamx.laminate.Interlaminar;
import de.elamx.laminate.Material;
import de.elamx.mathtools.MatrixTools;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.openide.util.NbBundle;

/**
 * Interlaminare Schubspannungen aus Querkräften und Schubsteifigkeit des Laminats, aus dem Gleichgewicht über der Dicke bei
 * zylindrischer Biegung in x und y (Rohwer 1988; Rolfes und Rohwer, Int. J. Numer. Meth. Eng. 40 (1997) 51-60). Die Rechnung
 * läuft der klassischen Laminattheorie nach und ändert deren Ergebnisse nicht.
 */
public final class InterlaminarShear {

    /** Zeilen der Spannungen einer Lage */
    public static final int XZ = 0;
    public static final int YZ = 1;
    public static final int S13 = 2;
    public static final int S23 = 3;

    /** Zulässige bezogene Abweichung im Gleichgewicht */
    private static final double TOLERANCE = 1.0e-9;
    private static final double[] GAUSS_POINTS = {-Math.sqrt(0.6), 0.0, Math.sqrt(0.6)};
    private static final double[] GAUSS_WEIGHTS = {5.0 / 9.0, 8.0 / 9.0, 5.0 / 9.0};

    private InterlaminarShear() {
    }

    /**
     * Schubspannungen einer Lage. Sie verlaufen quadratisch über die Dicke, angegeben mit der bezogenen Höhe s von -1 (unten) bis
     * 1 (oben).
     *
     * @param coefficients je Spannung die Beiwerte von 1, s und s²
     * @param reserveFactor kleinster Reservefaktor der Lage, NaN ohne Festigkeiten
     * @param criticalPosition bezogene Höhe, an der er auftritt
     */
    public record Ply(CLT_Layer layer, double[][] coefficients, double reserveFactor, double criticalPosition) {

        /** @param stress {@link #XZ}, {@link #YZ}, {@link #S13} oder {@link #S23} */
        public double getStress(int stress, double s) {
            return evaluate(coefficients[stress], s);
        }

        /** @return Spannung mit dem größten Betrag in der Lage, mit Vorzeichen */
        public double getExtremeStress(int stress) {
            double[] c = coefficients[stress];
            double vertex = c[2] == 0.0 ? 1.0 : Math.clamp(-c[1] / (2.0 * c[2]), -1.0, 1.0);
            double extreme = getStress(stress, vertex);
            for (double s : new double[]{-1.0, 1.0}) {
                if (Math.abs(getStress(stress, s)) > Math.abs(extreme)) {
                    extreme = getStress(stress, s);
                }
            }
            return extreme;
        }

        /** @return z-Koordinate zur bezogenen Höhe */
        public double getZ(double s) {
            return layer.getZm() + 0.5 * s * layer.getLayer().getThickness();
        }
    }

    /**
     * Ergebnis der Rechnung.
     *
     * @param plies Lagen in der Reihenfolge des Laminats
     * @param stiffness Schubsteifigkeit H in N/mm, {@code null}, wenn G13 oder G23 fehlt
     * @param correction Schubkorrekturfaktoren k1 und k2, {@code null} wie bei H
     * @param critical Lage mit dem kleinsten Reservefaktor, {@code null}, wenn er nicht für alle Lagen bekannt ist oder keine
     * Schubspannung wirkt
     */
    public record Result(List<Ply> plies, double[][] stiffness, double[] correction, Ply critical, RawResult raw) {

        public double getMinimalReserveFactor() {
            return critical == null ? Double.NaN : critical.reserveFactor();
        }
    }

    /**
     * @param qx Querkraft Qx in N/mm
     * @param qy Querkraft Qy in N/mm
     * @throws ArithmeticException mit Meldung, wenn das Gleichgewicht nicht aufgeht
     */
    public static Result calc(CLT_Laminate laminate, double qx, double qy) {
        CLT_Layer[] layers = laminate.getCLTLayers();
        CLT_Layer[] bottomUp = layers.clone();
        Arrays.sort(bottomUp, Comparator.comparingDouble(CLT_Layer::getZm));
        double[][] b = laminate.getbMatrix();
        double[][] d = laminate.getdMatrix();

        // Kraftanteil F(z) = -∫ Q(b + ζ·d) dζ ab der Unterseite, je Lage als Beiwerte von 1, s und s²
        double[][][][] flow = new double[layers.length][][][];
        double[][] lower = new double[3][3];
        double[][] integral = new double[3][3];
        double scale = 0.0;
        for (int i = 0; i < bottomUp.length; i++) {
            CLT_Layer layer = bottomUp[i];
            double half = 0.5 * layer.getLayer().getThickness();
            double[][] qb = MatrixTools.MatMult(layer.getQMatGlobal(), b);
            double[][] qd = MatrixTools.MatMult(layer.getQMatGlobal(), d);
            flow[i] = new double[3][3][];
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    double linear = -half * (qb[row][col] + layer.getZm() * qd[row][col]);
                    double square = -0.5 * half * half * qd[row][col];
                    double[] c = {lower[row][col] + linear - square, linear, square};
                    flow[i][row][col] = c;
                    lower[row][col] = evaluate(c, 1.0);
                    integral[row][col] += 2.0 * half * (c[0] + c[2] / 3.0);
                    scale = Math.max(scale, Math.max(Math.abs(c[0]), Math.abs(lower[row][col])));
                }
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                // Verneint, damit auch NaN auffällt
                if (!(Math.abs(lower[row][col]) <= TOLERANCE * scale) || !(Math.abs(integral[row][col] - (row == col ? 1.0 : 0.0)) <= TOLERANCE)) {
                    throw new ArithmeticException(text("error.check"));
                }
            }
        }

        List<String> notes = new ArrayList<>();
        boolean stiffnessKnown = !addMissing(notes, layers, "missing.stiffness", new String[]{"G13", "G23"}, Material::getG13, Material::getG23);
        boolean loaded = qx != 0.0 || qy != 0.0;
        if (loaded) {
            addMissing(notes, layers, "missing.strength", new String[]{"R13", "R23"},
                    material -> strength(material, Interlaminar.R13), material -> strength(material, Interlaminar.R23));
        }
        if (!laminate.isSymmetric()) {
            notes.add(text("unsymmetric"));
        }
        notes.add(text("scope"));

        Ply[] plies = new Ply[layers.length];
        double[][] compliance = new double[2][2];
        double[] shear = new double[2];
        for (int i = 0; i < bottomUp.length; i++) {
            CLT_Layer layer = bottomUp[i];
            double angle = Math.toRadians(layer.getLayer().getAngle());
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double[][][] f = flow[i];
            // Zeile: τxz, τyz; Spalte: Qx, Qy
            double[][][] p = {{f[0][0], f[2][1]}, {f[2][0], f[1][1]}};
            double[] xz = combine(p[0][0], qx, p[0][1], qy);
            double[] yz = combine(p[1][0], qx, p[1][1], qy);
            Ply ply = new Ply(layer, new double[][]{xz, yz, combine(xz, cos, yz, sin), combine(xz, -sin, yz, cos)}, Double.NaN, 0.0);
            plies[Arrays.asList(layers).indexOf(layer)] = withReserveFactor(ply);
            if (stiffnessKnown) {
                Material material = layer.getLayer().getMaterial();
                double thickness = layer.getLayer().getThickness();
                double g13 = material.getG13();
                double g23 = material.getG23();
                double[][] flexibility = {{cos * cos / g13 + sin * sin / g23, sin * cos * (1.0 / g13 - 1.0 / g23)},
                    {sin * cos * (1.0 / g13 - 1.0 / g23), sin * sin / g13 + cos * cos / g23}};
                for (int point = 0; point < GAUSS_POINTS.length; point++) {
                    double weight = 0.5 * thickness * GAUSS_WEIGHTS[point];
                    for (int row = 0; row < 2; row++) {
                        for (int col = 0; col < 2; col++) {
                            for (int k = 0; k < 2; k++) {
                                for (int l = 0; l < 2; l++) {
                                    compliance[row][col] += weight * evaluate(p[k][row], GAUSS_POINTS[point]) * flexibility[k][l]
                                            * evaluate(p[l][col], GAUSS_POINTS[point]);
                                }
                            }
                        }
                    }
                }
                shear[0] += thickness * (cos * cos * g13 + sin * sin * g23);
                shear[1] += thickness * (sin * sin * g13 + cos * cos * g23);
            }
        }

        double[][] h = null;
        double[] correction = null;
        if (stiffnessKnown) {
            double det = compliance[0][0] * compliance[1][1] - compliance[0][1] * compliance[1][0];
            h = new double[][]{{compliance[1][1] / det, -compliance[0][1] / det}, {-compliance[1][0] / det, compliance[0][0] / det}};
            correction = new double[]{h[0][0] / shear[0], h[1][1] / shear[1]};
        }
        List<Ply> result = List.of(plies);
        return new Result(result, h, correction, getCritical(result), toRaw(result, flow, bottomUp, h, correction, qx, qy, notes));
    }

    private static double evaluate(double[] c, double s) {
        return c[0] + s * (c[1] + s * c[2]);
    }

    private static double[] combine(double[] a, double factorA, double[] b, double factorB) {
        double[] sum = new double[a.length];
        for (int i = 0; i < a.length; i++) {
            sum[i] = a[i] * factorA + b[i] * factorB;
        }
        return sum;
    }

    /** Die Ausnutzung ist ein Polynom vierten Grades, ihr Maximum liegt nicht unbedingt an einem Scheitel von τ13 oder τ23. */
    private static Ply withReserveFactor(Ply ply) {
        Material material = ply.layer().getLayer().getMaterial();
        double r13 = strength(material, Interlaminar.R13);
        double r23 = strength(material, Interlaminar.R23);
        if (!(r13 > 0.0) || !(r23 > 0.0)) {
            return ply;
        }
        double[] a = combine(ply.coefficients()[S13], 1.0 / r13, ply.coefficients()[S13], 0.0);
        double[] b = combine(ply.coefficients()[S23], 1.0 / r23, ply.coefficients()[S23], 0.0);
        // Halbe Ableitung der Ausnutzung a² + b²
        double[] slope = {a[0] * a[1] + b[0] * b[1], a[1] * a[1] + 2.0 * a[0] * a[2] + b[1] * b[1] + 2.0 * b[0] * b[2],
            3.0 * (a[1] * a[2] + b[1] * b[2]), 2.0 * (a[2] * a[2] + b[2] * b[2])};
        double best = -1.0;
        double effort = 0.0;
        for (double s : getExtrema(slope)) {
            double value = Math.hypot(evaluate(a, s), evaluate(b, s));
            if (value > effort) {
                effort = value;
                best = s;
            }
        }
        return new Ply(ply.layer(), ply.coefficients(), 1.0 / effort, best);
    }

    /** @return beide Ränder und die Nullstellen des Polynoms dritten Grades zwischen -1 und 1 */
    private static List<Double> getExtrema(double[] slope) {
        // Zwischen den Nullstellen der Ableitung ist das Polynom monoton
        List<Double> limits = new ArrayList<>(List.of(-1.0, 1.0));
        double a = 3.0 * slope[3];
        double b = 2.0 * slope[2];
        double c = slope[1];
        double root = Math.sqrt(b * b - 4.0 * a * c);
        double q = -0.5 * (b + Math.copySign(root, b));
        for (double s : new double[]{q / a, c / q}) {
            if (Math.abs(s) < 1.0) {
                limits.add(s);
            }
        }
        limits.sort(null);
        List<Double> extrema = new ArrayList<>(limits);
        for (int i = 1; i < limits.size(); i++) {
            double lower = limits.get(i - 1);
            double upper = limits.get(i);
            double sign = Math.signum(cubic(slope, lower));
            if (sign * cubic(slope, upper) < 0.0) {
                for (int step = 0; step < 60; step++) {
                    double middle = 0.5 * (lower + upper);
                    if (sign * cubic(slope, middle) > 0.0) {
                        lower = middle;
                    } else {
                        upper = middle;
                    }
                }
                extrema.add(0.5 * (lower + upper));
            }
        }
        return extrema;
    }

    private static double cubic(double[] c, double s) {
        return c[0] + s * (c[1] + s * (c[2] + s * c[3]));
    }

    private static Ply getCritical(List<Ply> plies) {
        Ply critical = null;
        for (Ply ply : plies) {
            if (Double.isNaN(ply.reserveFactor())) {
                return null;
            }
            if (Double.isFinite(ply.reserveFactor()) && (critical == null || ply.reserveFactor() < critical.reserveFactor())) {
                critical = ply;
            }
        }
        return critical;
    }

    private interface Property {

        double get(Material material);
    }

    private static double strength(Material material, String key) {
        Double value = material.getAdditionalValue(key);
        return value == null ? 0.0 : value;
    }

    /** Meldet fehlende Kennwerte je Werkstoff. */
    private static boolean addMissing(List<String> notes, CLT_Layer[] layers, String message, String[] names, Property... properties) {
        Set<String> missing = new LinkedHashSet<>();
        for (CLT_Layer layer : layers) {
            Material material = layer.getLayer().getMaterial();
            for (int i = 0; i < names.length; i++) {
                if (!(properties[i].get(material) > 0.0)) {
                    missing.add(names[i] + " (" + material.getName() + ")");
                }
            }
        }
        if (!missing.isEmpty()) {
            notes.add(text(message, String.join(", ", missing)));
        }
        return !missing.isEmpty();
    }

    private static RawResult toRaw(List<Ply> plies, double[][][][] flow, CLT_Layer[] bottomUp, double[][] h, double[] correction, double qx, double qy,
            List<String> notes) {
        List<String> rows = plies.stream().map(ply -> Integer.toString(ply.layer().getLayer().getNumber())).toList();
        List<RawQuantity> raw = new ArrayList<>();
        raw.add(RawQuantity.of("ilss.q", "N/mm", List.of("x", "y"), qx, qy));
        List<String> flowColumns = new ArrayList<>();
        for (String position : new String[]{"top", "middle", "bottom"}) {
            for (int i = 0; i < 9; i++) {
                flowColumns.add(position + " " + (i / 3 + 1) + (i % 3 + 1));
            }
        }
        double[][] matrix = new double[plies.size()][];
        for (int ply = 0; ply < matrix.length; ply++) {
            double[][][] f = flow[Arrays.asList(bottomUp).indexOf(plies.get(ply).layer())];
            matrix[ply] = new double[27];
            for (int i = 0; i < 27; i++) {
                matrix[ply][i] = evaluate(f[i / 3 % 3][i % 3], 1.0 - i / 9);
            }
        }
        raw.add(new RawQuantity("ilss.f_matrix", "1/mm", rows, flowColumns, matrix));
        String[] ids = {"ilss.tau_xz", "ilss.tau_yz", "ilss.tau_13", "ilss.tau_23"};
        for (int i = 0; i < ids.length; i++) {
            int stress = i;
            raw.add(new RawQuantity(ids[i], "MPa", rows, List.of("top", "middle", "bottom", "max"), plies.stream().map(ply -> new double[]{
                ply.getStress(stress, 1.0), ply.getStress(stress, 0.0), ply.getStress(stress, -1.0), ply.getExtremeStress(stress)}).toArray(double[][]::new)));
        }
        if (h != null) {
            raw.add(new RawQuantity("ilss.h_matrix", "N/mm", List.of("1", "2"), List.of("1", "2"), h));
            raw.add(RawQuantity.of("ilss.k", "", List.of("1", "2"), correction));
        }
        if (plies.stream().anyMatch(ply -> Double.isFinite(ply.reserveFactor()))) {
            raw.add(new RawQuantity("ilss.rf", "", rows, List.of("rf", "z"), plies.stream().map(ply -> new double[]{ply.reserveFactor(),
                ply.getZ(ply.criticalPosition())}).toArray(double[][]::new)));
        }
        return new RawResult(raw, notes);
    }

    private static String text(String key, Object... arguments) {
        return NbBundle.getMessage(InterlaminarShear.class, "InterlaminarShear." + key, arguments);
    }
}
