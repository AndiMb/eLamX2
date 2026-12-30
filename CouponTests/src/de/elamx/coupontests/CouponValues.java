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

import java.util.ArrayList;
import java.util.List;
import org.openide.util.NbBundle;

/** Liest und schreibt die Zahlenliste einer Versuchsreihe. */
public final class CouponValues {

    private CouponValues() {
    }

    /**
     * Liest eine Liste, auch aus einer Tabelle eingefügt. Dezimalzeichen sind Komma und Punkt; getrennt wird durch Leerzeichen,
     * Tabulator, Zeilenwechsel oder Semikolon, durch ein Komma nur, wenn ein Leerzeichen folgt.
     *
     * @throws IllegalArgumentException mit Meldung für den Nutzer, wenn ein Eintrag keine eindeutige Zahl größer 0 ist
     */
    public static double[] parse(String text) {
        List<Double> values = new ArrayList<>();
        for (String part : text.replaceAll(",(?=\\s|$)", " ").split("[\\s;\u00a0]+")) {
            if (!part.isEmpty()) {
                values.add(parseValue(part));
            }
        }
        return values.stream().mapToDouble(Double::doubleValue).toArray();
    }

    private static double parseValue(String part) {
        // Zwei Trennzeichen in einer Zahl (1.234,5 oder 137.4,139.5) sind nicht eindeutig
        if (!part.matches("[+-]?(\\d+([.,]\\d*)?|[.,]\\d+)([eE][+-]?\\d+)?")) {
            throw new IllegalArgumentException(NbBundle.getMessage(CouponValues.class, "CouponValues.noNumber", part));
        }
        double value = Double.parseDouble(part.replace(',', '.'));
        if (!isAllowed(value)) {
            throw new IllegalArgumentException(NbBundle.getMessage(CouponValues.class, "CouponValues.notPositive", part));
        }
        return value;
    }

    static boolean isAllowed(double value) {
        return value > 0.0 && Double.isFinite(value);
    }

    /** @return Werte mit Punkt und voller Genauigkeit, durch Leerzeichen getrennt, wie in der Projektdatei */
    public static String toText(double[] values) {
        StringBuilder text = new StringBuilder();
        for (double value : values) {
            text.append(text.isEmpty() ? "" : " ").append(value);
        }
        return text.toString();
    }
}
