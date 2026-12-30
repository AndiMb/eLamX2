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
package de.elamx.clt.cutout;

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
import java.util.function.DoubleUnaryOperator;
import org.openide.util.NbBundle;

/**
 * Festigkeit eines symmetrischen Laminats mit Kreisloch unter einachsiger Last in x-Richtung. Punkt- und Mittelwertkriterium nach
 * J. M. Whitney, R. J. Nuismer: Stress Fracture Criteria for Laminated Composites Containing Stress Concentrations,
 * J. Compos. Mater. 8 (1974) 253-265, aber mit dem exakten Spannungsfeld statt des Polynoms.
 */
public final class NotchStrength {

    /** Ab hier ist der Beiwert für die Breite nicht mehr auf der sicheren Seite. */
    private static final double MIN_WIDTH_RATIO = 3.0;
    private static final int POINTS = 61;
    /** Ab diesem Faktor zwischen Spannungsspitze und ausgewerteter Spannung am Lochrand gibt es einen Hinweis. */
    private static final double MAX_PEAK_FACTOR = 1.05;
    /** Schritte von 0,1 Grad auf dem halben Lochrand; die andere Hälfte ist gleich */
    private static final int EDGE_POINTS = 1800;

    private NotchStrength() {
    }

    private static String text(String key, Object... parameters) {
        return NbBundle.getMessage(NotchStrength.class, "NotchStrength." + key, parameters);
    }

    /** @return Grund, warum es für diese Aufgabe keine Kerbfestigkeit gibt, oder {@code null} */
    public static String getProblem(CLT_Laminate laminate, CutoutInput input) {
        // Unterklassen von CircularCutoutGeometry können andere Formen sein
        if (input.getCutoutGeometry().getClass() != CircularCutoutGeometry.class) {
            return text("noCircle");
        }
        if (!laminate.isSymmetric()) {
            return text("unsymmetric");
        }
        double[] loads = input.getLoads();
        for (int i = 1; i < loads.length; i++) {
            if (loads[i] != 0.0) {
                return text("notUniaxial");
            }
        }
        NotchInput notch = input.getNotch();
        if (notch.isGiven(NotchQuantity.WIDTH) && notch.get(NotchQuantity.WIDTH) <= input.getCutoutGeometry().getA()) {
            return text("width");
        }
        return null;
    }

    /** Beiwert für die Plattenbreite nach dem Vorbild isotroper Scheiben. */
    static double getWidthFactor(double diameter, double width) {
        if (Double.isNaN(width)) {
            return 1.0;
        }
        double rest = 1.0 - diameter / width;
        return (2.0 + rest * rest * rest) / (3.0 * rest);
    }

    /** @return Winkel zur Last in Grad und Betrag der größten Spannung am Lochrand, bezogen auf die Spannung weit weg */
    private static double[] getPeak(CLT_Laminate laminate) {
        CutoutInput unit = new CutoutInput(new CircularCutoutGeometry("", 1.0), laminate.getTges(), 0.0, 0.0, 0.0, 0.0, 0.0, 2 * EDGE_POINTS + 1);
        CutoutResult edge = Cutout.calc(laminate, unit);
        double[] stresses = edge.getNAlpha();
        int peak = EDGE_POINTS / 2;
        for (int i = 0; i < EDGE_POINTS; i++) {
            // Bei gleich hohen Spitzen entscheidet nicht die Rundung
            if (Math.abs(stresses[i]) > Math.abs(stresses[peak]) * (1.0 + 1.0E-9)) {
                peak = i;
            }
        }
        return new double[]{edge.getAlpha()[peak], Math.abs(stresses[peak]) / laminate.getTges()};
    }

    static double getRatio(HoleStress field, NotchInput.Method method, double radius, double distance) {
        double end = (radius + distance) / radius;
        // Das Loch macht das Laminat nie fester, auch wenn die Spannung weiter weg unter die äußere sinkt
        return Math.min(1.0, 1.0 / (method == NotchInput.Method.PSC ? field.getStress(end) : field.getAverage(end)));
    }

    /** Berechnet die Kerbfestigkeit; ist sie für diese Aufgabe nicht definiert, steht im Ergebnis der Grund. */
    public static NotchResult calc(CLT_Laminate laminate, CutoutInput input) {
        String problem = getProblem(laminate, input);
        if (problem != null) {
            return new NotchResult(problem, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN, Double.NaN,
                    new double[0], new double[0], new double[0], new double[0], new RawResult(List.of(), List.of(problem)));
        }
        NotchInput notch = input.getNotch();
        double diameter = input.getCutoutGeometry().getA();
        double radius = diameter / 2.0;
        double distance = notch.getDistance();
        double width = notch.get(NotchQuantity.WIDTH);
        double strength0 = notch.get(NotchQuantity.STRENGTH);
        double stress = input.getNXX() / laminate.getTges();

        HoleStress field = new HoleStress(laminate);
        double kt = field.getStress(1.0);
        double widthFactor = getWidthFactor(diameter, width);
        double ratio = getRatio(field, notch.getMethod(), radius, distance);
        double strength = strength0 * ratio / widthFactor;
        double reserveFactor = stress == 0.0 ? Double.NaN : strength / Math.abs(stress);
        if (!Double.isFinite(kt) || !Double.isFinite(strength)) {
            throw new ArithmeticException(NbBundle.getMessage(Cutout.class, "Cutout.error.boundary"));
        }

        double[] positions = new double[POINTS];
        double[] stresses = new double[POINTS];
        double[] radii = new double[POINTS];
        double[] ratios = new double[POINTS];
        double length = Math.max(2.0 * radius, 2.0 * distance);
        double maxRadius = Math.max(3.0 * radius, 5.0 * distance);
        for (int i = 0; i < POINTS; i++) {
            positions[i] = length * i / (POINTS - 1);
            stresses[i] = field.getStress(1.0 + positions[i] / radius);
            radii[i] = maxRadius * i / (POINTS - 1);
            ratios[i] = i == 0 ? 1.0 : getRatio(field, notch.getMethod(), radii[i], distance);
        }

        double[] peak = getPeak(laminate);
        double peakFactor = peak[1] / kt;
        List<String> notes = new ArrayList<>();
        if (peakFactor > MAX_PEAK_FACTOR) {
            notes.add(text("peak", peakFactor, peak[0]));
        }
        if (width / diameter < MIN_WIDTH_RATIO) {
            notes.add(text("narrow"));
        }
        if (stress < 0.0) {
            notes.add(text("compression"));
        }
        if (stress == 0.0) {
            notes.add(text("noLoad"));
        }

        List<RawQuantity> raw = new ArrayList<>();
        raw.add(RawQuantity.of("notch.diameter", "mm", diameter));
        raw.add(RawQuantity.of("notch.distance_" + (notch.getMethod() == NotchInput.Method.PSC ? "d0" : "a0"), "mm", distance));
        if (!Double.isNaN(width)) {
            raw.add(RawQuantity.of("notch.width", "mm", width));
        }
        raw.add(RawQuantity.of("notch.strength0", "MPa", strength0));
        raw.add(RawQuantity.of("notch.stress", "MPa", stress));
        raw.add(RawQuantity.of("notch.kt", "", kt));
        raw.add(RawQuantity.of("notch.peak_factor", "", peakFactor));
        raw.add(RawQuantity.of("notch.peak_angle", "deg", peak[0]));
        raw.add(RawQuantity.of("notch.width_factor", "", widthFactor));
        raw.add(RawQuantity.of("notch.ratio", "", ratio));
        raw.add(RawQuantity.of("notch.sigma_n", "MPa", strength));
        if (!Double.isNaN(reserveFactor)) {
            raw.add(RawQuantity.of("notch.rf", "", reserveFactor));
        }
        raw.add(createCurve("notch.stress_ahead", "y - R", "sigma/sigma_inf", positions, stresses));
        raw.add(createCurve("notch.ratio_over_radius", "R", "sigma_N/sigma_0", radii, ratios));
        return new NotchResult(null, kt, widthFactor, ratio, strength, stress, reserveFactor, radii, ratios, positions, stresses, new RawResult(raw, notes));
    }

    private static RawQuantity createCurve(String id, String x, String y, double[] xs, double[] ys) {
        List<String> rows = new ArrayList<>();
        double[][] values = new double[xs.length][];
        for (int i = 0; i < xs.length; i++) {
            rows.add(Integer.toString(i + 1));
            values[i] = new double[]{xs[i], ys[i]};
        }
        return new RawQuantity(id, "", rows, List.of(x, y), values);
    }

    /**
     * Bestimmt den Abstand d0 oder a0 aus einer gemessenen Kerbfestigkeit.
     *
     * @param measured gemessene Spannung weit weg vom Loch beim Bruch, Betrag
     * @return Abstand in mm
     * @throws ArithmeticException mit Meldung, wenn es keinen gibt
     */
    public static double calibrateDistance(CLT_Laminate laminate, CutoutInput input, double measured) {
        NotchInput notch = input.getNotch();
        String problem = !notch.isUsed() ? text("noStrength") : getProblem(laminate, input);
        if (problem != null) {
            throw new ArithmeticException(problem);
        }
        double diameter = input.getCutoutGeometry().getA();
        double radius = diameter / 2.0;
        double target = measured * getWidthFactor(diameter, notch.get(NotchQuantity.WIDTH)) / notch.get(NotchQuantity.STRENGTH);
        HoleStress field = new HoleStress(laminate);
        double lowest = 1.0 / field.getStress(1.0);
        if (!(target > lowest && target < 1.0)) {
            throw new ArithmeticException(text("notCalibrated", lowest * notch.get(NotchQuantity.STRENGTH) / getWidthFactor(diameter, notch.get(NotchQuantity.WIDTH)),
                    notch.get(NotchQuantity.STRENGTH) / getWidthFactor(diameter, notch.get(NotchQuantity.WIDTH))));
        }
        DoubleUnaryOperator difference = d -> getRatio(field, notch.getMethod(), radius, d) - target;
        double low = 0.0;
        double high = 1.0E-3 * radius;
        while (difference.applyAsDouble(high) < 0.0) {
            low = high;
            high *= 1.5;
            if (high > 1.0E6 * radius) {
                throw new ArithmeticException(text("noDistance"));
            }
        }
        for (int i = 0; i < 100 && high - low > 1.0E-14 * high; i++) {
            double middle = 0.5 * (low + high);
            if (difference.applyAsDouble(middle) < 0.0) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return high;
    }

    /**
     * Festigkeit des Laminats ohne Loch als Spannung, bei der die erste Lage versagt.
     *
     * @param compression ob unter Druck
     * @throws ArithmeticException mit Meldung, wenn Festigkeiten fehlen
     */
    public static double getFirstPlyFailureStress(CLT_Laminate laminate, boolean compression) {
        Loads loads = new Loads();
        loads.setN_x(compression ? -laminate.getTges() : laminate.getTges());
        CLT_LaminateResult result = CLT_Calculator.calculate(laminate, loads, new Strains(), new boolean[6]);
        double min = Double.POSITIVE_INFINITY;
        for (CLT_LayerResult layer : CLT_Calculator.getLayerResults(laminate, result.getLoads(), result.getStrains())) {
            // Math.min gibt NaN weiter
            min = Math.min(min, Math.min(layer.getRr_lower().getMinimalReserveFactor(), layer.getRr_upper().getMinimalReserveFactor()));
        }
        if (!(min > 0.0 && min < Double.POSITIVE_INFINITY)) {
            throw new ArithmeticException(text("noFailure"));
        }
        return min;
    }
}
