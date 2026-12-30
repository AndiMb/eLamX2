/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.laminate.failure;

import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import java.util.Arrays;

/**
 * Sucht das kleinste λ &gt;= 0, bei dem ein Kriterium für den Zustand
 * konstant + λ * veränderlich den Reservefaktor 1 erreicht.
 * <p>
 * Die Kriterien sind hier nur über ihren Reservefaktor bekannt. Gerechnet wird
 * mit dem Kehrwert, der Anstrengung; sie bleibt auch bei offenem Bruchkörper
 * endlich. Der Weg wird von 0 an abgetastet, bis die Anstrengung 1 erreicht, die
 * Grenze dann eingegrenzt. Schrittweite ist ein Bruchteil der Laststeigerung,
 * bei der eine einzelne Komponente zum Versagen führt. Dazu kommen die
 * Stellen, an denen eine Komponente das Vorzeichen wechselt, denn dort haben die
 * Kriterien Knicke und Sprünge, und die Umgebung jedes Maximums unter 1.
 * <p>
 * Ist der Bruchkörper konvex, gibt es nur eine Grenze und das Ergebnis ist
 * exakt bis auf Rundung. Sonst kann ein Versagensbereich übersehen werden, der
 * ganz zwischen zwei Stützstellen liegt und sich dort nicht durch ein Maximum
 * ankündigt. Springt das Kriterium über 1 hinweg, ist die Sprungstelle die Grenze.
 */
final class LoadFactorSearch {

    /** Schritte je Laststeigerung, bei der die empfindlichste Komponente versagt */
    private static final int STEPS = 16;
    /** Bis zu diesem Vielfachen der Laststeigerung wird gesucht */
    private static final double LIMIT = 1.0e12;
    /** Rundungsfehler der Laminatrechnung, bezogen auf die größte Komponente */
    private static final double NOISE = 1.0e-13;
    /** Abstand der Stützstellen beiderseits eines Vorzeichenwechsels */
    private static final double SIDE = 1.0e-9;

    private final Criterion criterion;
    private final Material material;
    private final Layer layer;
    private final StressStrainState constant;
    private final StressStrainState variable;

    LoadFactorSearch(Criterion criterion, Material material, Layer layer, StressStrainState constant, StressStrainState variable) {
        this.criterion = criterion;
        this.material = material;
        this.layer = layer;
        this.constant = constant;
        this.variable = new StressStrainState(withoutNoise(variable.getStress()), withoutNoise(variable.getStrain()));
    }

    /** Komponenten, die nur aus Rundungsfehlern bestehen, sind 0; sonst führten sie doch noch zum Versagen */
    private static double[] withoutNoise(double[] values) {
        double max = Math.max(Math.abs(values[0]), Math.max(Math.abs(values[1]), Math.abs(values[2])));
        double[] result = values.clone();
        for (int ii = 0; ii < 3; ii++) {
            if (Math.abs(result[ii]) < NOISE * max) {
                result[ii] = 0.0;
            }
        }
        return result;
    }

    /** Eine Stützstelle: Lastfaktor, Ergebnis des Kriteriums und Anstrengung */
    private record Point(double factor, ReserveFactor result, double exposure) {

        /** @return das Ergebnis des Kriteriums an dieser Stelle mit dem Lastfaktor als Reservefaktor */
        ReserveFactor toReserveFactor() {
            result.setMinimalReserveFactor(factor);
            return result;
        }
    }

    ReserveFactor find() {
        Point point = at(0.0);
        if (Double.isNaN(point.exposure)) {
            return point.result;
        }
        if (point.exposure >= 1.0) {
            return point.toReserveFactor();
        }

        // Laststeigerungen, bei denen der veränderliche Anteil allein zum Versagen führt, ganz oder nur eine Komponente
        double[] scales = new double[8];
        for (int ii = 0; ii < 3; ii++) {
            scales[2 * ii] = getScale(ii, 1.0);
            scales[2 * ii + 1] = getScale(ii, -1.0);
        }
        scales[6] = getScale(-1, 1.0);
        scales[7] = getScale(-1, -1.0);
        double unit = Double.POSITIVE_INFINITY;
        for (double scale : scales) {
            unit = Math.min(unit, scale);
        }
        if (unit == Double.POSITIVE_INFINITY) {
            return getUnlimited();
        }

        // Ist eine Komponente des konstanten Anteils 0, kann das Kriterium schon bei der kleinsten Last springen
        Point start = at(SIDE * unit);
        if (start.exposure >= 1.0) {
            start.result.setMinimalReserveFactor(0.0);
            return start.result;
        }

        double[] zeros = getSignChanges();
        double end = zeros.length == 0 ? 0.0 : zeros[zeros.length - 1];
        for (double scale : scales) {
            if (scale < Double.POSITIVE_INFINITY) {
                end = Math.max(end, scale);
            }
        }
        // Der konstante Anteil kann entgegen wirken und so das Versagen hinausschieben
        double opposing = getExposure(evaluate(-1.0, 0.0));
        end = Math.min(10.0 * end * (1.0 + (opposing < Double.POSITIVE_INFINITY ? opposing : 0.0)), LIMIT * unit);

        // Der Punkt vor 0 dient nur dazu, ein Maximum gleich nach 0 zu erkennen
        Point before = at(-unit / STEPS);
        int nextZero = 0;
        while (point.factor < end) {
            double step = Math.max(unit, point.factor < 32.0 * unit ? point.factor : 4.0 * point.factor) / STEPS;
            double factor = point.factor + step;
            while (nextZero < zeros.length && zeros[nextZero] <= point.factor) {
                nextZero++;
            }
            if (nextZero < zeros.length && zeros[nextZero] < factor) {
                factor = zeros[nextZero];
            }

            Point after = at(factor);
            if (Double.isNaN(after.exposure)) {
                return after.result;
            }
            if (after.exposure >= 1.0) {
                return findLimit(point, after);
            }
            Point peak = findPeak(before, point, after);
            if (peak != null) {
                return findLimit(before.factor > 0.0 ? before : at(0.0), peak);
            }
            before = point;
            point = after;
        }
        return getUnlimited();
    }

    private static ReserveFactor getUnlimited() {
        return new ReserveFactor("", Double.POSITIVE_INFINITY);
    }

    private ReserveFactor evaluate(double constantFactor, double variableFactor) {
        double[] stress = new double[3];
        double[] strain = new double[3];
        for (int ii = 0; ii < 3; ii++) {
            stress[ii] = constantFactor * constant.getStress()[ii] + variableFactor * variable.getStress()[ii];
            strain[ii] = constantFactor * constant.getStrain()[ii] + variableFactor * variable.getStrain()[ii];
        }
        return criterion.getStableReserveFactor(material, layer, new StressStrainState(stress, strain));
    }

    private Point at(double factor) {
        ReserveFactor result = evaluate(1.0, factor);
        return new Point(factor, result, getExposure(result));
    }

    /** Kehrwert des Reservefaktors; NaN bleibt NaN */
    private static double getExposure(ReserveFactor result) {
        double rf = result.getMinimalReserveFactor();
        return rf <= 0.0 ? Double.POSITIVE_INFINITY : 1.0 / rf;
    }

    /**
     * Reservefaktor des veränderlichen Anteils ohne den konstanten.
     *
     * @param component Nummer der einzigen Komponente oder -1 für alle
     * @return der Reservefaktor, unendlich auch dann, wenn er nicht als Maß taugt
     */
    private double getScale(int component, double sign) {
        double[] stress = new double[3];
        double[] strain = new double[3];
        for (int ii = 0; ii < 3; ii++) {
            if (component < 0 || component == ii) {
                stress[ii] = sign * variable.getStress()[ii];
                strain[ii] = sign * variable.getStrain()[ii];
            }
        }
        double rf = criterion.getStableReserveFactor(material, layer, new StressStrainState(stress, strain)).getMinimalReserveFactor();
        return rf > 0.0 ? rf : Double.POSITIVE_INFINITY;
    }

    /** Lastfaktoren, bei denen eine Spannung oder Dehnung das Vorzeichen wechselt, mit ihren Nachbarn */
    private double[] getSignChanges() {
        double[] zeros = new double[18];
        int number = 0;
        for (int ii = 0; ii < 6; ii++) {
            double c = ii < 3 ? constant.getStress()[ii] : constant.getStrain()[ii - 3];
            double v = ii < 3 ? variable.getStress()[ii] : variable.getStrain()[ii - 3];
            double zero = -c / v;
            if (zero > 0.0 && zero < Double.POSITIVE_INFINITY) {
                zeros[number++] = zero * (1.0 - SIDE);
                zeros[number++] = zero;
                zeros[number++] = zero * (1.0 + SIDE);
            }
        }
        zeros = Arrays.copyOf(zeros, number);
        Arrays.sort(zeros);
        return zeros;
    }

    /**
     * Prüft, ob die Anstrengung zwischen drei Stützstellen mit einem Maximum in
     * der Mitte doch 1 erreicht (Goldener Schnitt).
     *
     * @return eine Stelle mit mindestens 1 oder {@code null}
     */
    private Point findPeak(Point before, Point middle, Point after) {
        if (!(middle.exposure >= before.exposure && middle.exposure >= after.exposure)) {
            return null;
        }
        // Höher kann das Maximum nicht liegen, wenn der Verlauf hier nach oben gewölbt ist
        double left = middle.factor - before.factor;
        double right = after.factor - middle.factor;
        double bound = middle.exposure + Math.max((middle.exposure - after.exposure) / right * left, (middle.exposure - before.exposure) / left * right);
        if (bound < 1.0) {
            return null;
        }
        double golden = (Math.sqrt(5.0) - 1.0) / 2.0;
        double low = Math.max(0.0, before.factor);
        double high = after.factor;
        Point first = at(high - golden * (high - low));
        Point second = at(low + golden * (high - low));
        for (int ii = 0; ii < 40; ii++) {
            if (first.exposure >= 1.0) {
                return first;
            }
            if (second.exposure >= 1.0) {
                return second;
            }
            if (first.exposure >= second.exposure) {
                high = second.factor;
                second = first;
                first = at(high - golden * (high - low));
            } else {
                low = first.factor;
                first = second;
                second = at(low + golden * (high - low));
            }
        }
        return null;
    }

    /**
     * Grenzt die Grenze zwischen einer Stelle ohne und einer mit Versagen ein:
     * Sekanten (Illinois-Verfahren), jeder dritte Schritt halbiert, damit es auch
     * über Sprünge und Knicke hinweg vorangeht.
     */
    private ReserveFactor findLimit(Point low, Point high) {
        double fLow = low.exposure - 1.0;
        double fHigh = high.exposure - 1.0;
        int side = 0;
        for (int ii = 1; high.exposure != 1.0 && high.factor - low.factor > 1.0e-15 * high.factor; ii++) {
            double middle = 0.5 * (low.factor + high.factor);
            double factor = ii % 3 == 0 ? middle : (low.factor * fHigh - high.factor * fLow) / (fHigh - fLow);
            if (!(factor > low.factor && factor < high.factor)) {
                factor = middle;
            }
            if (factor <= low.factor || factor >= high.factor) {
                break;
            }
            Point point = at(factor);
            if (Math.abs(point.exposure - 1.0) < 1.0e-15) {
                return point.toReserveFactor();
            }
            if (point.exposure >= 1.0) {
                high = point;
                fHigh = point.exposure - 1.0;
                fLow = side > 0 ? 0.5 * fLow : fLow;
                side = 1;
            } else {
                low = point;
                fLow = point.exposure - 1.0;
                fHigh = side < 0 ? 0.5 * fHigh : fHigh;
                side = -1;
            }
        }
        return high.toReserveFactor();
    }
}
