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
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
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
        return parse(text, getDecimalSeparator() == ',' ? "." : ",");
    }

    /**
     * Liest eine Liste aus einer Projektdatei, die seither niemand bearbeitet hat. Mit welchem Dezimalzeichen sie getippt wurde, ist
     * nicht bekannt; „4.812“ und „4,812“ sind deshalb bei jeder Spracheinstellung mehrdeutig.
     *
     * @throws IllegalArgumentException wie bei {@link #parse(String)}
     */
    public static double[] parseLoaded(String text) {
        return parse(text, ".,");
    }

    private static char getDecimalSeparator() {
        return new DecimalFormatSymbols(GlobalProperties.getDefault().getActualLocale()).getDecimalSeparator();
    }

    /** @param doubtful Trennzeichen, die auch Tausender trennen könnten */
    private static double[] parse(String text, String doubtful) {
        List<String> parts = Arrays.stream(text.replaceAll(",(?=\\s|$)", " ").split("[\\s;\u00a0]+")).filter(part -> !part.isEmpty()).toList();
        double[] values = parts.stream().mapToDouble(CouponValues::parseValue).toArray();
        for (String sign : doubtful.split("")) {
            List<String> with = parts.stream().filter(part -> part.contains(sign)).toList();
            if (!with.isEmpty() && with.stream().allMatch(part -> part.matches(THOUSANDS))) {
                String first = with.get(0);
                throw new IllegalArgumentException(NbBundle.getMessage(CouponValues.class, "CouponValues.ambiguous", first,
                        first.replace(sign, ""), first.replace(sign, String.valueOf(getDecimalSeparator()))));
            }
        }
        return values;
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
    public static String toFile(double[] values) {
        return Arrays.stream(values).mapToObj(Double::toString).collect(Collectors.joining(" "));
    }

    /**
     * Liest eine Liste der Projektdatei. Dort ist der Punkt immer das Dezimalzeichen.
     *
     * @return dieselben Werte für das Eingabefeld. Eine angehängte Null („137.4120“) sagt auch dort bei jeder Spracheinstellung, dass
     * der Punkt keine Tausender trennt. Eine nicht lesbare Liste bleibt, wie sie ist.
     */
    public static String fromFile(String text) {
        List<String> numbers = new ArrayList<>();
        for (String part : text.strip().split("\\s+")) {
            if (!part.matches("\\d+(\\.\\d+)?([eE][+-]?\\d+)?")) {
                return text;
            }
            numbers.add(part.matches(THOUSANDS) ? part + "0" : part);
        }
        return String.join(" ", numbers);
    }
}
