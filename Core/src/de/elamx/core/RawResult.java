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

import de.elamx.hdf5.HDF5Writer;
import de.elamx.laminate.Laminat;
import de.elamx.utilities.Utilities;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Ergebnis mit allen Zwischengrößen für Ausgabe im Batchlauf und Export aus dem Fenster.
 *
 * @param quantities in der Reihenfolge der Rechnung
 * @param notes Warnungen und fehlende Kennwerte
 */
public record RawResult(List<RawQuantity> quantities, List<String> notes) {

    /** Textausgabe im Batchlauf */
    public void write(PrintStream out, String title, String name) {
        out.println("********************************************************************************");
        out.println(Utilities.centeredText(title, 80));
        out.println(Utilities.centeredText(name, 80));
        out.println("********************************************************************************");
        out.println();
        for (String line : toLines()) {
            out.println("  " + line);
        }
        out.println();
        out.println();
    }

    /**
     * Schreibt alle Größen als Datensätze unter das Laminat.
     *
     * @param group Name der Gruppe für diese Art von Rechnung
     */
    public void write(HDF5Writer hdf5, Laminat laminate, String group, String name) {
        String parent = hdf5.getGroup(laminate) + "/" + group;
        if (!hdf5.exists(parent)) {
            hdf5.createGroup(parent);
        }
        String path = hdf5.createUniqueGroup(parent + "/" + HDF5Writer.toPathName(name));
        for (RawQuantity quantity : quantities) {
            String dataset = path + "/" + quantity.id();
            hdf5.write(dataset, quantity.rows().isEmpty() ? (Object) quantity.values()[0][0] : quantity.values());
            if (!quantity.unit().isEmpty()) {
                hdf5.setAttribute(dataset, "unit", quantity.unit());
            }
            if (!quantity.rows().isEmpty()) {
                hdf5.setAttribute(dataset, "rows", String.join("; ", quantity.rows()));
                hdf5.setAttribute(dataset, "columns", String.join("; ", quantity.columns()));
            }
        }
        if (!notes.isEmpty()) {
            hdf5.write(path + "/notes", String.join("\n", notes));
        }
    }

    private List<String> toLines() {
        List<String> lines = new ArrayList<>();
        quantities.forEach(quantity -> lines.addAll(quantity.toLines()));
        lines.addAll(notes);
        return lines;
    }

    /** @return Export der Rohdaten aus einem Fenster als Text mit Punkt und voller Genauigkeit */
    public static RawDataExportService export(Supplier<RawResult> result) {
        return new RawDataExportService() {
            @Override
            public void export(Writer writer) throws IOException {
                for (String line : result.get().toLines()) {
                    writer.write(line);
                    writer.write(System.lineSeparator());
                }
            }

            @Override
            public String getFileExtension() {
                return "txt";
            }
        };
    }
}
