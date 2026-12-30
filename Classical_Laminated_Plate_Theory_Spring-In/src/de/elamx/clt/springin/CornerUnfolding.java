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

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_Layer;
import de.elamx.core.RawQuantity;
import de.elamx.core.RawResult;
import de.elamx.laminate.Interlaminar;
import de.elamx.laminate.Material;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.openide.util.NbBundle;

/**
 * Zugspannung quer zu den Lagen im Radius eines Winkels, den ein Moment aufbiegt.
 * <p>
 * Maßgebend ist die Rechnung mit den einzelnen Lagen: Der Radius ist ein gekrümmter Balken unter reinem Moment. Unbekannt sind
 * S(r) = r·σr, aus dem im Gleichgewicht σθ = S' folgt, die Drehung und die über der Dicke linearen Verzerrungen in
 * Breitenrichtung. Sie machen die Ergänzungsenergie stationär. Die geschlossene Lösung für einen verschmierten Werkstoff
 * (Lekhnitskii; NASA TM, Anhang A, https://ntrs.nasa.gov/citations/19920020150; Grundlage von ASTM D6415) steht zum Vergleich in den Rohdaten: Bei blockweise geschichteten
 * Laminaten liegt sie bis über 60 % auf der unsicheren Seite.
 */
public final class CornerUnfolding {

    /** Elemente mit quadratischem Ansatz je Lage */
    private static final int ELEMENTS = 40;
    /** Jede wievielte Stützstelle in den Rohdaten steht */
    private static final int RAW_STEP = 8;
    private static final int GLOBAL = 5;
    /** Spannungsrichtung zu Dehnung und Krümmung in der Breite, Schub und Drillung; danach kommt die Drehung */
    private static final int[] COMPONENT = {1, 1, 2, 2};
    private static final int ROTATION = 4;
    private static final double TOLERANCE = 1.0e-6;
    private static final double[] GAUSS_POINTS = {-Math.sqrt(0.6), 0.0, Math.sqrt(0.6)};
    private static final double[] GAUSS_WEIGHTS = {5.0 / 9.0, 8.0 / 9.0, 5.0 / 9.0};

    private CornerUnfolding() {
    }

    /**
     * Ergebnis der Rechnung.
     *
     * @param radii Radien der Stützstellen von innen nach außen
     * @param stresses Radialspannung an den Stützstellen, Zug positiv
     * @param maximum größte Zugspannung, 0, wenn es keinen Zug quer zu den Lagen gibt
     * @param radius Radius der größten Zugspannung
     * @param layer Nummer der Lage mit dem kleinsten Reservefaktor, ohne Festigkeiten die der größten Zugspannung
     * @param reserveFactor kleinster Reservefaktor, NaN ohne Festigkeiten
     */
    public record Result(double[] radii, double[] stresses, double maximum, double radius, int layer, double reserveFactor, RawResult raw) {
    }

    /**
     * @param input mit dem Moment je Breite, positiv öffnet es den Winkel; der Radius gilt für die Mittelfläche
     * @throws ArithmeticException mit Meldung, wenn nicht gerechnet werden kann
     */
    public static Result calc(CLT_Laminate laminate, SpringInInput input) {
        CLT_Layer[] layers = laminate.getCLTLayers();
        double thickness = laminate.getTges();
        double inner = input.getRadius() - 0.5 * thickness;
        if (!(inner > 0.0)) {
            throw new ArithmeticException(text("error.radius"));
        }
        for (CLT_Layer layer : layers) {
            if (!(layer.getLayer().getMaterial().getEnor() > 0.0)) {
                throw new ArithmeticException(text("missing.stiffness", layer.getLayer().getMaterial().getName()));
            }
        }
        double moment = input.getOpeningMoment();
        int hoop = input.isZeroDegAsCircumDir() ? 0 : 1;
        Beam beam = new Beam(layers, hoop, inner, moment);

        // Größter Zug und kleinster Reservefaktor, je Lage mit beiden Rändern
        double maximum = 0.0;
        double radius = Double.NaN;
        int layerOfMaximum = 0;
        double reserveFactor = Double.POSITIVE_INFINITY;
        int layerOfReserve = 0;
        Set<String> missing = new LinkedHashSet<>();
        double noise = TOLERANCE * beam.scale;
        for (int i = 0; i < layers.length; i++) {
            // Lage 1 liegt außen
            CLT_Layer layer = layers[layers.length - 1 - i];
            double[] peak = beam.getPeak(i);
            if (peak[1] > maximum && peak[1] > noise) {
                maximum = peak[1];
                radius = peak[0];
                layerOfMaximum = layer.getLayer().getNumber();
            }
            Material material = layer.getLayer().getMaterial();
            Double strength = material.getAdditionalValue(Interlaminar.R33T);
            if (strength == null || !(strength > 0.0)) {
                missing.add("R33 (" + material.getName() + ")");
            } else if (peak[1] > noise && strength / peak[1] < reserveFactor) {
                reserveFactor = strength / peak[1];
                layerOfReserve = layer.getLayer().getNumber();
            }
        }

        List<String> notes = new ArrayList<>();
        if (maximum == 0.0) {
            notes.add(text(moment == 0.0 ? "unloaded" : "closing"));
        } else if (!missing.isEmpty()) {
            notes.add(text("missing.strength", String.join(", ", missing)));
        }
        if (inner < thickness) {
            notes.add(text("tight"));
        }
        if (!laminate.isSymmetric()) {
            notes.add(text("unsymmetric"));
        }
        notes.add(text("scope"));
        boolean known = maximum > 0.0 && missing.isEmpty();
        double reserve = known ? reserveFactor : Double.NaN;
        return new Result(beam.radii, beam.stresses, maximum, radius, known ? layerOfReserve : layerOfMaximum, reserve,
                toRaw(laminate, layers, hoop, inner, moment, beam, maximum, radius, reserve, notes));
    }

    /** Verschmierter Werkstoff mit geschlossener Lösung */
    record Smeared(double inner, double outer, double moment, double kappa, double g) {

        static Smeared of(double hoopModulus, double radialModulus, double inner, double thickness, double moment) {
            double kappa = Math.sqrt(hoopModulus / radialModulus);
            if (Math.abs(kappa - 1.0) < 1.0e-4) {
                // Hebbare Lücke
                kappa = 1.0001;
            }
            double outer = inner + thickness;
            double rho = inner / outer;
            double upper = 1.0 - Math.pow(rho, 2.0 * kappa);
            double plus = 1.0 - Math.pow(rho, kappa + 1.0);
            double minus = 1.0 - Math.pow(rho, kappa - 1.0);
            double g = 0.5 * (1.0 - rho * rho) - kappa / (kappa + 1.0) * plus * plus / upper + kappa * rho * rho / (kappa - 1.0) * minus * minus / upper;
            return new Smeared(inner, outer, moment, kappa, g);
        }

        double getStress(double radius) {
            double rho = inner / outer;
            double upper = 1.0 - Math.pow(rho, 2.0 * kappa);
            return -moment / (outer * outer * g) * (1.0 - (1.0 - Math.pow(rho, kappa + 1.0)) / upper * Math.pow(radius / outer, kappa - 1.0)
                    - (1.0 - Math.pow(rho, kappa - 1.0)) / upper * Math.pow(rho, kappa + 1.0) * Math.pow(outer / radius, kappa + 1.0));
        }

        /** @return Radius und Betrag der größten Radialspannung */
        double[] getPeak() {
            // Zwischen den Rändern hat der Betrag genau ein Maximum
            double a = inner;
            double b = outer;
            for (int i = 0; i < 100; i++) {
                double left = a + (b - a) / 3.0;
                double right = b - (b - a) / 3.0;
                if (Math.abs(getStress(left)) < Math.abs(getStress(right))) {
                    a = left;
                } else {
                    b = right;
                }
            }
            return new double[]{0.5 * (a + b), Math.abs(getStress(0.5 * (a + b)))};
        }
    }

    /** Gekrümmter Balken aus einzelnen Lagen als finite Elemente über dem Radius */
    private static final class Beam {

        /** Stützstellen mit der Radialspannung; je Lage zwei Abschnitte je Element */
        final double[] radii;
        final double[] stresses;
        final double scale;

        Beam(CLT_Layer[] layers, int hoop, double inner, double moment) {
            int elements = layers.length * ELEMENTS;
            int nodes = 2 * elements + 1;
            double[] r = new double[elements + 1];
            r[0] = inner;
            for (int i = 0; i < layers.length; i++) {
                double t = layers[layers.length - 1 - i].getLayer().getThickness();
                for (int j = 1; j <= ELEMENTS; j++) {
                    r[i * ELEMENTS + j] = r[i * ELEMENTS] + t * j / ELEMENTS;
                }
            }
            double middle = 0.5 * (inner + r[elements]);

            // Nachgiebigkeit der Unbekannten S als Band, Kopplung mit den globalen Unbekannten und deren Anteil
            double[][] band = new double[nodes][3];
            double[][] coupling = new double[nodes][GLOBAL];
            double[][] global = new double[GLOBAL][GLOBAL + 1];
            for (int e = 0; e < elements; e++) {
                CLT_Layer layer = layers[layers.length - 1 - e / ELEMENTS];
                double[][] q = getStiffness(layer, hoop);
                double radial = layer.getLayer().getMaterial().getEnor();
                double half = 0.5 * (r[e + 1] - r[e]);
                for (int p = 0; p < 3; p++) {
                    double s = GAUSS_POINTS[p];
                    double radius = 0.5 * (r[e] + r[e + 1]) + s * half;
                    double weight = GAUSS_WEIGHTS[p] * half;
                    double[] shape = {0.5 * s * (s - 1.0), 1.0 - s * s, 0.5 * s * (s + 1.0)};
                    double[] slope = {(s - 0.5) / half, -2.0 * s / half, (s + 0.5) / half};
                    double[] width = {1.0, radius - middle, 1.0, radius - middle};
                    for (int a = 0; a < 3; a++) {
                        for (int b = 0; b <= a; b++) {
                            band[2 * e + a][a - b] += weight * (radius * slope[a] * slope[b] / q[0][0] + shape[a] * shape[b] / (radius * radial));
                        }
                        for (int g = 0; g < 4; g++) {
                            coupling[2 * e + a][g] -= weight * radius * slope[a] * q[0][COMPONENT[g]] * width[g] / q[0][0];
                        }
                        coupling[2 * e + a][ROTATION] -= weight * shape[a];
                    }
                    for (int g = 0; g < 4; g++) {
                        for (int h = 0; h < 4; h++) {
                            int i = COMPONENT[g];
                            int j = COMPONENT[h];
                            global[g][h] -= weight * radius * width[g] * width[h] * (q[i][j] - q[i][0] * q[0][j] / q[0][0]);
                        }
                    }
                }
            }
            // Innen und außen ist die Oberfläche frei
            for (int node : new int[]{0, nodes - 1}) {
                band[node] = new double[]{1.0, 0.0, 0.0};
                coupling[node] = new double[GLOBAL];
            }
            band[1][1] = 0.0;
            band[2][2] = 0.0;
            // ∫ S dr = M
            global[ROTATION][GLOBAL] = -moment;
            double[][] eliminated = solveBand(band, coupling);
            for (int g = 0; g < GLOBAL; g++) {
                for (int h = 0; h < GLOBAL; h++) {
                    for (int node = 0; node < nodes; node++) {
                        global[g][h] -= coupling[node][g] * eliminated[node][h];
                    }
                }
            }
            double[] globals = solveDense(global);
            double[] force = new double[nodes];
            double sum = 0.0;
            for (int node = 0; node < nodes; node++) {
                for (int g = 0; g < GLOBAL; g++) {
                    force[node] -= eliminated[node][g] * globals[g];
                }
                sum -= coupling[node][ROTATION] * force[node];
            }
            // Verneint, damit auch NaN auffällt
            if (!(Math.abs(sum - moment) <= TOLERANCE * Math.abs(moment))) {
                throw new ArithmeticException(text("error.check"));
            }

            radii = new double[nodes];
            stresses = new double[nodes];
            double max = 0.0;
            for (int i = 0; i < nodes; i++) {
                radii[i] = i % 2 == 0 ? r[i / 2] : 0.5 * (r[i / 2] + r[i / 2 + 1]);
                stresses[i] = force[i] / radii[i];
                max = Math.max(max, Math.abs(stresses[i]));
            }
            scale = max;
        }

        /** @return Steifigkeit in der Reihenfolge Umfang, Breite, Schub */
        private static double[][] getStiffness(CLT_Layer layer, int hoop) {
            double[][] q = layer.getQMatGlobal();
            int[] order = {hoop, 1 - hoop, 2};
            double[][] sorted = new double[3][3];
            for (int i = 0; i < 3; i++) {
                for (int j = 0; j < 3; j++) {
                    sorted[i][j] = q[order[i]][order[j]];
                }
            }
            return sorted;
        }

        /** @return Radius und Wert der größten Zugspannung in der Lage, gezählt von innen, mit beiden Rändern */
        double[] getPeak(int layer) {
            int first = layer * 2 * ELEMENTS;
            int best = first;
            for (int i = first; i <= first + 2 * ELEMENTS; i++) {
                if (stresses[i] > stresses[best]) {
                    best = i;
                }
            }
            if (best == first || best == first + 2 * ELEMENTS) {
                return new double[]{radii[best], stresses[best]};
            }
            // Parabel durch drei Stützstellen derselben Lage, dort ist der Verlauf glatt
            double left = stresses[best - 1];
            double right = stresses[best + 1];
            double curvature = left - 2.0 * stresses[best] + right;
            double shift = curvature == 0.0 ? 0.0 : 0.5 * (left - right) / curvature;
            return new double[]{radii[best] + shift * (radii[best + 1] - radii[best]), stresses[best] - 0.25 * (left - right) * shift};
        }
    }

    /** Löst ein symmetrisches Bandsystem mit zwei Nebendiagonalen für die ersten Spalten der rechten Seite. */
    private static double[][] solveBand(double[][] band, double[][] right) {
        int n = band.length;
        double[][] factor = new double[n][3];
        double[][] x = new double[n][GLOBAL];
        for (int i = 0; i < n; i++) {
            for (int k = Math.min(2, i); k >= 0; k--) {
                double sum = band[i][k];
                for (int m = k + 1; m <= Math.min(2, i); m++) {
                    sum -= factor[i][m] * factor[i - k][m - k];
                }
                factor[i][k] = k == 0 ? Math.sqrt(sum) : sum / factor[i - k][0];
            }
            for (int c = 0; c < GLOBAL; c++) {
                double sum = right[i][c];
                for (int m = 1; m <= Math.min(2, i); m++) {
                    sum -= factor[i][m] * x[i - m][c];
                }
                x[i][c] = sum / factor[i][0];
            }
        }
        for (int i = n - 1; i >= 0; i--) {
            for (int c = 0; c < GLOBAL; c++) {
                double sum = x[i][c];
                for (int m = 1; m <= 2 && i + m < n; m++) {
                    sum -= factor[i + m][m] * x[i + m][c];
                }
                x[i][c] = sum / factor[i][0];
            }
        }
        return x;
    }

    /** Gauß-Elimination mit Spaltenpivot; die rechte Seite steht in der letzten Spalte. */
    private static double[] solveDense(double[][] matrix) {
        int n = matrix.length;
        for (int k = 0; k < n; k++) {
            int pivot = k;
            for (int i = k + 1; i < n; i++) {
                if (Math.abs(matrix[i][k]) > Math.abs(matrix[pivot][k])) {
                    pivot = i;
                }
            }
            double[] row = matrix[pivot];
            matrix[pivot] = matrix[k];
            matrix[k] = row;
            for (int i = k + 1; i < n; i++) {
                double factor = matrix[i][k] / row[k];
                for (int j = k; j <= n; j++) {
                    matrix[i][j] -= factor * row[j];
                }
            }
        }
        double[] x = new double[n];
        for (int i = n - 1; i >= 0; i--) {
            double sum = matrix[i][n];
            for (int j = i + 1; j < n; j++) {
                sum -= matrix[i][j] * x[j];
            }
            x[i] = sum / matrix[i][i];
        }
        return x;
    }

    private static RawResult toRaw(CLT_Laminate laminate, CLT_Layer[] layers, int hoop, double inner, double moment, Beam beam, double maximum, double radius,
            double reserve, List<String> notes) {
        double thickness = laminate.getTges();
        double hoopModulus = 12.0 / (thickness * thickness * thickness * laminate.getdMatrix()[hoop][hoop]);
        double radialModulus = Double.POSITIVE_INFINITY;
        for (CLT_Layer layer : layers) {
            radialModulus = Math.min(radialModulus, layer.getLayer().getMaterial().getEnor());
        }
        Smeared smeared = Smeared.of(hoopModulus, radialModulus, inner, thickness, moment);
        List<RawQuantity> raw = new ArrayList<>();
        raw.add(RawQuantity.of("corner.opening_moment", "N", moment));
        raw.add(RawQuantity.of("corner.radius", "mm", List.of("inner", "outer"), inner, inner + thickness));
        raw.add(RawQuantity.of("corner.e_theta", "MPa", hoopModulus));
        raw.add(RawQuantity.of("corner.e_r", "MPa", radialModulus));
        raw.add(RawQuantity.of("corner.kappa", "", smeared.kappa()));
        raw.add(RawQuantity.of("corner.g", "", smeared.g()));
        List<String> rows = new ArrayList<>();
        double[][] matrix = new double[beam.radii.length / RAW_STEP + 1][];
        for (int i = 0; i < matrix.length; i++) {
            rows.add(Integer.toString(i + 1));
            int point = i * RAW_STEP;
            matrix[i] = new double[]{beam.radii[point], beam.stresses[point], smeared.getStress(beam.radii[point])};
        }
        raw.add(new RawQuantity("corner.sigma_r", "MPa", rows, List.of("r", "layered", "smeared"), matrix));
        raw.add(RawQuantity.of("corner.sigma_r_max", "MPa", maximum));
        if (maximum > 0.0) {
            raw.add(RawQuantity.of("corner.sigma_r_max_radius", "mm", radius));
            raw.add(RawQuantity.of("corner.sigma_r_max_smeared", "MPa", smeared.getPeak()[1]));
            raw.add(RawQuantity.of("corner.sigma_r_max_estimate", "MPa", 1.5 * moment / (thickness * Math.sqrt(inner * (inner + thickness)))));
        }
        if (!Double.isNaN(reserve)) {
            raw.add(RawQuantity.of("corner.rf", "", reserve));
        }
        return new RawResult(raw, notes);
    }

    private static String text(String key, Object... arguments) {
        return NbBundle.getMessage(CornerUnfolding.class, "CornerUnfolding." + key, arguments);
    }
}
