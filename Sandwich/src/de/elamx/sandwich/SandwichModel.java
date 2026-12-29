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

import de.elamx.sandwich.KernelInput.Load;
import de.elamx.sandwich.KernelInput.Ply;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** Baut aus der Eingabe die FE-Modelle. */
final class SandwichModel {

    static final int MODES = 5;
    /** Der Streifen fasst mehrere Wellen, damit sich die ungünstigste Länge einstellen kann */
    private static final int STRIP_WAVES = 6;
    private static final int STRIP_ELEMENTS_PER_WAVE = 10;

    private final SandwichInput input;
    private final Face bottom;
    private final Face top;

    SandwichModel(SandwichInput input, Face bottom, Face top) {
        this.input = input;
        this.bottom = bottom;
        this.top = top;
    }

    private Ply core(double thickness, double rotation) {
        double el = input.get(Quantity.CORE_EL);
        double ew = input.get(Quantity.CORE_EW);
        double et = input.get(Quantity.CORE_ET);
        double nu = input.get(Quantity.CORE_NULW);
        // Querdehnung in der Ebene unter Druck in Dickenrichtung ist nu, bei Waben also fast 0 in der Gegenrichtung
        return new Ply(thickness, input.get(Quantity.CORE_ANGLE) - rotation, el, ew, et, nu, nu * Math.min(1.0, el / et), nu * Math.min(1.0, ew / et),
                input.get(Quantity.CORE_GLW), input.get(Quantity.CORE_GLT), input.get(Quantity.CORE_GWT));
    }

    KernelInput structure() {
        int coreLayers = input.getMesh().coreLayers;
        double tc = input.get(Quantity.CORE_THICKNESS);
        List<List<Ply>> layers = new ArrayList<>();
        layers.add(bottom.getPlies(0.0, false));
        for (int i = 0; i < coreLayers; i++) {
            layers.add(List.of(core(tc / coreLayers, 0.0)));
        }
        layers.add(top.getPlies(0.0, false));
        return input.getStructure() == Structure.PLATE ? plate(layers) : bending(layers);
    }

    private KernelInput plate(List<List<Ply>> layers) {
        double l = input.get(Quantity.LENGTH);
        double w = input.get(Quantity.WIDTH);
        int elements = input.getMesh().elements;
        EdgeSupport[] edges = new EdgeSupport[SandwichInput.EDGES];
        for (int e = 0; e < edges.length; e++) {
            edges[e] = input.getEdge(e);
        }
        double p = input.get(Quantity.PRESSURE);
        List<Load> loads = p == 0.0 ? List.of() : List.of(new Load(true, -l, l, -w, w, p));
        double[] membrane = {input.get(Quantity.NX), input.get(Quantity.NY), input.get(Quantity.NXY)};
        return new KernelInput(lines(l, count(elements, l, w)), lines(w, count(elements, w, l)), layers, edges, loads, membrane, MODES, false);
    }

    /** Auf der kürzeren Seite weniger Elemente, aber genug für mehrere Halbwellen; gerade Zahl wegen des Knotens in der Mitte */
    private static int count(int elements, double side, double other) {
        double share = Math.max(0.4, Math.min(1.0, side / other));
        return 2 * (int) Math.ceil(elements * share / 2.0);
    }

    private static double[] lines(double length, int elements) {
        double[] lines = new double[elements + 1];
        for (int i = 0; i <= elements; i++) {
            lines[i] = length * ((double) i / elements - 0.5);
        }
        return lines;
    }

    private KernelInput bending(List<List<Ply>> layers) {
        double l = input.get(Quantity.LENGTH);
        double w = input.get(Quantity.WIDTH);
        double span = input.get(Quantity.SUPPORT_SPAN);
        double loadSpan = input.get(Quantity.LOAD_SPAN);
        double pad = input.get(Quantity.PAD_WIDTH);
        double line = input.get(Quantity.FORCE) / (pad * w);
        List<Load> loads = new ArrayList<>();
        TreeSet<Double> marks = new TreeSet<>(List.of(-l / 2.0, 0.0, l / 2.0));
        // Die Auflagerkräfte stehen mit der Last im Gleichgewicht und wirken als Druck, so gibt es keine Kerbe am Auflager
        for (double center : new double[]{-span / 2.0, span / 2.0}) {
            loads.add(pad(false, center, pad, w, line / 2.0, marks));
        }
        double[] punches = loadSpan > 0.0 ? new double[]{-loadSpan / 2.0, loadSpan / 2.0} : new double[]{0.0};
        for (double center : punches) {
            loads.add(pad(true, center, pad, w, -line / punches.length, marks));
        }
        double size = span / input.getMesh().elements;
        List<Double> x = new ArrayList<>();
        double last = marks.first();
        x.add(last);
        for (double mark : marks) {
            // Fast gleiche Marken zusammenlegen
            if (mark - last > 1.0E-6 * l) {
                int n = (int) Math.ceil((mark - last) / size - 1.0E-9);
                for (int i = 1; i <= n; i++) {
                    x.add(last + (mark - last) * i / n);
                }
                last = mark;
            }
        }
        int across = 2 * Math.clamp(Math.round(w / size / 2.0), 2, 6);
        EdgeSupport[] edges = {EdgeSupport.FREE, EdgeSupport.FREE, EdgeSupport.FREE, EdgeSupport.FREE};
        return new KernelInput(x.stream().mapToDouble(Double::doubleValue).toArray(), lines(w, across), layers, edges, loads, new double[3], 0, false);
    }

    private static Load pad(boolean top, double center, double pad, double width, double pressure, TreeSet<Double> marks) {
        marks.addAll(List.of(center - pad / 2.0, center, center + pad / 2.0));
        return new Load(top, center - pad / 2.0, center + pad / 2.0, -width, width, pressure);
    }

    /** Bettungszahl des Kerns je Wellenzahl für den isotropen Halbraum mit nu = 0,3; dient nur zum Wählen des Netzes */
    private double waveNumber(Face face, double angle) {
        double foundation = 0.95 * Math.sqrt(input.get(Quantity.CORE_ET) * coreShearStiffness(angle));
        return Math.cbrt(foundation / 2.0 / face.bending(angle));
    }

    double coreShearStiffness(double angle) {
        double c = Math.cos(angle - Math.toRadians(input.get(Quantity.CORE_ANGLE)));
        return input.get(Quantity.CORE_GLT) * c * c + input.get(Quantity.CORE_GWT) * (1.0 - c * c);
    }

    /**
     * Schmaler Streifen in Druckrichtung mit gleichen Deckschichten. Er ist so lang wie mehrere Knitterwellen und in x
     * periodisch, höchstens aber so lang wie die Platte.
     *
     * @param inner die Seite von {@code face} am Kern ist unten
     */
    KernelInput strip(Face face, boolean inner, double angle) {
        double wave = 2.0 * Math.PI / waveNumber(face, angle);
        double length = Math.min(STRIP_WAVES * wave, Math.max(input.get(Quantity.LENGTH), input.get(Quantity.WIDTH)));
        // Kurze Platte: Die Wellenlänge richtet sich nach der Platte, mindestens eine Welle passt immer hinein
        int elements = (int) Math.clamp(Math.ceil(STRIP_ELEMENTS_PER_WAVE * length / wave), STRIP_ELEMENTS_PER_WAVE, STRIP_WAVES * STRIP_ELEMENTS_PER_WAVE);
        double rotation = Math.toDegrees(angle);

        List<Double> half = new ArrayList<>();
        double rest = input.get(Quantity.CORE_THICKNESS) / 2.0;
        // Am Kernrand klingt die Welle ab, dort dünne Elemente
        for (double t = 0.08 * wave; rest > 1.5 * t && half.size() < 6; t *= 1.8) {
            half.add(t);
            rest -= t;
        }
        half.add(rest);
        List<List<Ply>> layers = new ArrayList<>();
        layers.add(face.getPlies(rotation, inner));
        half.forEach(t -> layers.add(List.of(core(t, rotation))));
        half.reversed().forEach(t -> layers.add(List.of(core(t, rotation))));
        layers.add(face.getPlies(rotation, !inner));
        double[] y = {0.0, length / elements};
        EdgeSupport[] edges = {EdgeSupport.FREE, EdgeSupport.FREE, EdgeSupport.FREE, EdgeSupport.FREE};
        return new KernelInput(lines(length, elements), y, layers, edges, List.of(), new double[]{-1.0, 0.0, 0.0}, 1, true);
    }
}
