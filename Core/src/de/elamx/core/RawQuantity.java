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
package de.elamx.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Eingangs-, Zwischen- oder Ergebnisgröße einer Rechnung in voller Genauigkeit, damit sich jedes Ergebnis nachrechnen lässt.
 * Die Kennung ist dieselbe wie in der Web-Version.
 *
 * @param rows Beschriftung der Zeilen, leer bei einem einzelnen Wert
 * @param columns Beschriftung der Spalten, bei Vektoren eine
 */
public record RawQuantity(String id, String unit, List<String> rows, List<String> columns, double[][] values) {

    public static RawQuantity of(String id, String unit, double value) {
        return new RawQuantity(id, unit, List.of(), List.of(), new double[][]{{value}});
    }

    public static RawQuantity of(String id, String unit, List<String> rows, double... values) {
        double[][] matrix = new double[values.length][];
        for (int i = 0; i < values.length; i++) {
            matrix[i] = new double[]{values[i]};
        }
        return new RawQuantity(id, unit, rows, List.of(""), matrix);
    }

    /** @return Zeilen mit „Kennung [Einheit] = Wert“, bei Tabellen je Zeile die Werte mit Tabulator getrennt */
    public List<String> toLines() {
        String name = unit.isEmpty() ? id : id + " [" + unit + "]";
        if (rows.isEmpty()) {
            return List.of(String.format("%-34s = %s", name, values[0][0]));
        }
        List<String> lines = new ArrayList<>();
        lines.add(columns.size() == 1 ? name : name + "\t" + String.join("\t", columns));
        for (int row = 0; row < values.length; row++) {
            StringBuilder line = new StringBuilder("  ").append(rows.get(row));
            for (double value : values[row]) {
                line.append('\t').append(value);
            }
            lines.add(line.toString());
        }
        return lines;
    }
}
