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
package de.elamx.sandwich;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_Layer;
import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.stream.IntStream;
import org.openide.util.NbBundle;

/** Rechnet eine Sandwichstruktur und führt die Nachweise. */
public final class SandwichCalculator {

    /** Punkte je Element: 2x2 in der Ebene mit je drei über die Dicke */
    private static final int POINTS = 4;
    private static final int STATIONS = 3;
    /** Beiwert nach Hoff für Schaum, mit Abzug für vorverformte Deckschichten */
    private static final double FOAM_WRINKLING = 0.5;
    /** Beiwert für Waben, ebenfalls mit Abzug; für die ideale Struktur gilt 0,82 */
    private static final double HONEYCOMB_WRINKLING = 0.33;
    /** Kleinere Kräfte in den Deckschichten sind Rundungsfehler */
    private static final double NO_FORCE = 1.0E-9;

    private final SandwichInput input;
    private final Face bottom;
    private final Face top;
    private final SandwichModel model;
    private final NativeKernel kernel;
    private KernelInput structure;
    private KernelOutput output;
    private SandwichResult result;

    private SandwichCalculator(SandwichInput input, Face bottom, Face top) {
        this.input = input;
        this.bottom = bottom;
        this.top = top;
        this.model = new SandwichModel(input, bottom, top);
        this.kernel = NativeKernel.get();
    }

    /** @return ob der FE-Kern für dieses Betriebssystem beiliegt */
    public static boolean isAvailable() {
        return NativeKernel.isAvailable();
    }

    /** @return Grund, aus dem nicht gerechnet werden kann, oder {@code null} */
    public static String getInputError(SandwichInput input) {
        if (input.getStructure() == Structure.PLATE) {
            int supported = 0;
            boolean clamped = false;
            for (int e = 0; e < SandwichInput.EDGES; e++) {
                supported += input.getEdge(e) == EdgeSupport.FREE ? 0 : 1;
                clamped |= input.getEdge(e) == EdgeSupport.CLAMPED;
            }
            return supported >= 2 || clamped ? null : message("Error.support");
        }
        double pad = input.get(Quantity.PAD_WIDTH);
        double span = input.get(Quantity.SUPPORT_SPAN);
        double loadSpan = input.get(Quantity.LOAD_SPAN);
        if (span + pad > input.get(Quantity.LENGTH) * (1.0 + 1.0E-9) || span <= pad) {
            return message("Error.span");
        }
        return loadSpan >= span || (loadSpan > 0.0 && loadSpan < pad) ? message("Error.loadspan") : null;
    }

    /**
     * Rechnet auf dem aufrufenden Thread; eine Unterbrechung bricht ab.
     *
     * @param top obere Deckschicht, die erste Schicht liegt außen
     * @param bottom untere Deckschicht mit der ersten Schicht am Kern oder {@code null} für die gespiegelte obere
     * @throws ArithmeticException mit einer Meldung für den Benutzer, wenn es keine Lösung gibt
     * @throws CancellationException nach einer Unterbrechung
     */
    public static SandwichResult calculate(SandwichInput input, CLT_Laminate top, CLT_Laminate bottom) {
        String error = getInputError(input);
        if (error == null && (top.getCLTLayers().length == 0 || (bottom != null && bottom.getCLTLayers().length == 0))) {
            error = message("Error.nolayers");
        }
        if (error != null) {
            throw new ArithmeticException(error);
        }
        top.checkInput();
        if (bottom != null) {
            bottom.checkInput();
        }
        Face lower = bottom == null ? new Face(top, true) : new Face(bottom, false);
        return new SandwichCalculator(input.copy(), lower, new Face(top, false)).calculate();
    }

    private static String message(String key, Object... parameters) {
        return NbBundle.getMessage(SandwichCalculator.class, key, parameters);
    }

    private SandwichResult calculate() {
        structure = model.structure();
        output = kernel.solve(structure);
        if (input.getStructure() == Structure.BENDING) {
            restOnSupports();
        }
        List<String> warnings = new ArrayList<>();
        int cells = output.faceStrain().length / 2 / STATIONS / 3;
        double[][] fields = {new double[cells], new double[cells], new double[cells]};
        double weight = top.areaWeight() + bottom.areaWeight() + input.get(Quantity.CORE_DENSITY) * input.get(Quantity.CORE_THICKNESS);
        double[] thickness = {bottom.thickness, input.get(Quantity.CORE_THICKNESS), top.thickness};
        result = new SandwichResult(input, refine(structure.x()), refine(structure.y()), output, fields, getDeflection(), weight, thickness, warnings);

        checkFace(Check.FACE_TOP, top, true, warnings);
        checkFace(Check.FACE_BOTTOM, bottom, false, warnings);
        checkCore();
        if (structure.membrane()[0] != 0.0 || structure.membrane()[1] != 0.0 || structure.membrane()[2] != 0.0) {
            double[] factors = output.eigenvalues();
            result.reserves.put(Check.BUCKLING, factors.length == 0 ? Reserve.NONE : new Reserve(factors[0], Double.NaN, Double.NaN, ""));
            if (factors.length > 0 && !resolvesMode()) {
                warnings.add(message("Warning.mesh"));
            }
        }
        checkStability(top, true, Check.WRINKLING_TOP, Check.WRINKLING_FORMULA_TOP, Check.DIMPLING_TOP);
        checkStability(bottom, false, Check.WRINKLING_BOTTOM, Check.WRINKLING_FORMULA_BOTTOM, Check.DIMPLING_BOTTOM);
        return result;
    }

    /**
     * Zählt die Verschiebungen der Biegeprobe ab den Auflagern. Der Kern hält die Probe an drei Ecken des Überstands,
     * das legt nur eine Starrkörperbewegung fest; die Dehnungen hängen nicht davon ab.
     */
    private void restOnSupports() {
        double[] x = refine(structure.x());
        double[] y = refine(structure.y());
        double[] u = output.displacement();
        int nj = y.length;
        int middle = SandwichResult.MIDDLE * x.length;
        double half = input.get(Quantity.SUPPORT_SPAN) / 2.0;
        int[] at = {nearest(x, -half), nearest(x, half)};
        double left = u[((middle + at[0]) * nj + nj / 2) * 3 + 2];
        double right = u[((middle + at[1]) * nj + nj / 2) * 3 + 2];
        double b = (right - left) / (x[at[1]] - x[at[0]]);
        double a = left - b * x[at[0]];
        double c = 0.0;
        for (int i : at) {
            c += (u[((middle + i) * nj + nj - 1) * 3 + 2] - u[(middle + i) * nj * 3 + 2]) / 2.0 / (y[nj - 1] - y[0]);
        }
        double halfCore = input.get(Quantity.CORE_THICKNESS) / 2.0;
        double[] z = {-halfCore - bottom.thickness, 0.0, halfCore + top.thickness};
        for (int q = 0; q < u.length / 3; q++) {
            int column = q / nj;
            double height = z[column / x.length];
            u[3 * q] += b * height;
            u[3 * q + 1] += c * height;
            u[3 * q + 2] -= a + b * x[column % x.length] + c * y[q % nj];
        }
    }

    private static int nearest(double[] lines, double position) {
        return IntStream.range(0, lines.length).boxed().min(java.util.Comparator.comparingDouble(i -> Math.abs(lines[i] - position))).orElseThrow();
    }

    /** Gitter mit den Elementmitten, dort liegen die Verschiebungen vor */
    private static double[] refine(double[] lines) {
        double[] fine = new double[2 * lines.length - 1];
        for (int i = 0; i < fine.length; i++) {
            fine[i] = i % 2 == 0 ? lines[i / 2] : (lines[i / 2] + lines[i / 2 + 1]) / 2.0;
        }
        return fine;
    }

    /** Durchbiegung der Mittelebene; dort zählt die örtliche Eindrückung unter den Stempeln nicht mit. */
    private double getDeflection() {
        int ni = 2 * structure.x().length - 1;
        int nj = 2 * structure.y().length - 1;
        double[] u = output.displacement();
        int middle = SandwichResult.MIDDLE * ni;
        if (input.getStructure() == Structure.BENDING) {
            // Die Verschiebungen zählen schon ab den Auflagern
            return u[((middle + nearest(refine(structure.x()), 0.0)) * nj + nj / 2) * 3 + 2];
        }
        double largest = 0.0;
        for (int q = middle * nj; q < (middle + ni) * nj; q++) {
            double w = u[3 * q + 2];
            largest = Math.abs(w) > Math.abs(largest) ? w : largest;
        }
        return largest;
    }

    /** Feld des Gitters, in dem der Punkt eines Elements liegt */
    private int cell(int point) {
        int ny = structure.y().length - 1;
        int element = point / POINTS;
        int i = 2 * (element / ny) + point % POINTS / 2;
        int j = 2 * (element % ny) + point % 2;
        return i * 2 * ny + j;
    }

    /** Lage eines Integrationspunkts */
    private double[] position(int point) {
        int ny = structure.y().length - 1;
        int element = point / POINTS;
        return new double[]{coordinate(structure.x(), element / ny, point % POINTS / 2), coordinate(structure.y(), element % ny, point % 2)};
    }

    private static double coordinate(double[] lines, int element, int side) {
        double gauss = 1.0 / Math.sqrt(3.0);
        return (lines[element] + lines[element + 1]) / 2.0 + (side == 0 ? -gauss : gauss) * (lines[element + 1] - lines[element]) / 2.0;
    }

    /** Verzerrungen der Deckschicht unten, in der Mitte und oben, einschließlich der Lasten in der Ebene */
    private double[][] strain(boolean upper, int point) {
        double[] all = output.faceStrain();
        int first = (upper ? all.length / 2 : 0) + point * STATIONS * 3;
        double[][] strain = new double[STATIONS][3];
        for (int s = 0; s < STATIONS; s++) {
            for (int c = 0; c < 3; c++) {
                strain[s][c] = all[first + 3 * s + c] + output.membraneStrain(c);
            }
        }
        return strain;
    }

    private int points() {
        return output.faceStrain().length / 2 / STATIONS / 3;
    }

    private void checkFace(Check check, Face face, boolean upper, List<String> warnings) {
        for (CLT_Layer layer : face.layers) {
            Layer data = layer.getLayer();
            String error = data.getCriterion() == null ? message("Error.nocriterion") : data.getCriterionError();
            if (error != null) {
                // Ohne Festigkeit wäre ein Nachweis nur für die übrigen Schichten irreführend
                warnings.add(message("Warning.strength", check, data.getMaterial().getName(), error));
                java.util.Arrays.fill(result.fields[upper ? SandwichResult.TOP : SandwichResult.BOTTOM], Double.NaN);
                return;
            }
        }
        Reserve[] reserves = new Reserve[points()];
        IntStream.range(0, reserves.length).parallel().forEach(point -> reserves[point] = checkPlies(face, strain(upper, point), position(point)));
        for (Reserve reserve : reserves) {
            if (Double.isNaN(reserve.value())) {
                warnings.add(message("Warning.reserve", check, reserve.detail()));
                java.util.Arrays.fill(result.fields[upper ? SandwichResult.TOP : SandwichResult.BOTTOM], Double.NaN);
                return;
            }
        }
        store(check, upper ? SandwichResult.TOP : SandwichResult.BOTTOM, reserves);
    }

    private static Reserve checkPlies(Face face, double[][] strain, double[] position) {
        Reserve smallest = Reserve.NONE;
        double z = -1.0;
        for (CLT_Layer layer : face.layers) {
            Layer data = layer.getLayer();
            double next = z + 2.0 * data.getThickness() / face.thickness;
            for (double zeta : new double[]{z, next}) {
                double[] e = new double[6];
                for (int c = 0; c < 3; c++) {
                    // Parabel durch die drei Stellen
                    e[c] = strain[1][c] + zeta * (strain[2][c] - strain[0][c]) / 2.0
                            + zeta * zeta * ((strain[2][c] + strain[0][c]) / 2.0 - strain[1][c]);
                }
                StressStrainState state = layer.getStressState(e, 0.0, 0.0, CLT_Layer.POSITION_MIDDLE, false)[0];
                Material material = data.getMaterial();
                ReserveFactor factor = data.getReserveFactor(state);
                double value = factor.getMinimalReserveFactor();
                if (!(value >= smallest.value())) {
                    smallest = new Reserve(value, position[0], position[1], message("Detail.ply", data.getNumber(), factor.getFailureName()));
                    if (Double.isNaN(value)) {
                        return smallest;                            // darf im Vergleich mit den übrigen Lagen nicht untergehen
                    }
                }
            }
            z = next;
        }
        return smallest;
    }

    private void store(Check check, int part, Reserve[] reserves) {
        Reserve smallest = Reserve.NONE;
        for (int point = 0; point < reserves.length; point++) {
            result.fields[part][cell(point)] = reserves[point].value();
            if (reserves[point].value() < smallest.value()) {
                smallest = reserves[point];
            }
        }
        result.reserves.put(check, smallest);
    }

    private void checkCore() {
        double[] stress = output.coreStress();
        int points = points();
        int layers = stress.length / (points * STATIONS * 3);
        double angle = Math.toRadians(input.get(Quantity.CORE_ANGLE));
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        Reserve[] shear = new Reserve[points];
        Reserve normal = Reserve.NONE;
        for (int point = 0; point < points; point++) {
            shear[point] = Reserve.NONE;
            double[] position = position(point);
            for (int k = 0; k < layers * STATIONS; k++) {
                int q = (k / STATIONS * points + point) * STATIONS * 3 + k % STATIONS * 3;
                double tauL = c * stress[q + 2] + s * stress[q + 1];
                double tauW = c * stress[q + 1] - s * stress[q + 2];
                double usedL = use(tauL, input.get(Quantity.CORE_SHEAR_L));
                double usedW = use(tauW, input.get(Quantity.CORE_SHEAR_W));
                double value = 1.0 / Math.hypot(usedL, usedW);
                if (value < shear[point].value()) {
                    shear[point] = new Reserve(value, position[0], position[1], usedL >= usedW ? "L" : "W");
                }
                double sigma = stress[q];
                double use = use(sigma, input.get(sigma > 0.0 ? Quantity.CORE_TENSION : Quantity.CORE_COMPRESSION));
                if (1.0 / use < normal.value()) {
                    normal = new Reserve(1.0 / use, position[0], position[1], message(sigma > 0.0 ? "Detail.tension" : "Detail.compression"));
                }
            }
        }
        store(Check.CORE_SHEAR, SandwichResult.MIDDLE, shear);
        result.reserves.put(Check.CORE_NORMAL, normal);
    }

    /** @return Ausnutzung, 0 ohne Angabe der Festigkeit */
    private static double use(double stress, double strength) {
        return strength > 0.0 ? Math.abs(stress) / strength : 0.0;
    }

    /** Eine Halbwelle braucht zwei Elemente, sonst ist das Netz zu steif und der Beulwert zu groß. */
    private boolean resolvesMode() {
        int ni = 2 * structure.x().length - 1;
        int nj = 2 * structure.y().length - 1;
        int alongX = IntStream.range(0, nj).map(j -> halfWaves(ni, i -> result.getModeDisplacement(0, SandwichResult.MIDDLE, i, j, 2))).max().orElse(0);
        int alongY = IntStream.range(0, ni).map(i -> halfWaves(nj, j -> result.getModeDisplacement(0, SandwichResult.MIDDLE, i, j, 2))).max().orElse(0);
        return 4 * alongX < ni && 4 * alongY < nj;
    }

    private static int halfWaves(int n, java.util.function.IntToDoubleFunction w) {
        double last = 0.0;
        int count = 0;
        for (int i = 0; i < n; i++) {
            double value = w.applyAsDouble(i);
            if (Math.abs(value) > 0.05 && value * last <= 0.0) {
                count++;
                last = value;
            }
        }
        return count;
    }

    /** Knittern und Zellbeulen dort, wo die Deckschicht am stärksten gedrückt ist */
    private void checkStability(Face face, boolean upper, Check wrinkling, Check formula, Check dimpling) {
        double cell = input.get(Quantity.CORE_CELL);
        Reserve smallestWrinkling = Reserve.NONE;
        Reserve smallestDimpling = Reserve.NONE;
        double force = 0.0;
        double angle = 0.0;
        for (int point = 0; point < points(); point++) {
            double[] n = face.forces(strain(upper, point));
            double center = (n[0] + n[1]) / 2.0;
            double compression = Math.hypot((n[0] - n[1]) / 2.0, n[2]) - center;
            if (compression <= NO_FORCE) {
                continue;
            }
            // Richtung der größten Druckkraft
            double direction = Math.atan2(2.0 * n[2], n[0] - n[1]) / 2.0 + Math.PI / 2.0;
            double bending = face.bending(direction);
            // Gleichwertige Deckschicht mit derselben Biegesteifigkeit: E = 12 D / t³
            double modulus = 12.0 * bending / Math.pow(face.thickness, 3);
            double limit = face.thickness * getWrinklingStress(modulus, face.thickness, model.coreShearStiffness(direction));
            double[] position = position(point);
            String detail = message("Detail.angle", Math.round(normalize(Math.toDegrees(direction))));
            if (limit / compression < smallestWrinkling.value()) {
                smallestWrinkling = new Reserve(limit / compression, position[0], position[1], detail);
                force = compression;
                angle = direction;
            }
            if (cell > 0.0 && 24.0 * bending / (cell * cell) / compression < smallestDimpling.value()) {
                smallestDimpling = new Reserve(24.0 * bending / (cell * cell) / compression, position[0], position[1], detail);
            }
        }
        result.reserves.put(formula, smallestWrinkling);
        if (cell > 0.0) {
            result.reserves.put(dimpling, smallestDimpling);
        }
        if (force == 0.0) {
            result.reserves.put(wrinkling, Reserve.NONE);
            return;
        }
        KernelInput strip = model.strip(face, upper, angle);
        KernelOutput wave = kernel.solve(strip);
        double critical = wave.eigenvalues()[0] * stripShare(face, wave, angle);
        result.reserves.put(wrinkling, new Reserve(critical / force, smallestWrinkling.x(), smallestWrinkling.y(), smallestWrinkling.detail()));
    }

    /**
     * Eine Wabe ist in der Ebene weich. Ihr Schub ist deshalb über die Dicke gleich und stützt die Deckschicht nicht, das tut
     * nur die Steifigkeit in Dickenrichtung. Die Formel von Hoff läge dort auf der unsicheren Seite.
     */
    private double getWrinklingStress(double modulus, double thickness, double shearModulus) {
        double normal = input.get(Quantity.CORE_ET);
        return input.get(Quantity.CORE_CELL) > 0.0
                ? HONEYCOMB_WRINKLING * Math.sqrt(modulus * normal * thickness / input.get(Quantity.CORE_THICKNESS))
                : FOAM_WRINKLING * Math.cbrt(modulus * normal * shearModulus);
    }

    /** Kraft in einer Deckschicht des Streifens bei der Last 1 */
    private static double stripShare(Face face, KernelOutput strip, double angle) {
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        double ex = strip.membraneStrain(0);
        double ey = strip.membraneStrain(1);
        double gxy = strip.membraneStrain(2);
        // Zurück ins Koordinatensystem der Platte
        double[] e = {c * c * ex + s * s * ey - s * c * gxy, s * s * ex + c * c * ey + s * c * gxy, 2.0 * s * c * (ex - ey) + (c * c - s * s) * gxy};
        double[] n = face.forces(new double[][]{e, e, e});
        return -(c * c * n[0] + s * s * n[1] + 2.0 * s * c * n[2]);
    }

    /** Winkel von -90 (ausgeschlossen) bis 90 Grad */
    private static double normalize(double degrees) {
        double angle = degrees % 180.0;
        return angle > 90.0 ? angle - 180.0 : angle <= -90.0 ? angle + 180.0 : angle;
    }
}
