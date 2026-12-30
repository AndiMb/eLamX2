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

import de.elamx.core.GlobalProperties;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import org.openide.util.NbBundle;

/** Liest und schreibt die Zahlenliste einer Versuchsreihe. */
public final class CouponValues {

    /** Zahl, deren Trennzeichen auch Tausender trennen kann */
    private static final String THOUSANDS = "[+-]?[1-9]\\d{0,2}[.,]\\d{3}";

    private CouponValues() {
    }

    /**
     * Liest eine Liste, auch aus einer Tabelle eingefügt. Dezimalzeichen sind Komma und Punkt; getrennt wird durch Leerzeichen,
     * Tabulator, Zeilenwechsel oder Semikolon, durch ein Komma nur, wenn ein Leerzeichen folgt. „1.000“ kann bei deutschem Format
     * auch 1000 sein und wird nur gelesen, wenn ein anderer Wert der Liste den Punkt eindeutig als Dezimalzeichen verwendet.
     *
     * @throws IllegalArgumentException mit Meldung für den Nutzer, wenn ein Eintrag keine eindeutige Zahl größer 0 ist
     */
    public static double[] parse(String text) {
        List<Double> values = new ArrayList<>();
        String[] parts = text.replaceAll(",(?=\\s|$)", " ").split("[\\s;\u00a0]+");
        char decimal = new DecimalFormatSymbols(GlobalProperties.getDefault().getActualLocale()).getDecimalSeparator();
        char other = decimal == ',' ? '.' : ',';
        String ambiguous = null;
        boolean isDecimal = false;
        for (String part : parts) {
            if (!part.isEmpty()) {
                values.add(parseValue(part));
                if (part.matches(THOUSANDS) && part.indexOf(other) >= 0) {
                    ambiguous = ambiguous == null ? part : ambiguous;
                } else {
                    isDecimal |= part.indexOf(other) >= 0;
                }
            }
        }
        if (ambiguous != null && !isDecimal) {
            throw new IllegalArgumentException(NbBundle.getMessage(CouponValues.class, "CouponValues.ambiguous", ambiguous,
                    ambiguous.replace(String.valueOf(other), ""), ambiguous.replace(other, decimal)));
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

    /**
     * @return Werte mit Punkt und voller Genauigkeit, durch Leerzeichen getrennt, wie in der Projektdatei. Könnte jeder
     * Punkt auch Tausender trennen, macht eine angehängte Null („137.412 139.5030“) die Liste bei jeder Spracheinstellung eindeutig.
     */
    public static String toText(double[] values) {
        StringBuilder text = new StringBuilder();
        boolean ambiguous = values.length > 0;
        for (double value : values) {
            String number = Double.toString(value);
            text.append(text.isEmpty() ? "" : " ").append(number);
            ambiguous &= number.matches(THOUSANDS);
        }
        return text.append(ambiguous ? "0" : "").toString();
    }
}
