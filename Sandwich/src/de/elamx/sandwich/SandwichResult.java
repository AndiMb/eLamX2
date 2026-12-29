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

import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Ergebnis einer Rechnung. Koordinaten zählen von der Plattenmitte, die Mittelebene des Kerns liegt bei z = 0. */
public final class SandwichResult {

    /** Flächen, auf denen Verschiebungen vorliegen */
    public static final int BOTTOM = 0;
    public static final int MIDDLE = 1;
    public static final int TOP = 2;

    private final SandwichInput input;
    private final double[] x;
    private final double[] y;
    private final double[] displacement;
    private final double[][] modes;
    private final double[] eigenvalues;
    final Map<Check, Reserve> reserves = new EnumMap<>(Check.class);
    /** Reservefaktoren je Feld: Deckschicht unten, Kern, Deckschicht oben */
    final double[][] fields;
    private final double deflection;
    private final double areaWeight;
    private final int unknowns;
    private final double[] thickness;
    private final List<String> warnings;

    SandwichResult(SandwichInput input, double[] x, double[] y, KernelOutput output, double[][] fields, double deflection, double areaWeight,
            double[] thickness, List<String> warnings) {
        this.input = input;
        this.x = x;
        this.y = y;
        this.displacement = output.displacement();
        this.eigenvalues = output.eigenvalues();
        this.modes = new double[eigenvalues.length][];
        for (int m = 0; m < modes.length; m++) {
            modes[m] = java.util.Arrays.copyOfRange(output.modes(), m * displacement.length, (m + 1) * displacement.length);
        }
        this.fields = fields;
        this.deflection = deflection;
        this.areaWeight = areaWeight;
        this.unknowns = (int) output.info()[0];
        this.thickness = thickness;
        this.warnings = warnings;
    }

    /** @return Eingabe, mit der gerechnet wurde */
    public SandwichInput getInput() {
        return input;
    }

    /** @return Gitterpunkte in x-Richtung; zwischen je zweien liegt ein Feld */
    public double[] getX() {
        return x.clone();
    }

    public double[] getY() {
        return y.clone();
    }

    /**
     * @param surface {@link #BOTTOM}, {@link #MIDDLE} oder {@link #TOP}
     * @param direction 0 = u, 1 = v, 2 = w
     */
    public double getDisplacement(int surface, int i, int j, int direction) {
        return displacement[index(surface, i, j, direction)];
    }

    /** @return Verschiebung einer Beulform, die größte ist 1 */
    public double getModeDisplacement(int mode, int surface, int i, int j, int direction) {
        return modes[mode][index(surface, i, j, direction)];
    }

    private int index(int surface, int i, int j, int direction) {
        return ((surface * x.length + i) * y.length + j) * 3 + direction;
    }

    /** @return Beulwerte: Faktoren auf die Lasten in der Ebene, der kleinste zuerst */
    public double[] getEigenvalues() {
        return eigenvalues.clone();
    }

    /**
     * Kleinster Reservefaktor über die Dicke in einem Feld des Gitters.
     *
     * @param part {@link #BOTTOM} und {@link #TOP} für die Deckschichten, {@link #MIDDLE} für den Kern
     */
    public double getFieldReserve(int part, int i, int j) {
        return fields[part][i * (y.length - 1) + j];
    }

    /** @return Nachweise, soweit sie zur Aufgabe gehören */
    public Map<Check, Reserve> getReserves() {
        return Collections.unmodifiableMap(reserves);
    }

    /** @return maßgebender Nachweis, {@code null}, wenn nichts beansprucht ist */
    public Check getCriticalCheck() {
        return reserves.entrySet().stream().filter(e -> e.getValue().value() < Double.POSITIVE_INFINITY)
                .min(java.util.Comparator.comparingDouble(e -> e.getValue().value())).map(Map.Entry::getKey).orElse(null);
    }

    /**
     * @return Platte: betragsmäßig größte Durchbiegung der Mittelebene. Biegeprobe: Durchbiegung in der Mitte gegenüber den
     * Auflagern. Positiv in z-Richtung.
     */
    public double getDeflection() {
        return deflection;
    }

    /** @return Masse je Fläche ohne Klebstoff */
    public double getAreaWeight() {
        return areaWeight;
    }

    /** @return Zahl der Unbekannten im FE-Modell */
    public int getUnknowns() {
        return unknowns;
    }

    /** @return Dicke der unteren Deckschicht, des Kerns und der oberen Deckschicht */
    public double[] getThickness() {
        return thickness.clone();
    }

    /** @return Hinweise zur Aussagekraft, meist leer */
    public List<String> getWarnings() {
        return Collections.unmodifiableList(warnings);
    }
}
