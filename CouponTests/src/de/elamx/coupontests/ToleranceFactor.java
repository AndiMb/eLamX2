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

/**
 * Faktor k der einseitigen Toleranzgrenze x̄ − k·s einer Normalverteilung mit 95 % Aussagesicherheit. Er folgt ohne Näherungsformel aus
 * der nichtzentralen t-Verteilung.
 */
public final class ToleranceFactor {

    /** 90 % der Grundgesamtheit liegen über dem B-Wert. */
    public static final double B_QUANTILE = 1.2815515655446004;
    /** 99 % der Grundgesamtheit liegen über dem A-Wert. */
    public static final double A_QUANTILE = 2.3263478740408408;

    private static final double CONFIDENCE = 0.95;
    private static final int STEPS = 2000;

    private ToleranceFactor() {
    }

    /**
     * @param n Anzahl der Proben, mindestens 3
     * @param quantile {@link #B_QUANTILE} oder {@link #A_QUANTILE}
     */
    public static double get(int n, double quantile) {
        if (n < 3) {
            throw new IllegalArgumentException("n = " + n);
        }
        // Verteilung von u = s/σ mit n − 1 Freiheitsgraden. Bezogen auf ihre eigene Summe entfällt die Gammafunktion.
        int degrees = n - 1;
        double spread = 12.0 / Math.sqrt(2.0 * degrees);
        double from = Math.max(0.0, 1.0 - spread);
        double step = (1.0 + spread - from) / STEPS;
        double[] u = new double[STEPS + 1];
        double[] weight = new double[STEPS + 1];
        double sum = 0.0;
        for (int i = 0; i <= STEPS; i++) {
            u[i] = from + i * step;
            double simpson = i == 0 || i == STEPS ? 1.0 : i % 2 == 0 ? 2.0 : 4.0;
            weight[i] = u[i] == 0.0 ? 0.0 : simpson * Math.exp((degrees - 1) * Math.log(u[i]) - 0.5 * degrees * (u[i] * u[i] - 1.0));
            sum += weight[i];
        }
        double root = Math.sqrt(n);
        double low = 0.0;
        double high = 2.0 * quantile;
        while (probability(high, quantile, root, u, weight) < CONFIDENCE * sum) {
            low = high;
            high *= 2.0;
        }
        while (high - low > 1.0E-13 * high) {
            double middle = 0.5 * (low + high);
            if (probability(middle, quantile, root, u, weight) < CONFIDENCE * sum) {
                low = middle;
            } else {
                high = middle;
            }
        }
        // Die obere Grenze liegt auf der sicheren Seite
        return high;
    }

    /** @return Wahrscheinlichkeit, dass x̄ − k·s unter dem gesuchten Quantil liegt, mal der Summe der Gewichte */
    private static double probability(double k, double quantile, double root, double[] u, double[] weight) {
        double sum = 0.0;
        for (int i = 0; i < u.length; i++) {
            sum += weight[i] * NormalDistribution.cumulative(root * (k * u[i] - quantile));
        }
        return sum;
    }
}
