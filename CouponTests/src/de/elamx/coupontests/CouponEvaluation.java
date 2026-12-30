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
package de.elamx.coupontests;

import de.elamx.core.RawQuantity;
import de.elamx.core.RawResult;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import org.openide.util.NbBundle;

/**
 * Auswertung einer Versuchsreihe unter Annahme einer Normalverteilung nach CMH-17 Band 1: Mittelwert, Streuung, A- und B-Wert und
 * Test nach Anderson und Darling.
 */
public final class CouponEvaluation {

    public static final int MIN_COUNT = 3;
    /** Darunter ist die Streuung so unsicher, dass A- und B-Wert nur mit Warnung erscheinen. */
    public static final int MIN_BASIS_COUNT = 6;
    /** Übliche Mindestzahl für einen B-Wert */
    public static final int RECOMMENDED_COUNT = 18;
    /** Darunter lehnt der Test fast nie ab, auch wenn die Werte nicht normalverteilt sind. */
    private static final int MIN_TEST_COUNT = 8;
    private static final double SIGNIFICANCE = 0.05;

    private CouponEvaluation() {
    }

    /**
     * @param unit nur für die Ausgabe
     * @param modifiedCv Variationskoeffizient auf mindestens 6 % anheben
     * @throws IllegalArgumentException mit Meldung für den Nutzer bei zu wenigen oder unzulässigen Werten
     */
    public static CouponResult evaluate(double[] values, String unit, boolean modifiedCv) {
        int n = values.length;
        if (n < MIN_COUNT) {
            throw new IllegalArgumentException(message("tooFew", MIN_COUNT));
        }
        for (double value : values) {
            if (!CouponValues.isAllowed(value)) {
                throw new IllegalArgumentException(NbBundle.getMessage(CouponValues.class, "CouponValues.notPositive", value));
            }
        }
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        boolean equal = sorted[0] == sorted[n - 1];
        double mean = 0.0;
        for (double value : values) {
            mean += value / n;
        }
        double squares = 0.0;
        for (double value : values) {
            squares += (value - mean) * (value - mean);
        }
        // Gleiche Werte: Rundungsfehler des Mittelwerts sind keine Streuung
        double deviation = equal ? 0.0 : Math.sqrt(squares / (n - 1));
        double cv = deviation / mean;
        double usedCv = modifiedCv ? getModifiedCv(cv) : cv;
        double usedDeviation = modifiedCv ? usedCv * mean : deviation;

        double kB = ToleranceFactor.get(n, ToleranceFactor.B_QUANTILE);
        double kA = ToleranceFactor.get(n, ToleranceFactor.A_QUANTILE);
        // Ohne jede Streuung wäre der Mittelwert der A-Wert: Das liegt an gerundeten Eingaben, nicht am Werkstoff
        double b = usedDeviation > 0.0 ? mean - kB * usedDeviation : Double.NaN;
        double a = usedDeviation > 0.0 ? mean - kA * usedDeviation : Double.NaN;

        double statistic = equal ? Double.NaN : getAndersonDarling(sorted, mean, deviation);
        double corrected = (1.0 + 4.0 / n - 25.0 / ((double) n * n)) * statistic;
        // Unter vier Werten ist die Korrektur negativ und der Test nicht erklärt
        double significance = corrected > 0.0 ? 1.0 / (1.0 + Math.exp(-0.48 + 0.78 * Math.log(corrected) + 4.58 * corrected)) : Double.NaN;

        List<String> notes = new ArrayList<>();
        if (n < MIN_BASIS_COUNT) {
            notes.add(message("veryFew", n));
        } else if (n < RECOMMENDED_COUNT) {
            notes.add(message("few", n, RECOMMENDED_COUNT));
        }
        if (equal) {
            notes.add(message(modifiedCv ? "equalModified" : "equal"));
        }
        if (significance < SIGNIFICANCE) {
            notes.add(message("notNormal"));
        } else if (n < MIN_TEST_COUNT && !equal) {
            notes.add(message("weakTest", MIN_TEST_COUNT));
        }
        if (b <= 0.0 || a <= 0.0) {
            notes.add(message("notPositive"));
        }
        notes.add(message("oneBatch"));

        List<RawQuantity> raw = new ArrayList<>();
        raw.add(RawQuantity.of("coupon.values", unit, IntStream.rangeClosed(1, n).mapToObj(Integer::toString).toList(), values));
        raw.add(RawQuantity.of("coupon.n", "", n));
        raw.add(RawQuantity.of("coupon.mean", unit, mean));
        raw.add(RawQuantity.of("coupon.stdev", unit, deviation));
        raw.add(RawQuantity.of("coupon.cv", "", cv));
        if (modifiedCv) {
            raw.add(RawQuantity.of("coupon.cv_modified", "", usedCv));
            raw.add(RawQuantity.of("coupon.stdev_modified", unit, usedDeviation));
        }
        raw.add(RawQuantity.of("coupon.k_b", "", kB));
        raw.add(RawQuantity.of("coupon.k_a", "", kA));
        raw.add(RawQuantity.of("coupon.b_basis", unit, b));
        raw.add(RawQuantity.of("coupon.a_basis", unit, a));
        raw.add(RawQuantity.of("coupon.ad", "", statistic));
        raw.add(RawQuantity.of("coupon.ad_corrected", "", corrected));
        raw.add(RawQuantity.of("coupon.osl", "", significance));
        return new CouponResult(n, mean, deviation, cv, usedCv, kB, kA, b, a, significance, new RawResult(raw, notes));
    }

    private static String message(String key, Object... values) {
        return NbBundle.getMessage(CouponEvaluation.class, "CouponEvaluation." + key, values);
    }

    /** @return angehobener Variationskoeffizient, nie kleiner als der gemessene */
    static double getModifiedCv(double cv) {
        return cv < 0.04 ? 0.06 : cv < 0.08 ? 0.5 * cv + 0.04 : cv;
    }

    private static double getAndersonDarling(double[] sorted, double mean, double deviation) {
        int n = sorted.length;
        double sum = 0.0;
        for (int i = 0; i < n; i++) {
            double below = NormalDistribution.cumulative((sorted[i] - mean) / deviation);
            double above = NormalDistribution.cumulative((mean - sorted[n - 1 - i]) / deviation);
            sum += (2 * i + 1) * (Math.log(below) + Math.log(above));
        }
        return -n - sum / n;
    }
}
