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
package de.elamx.hdf5;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Schreibt eine Datei mit allem, was {@link HDF5Writer} unterstützt. */
final class Sample {

    private Sample() {
    }

    static void write(File file) throws IOException {
        try (HDF5Writer w = new HDF5Writer(file)) {
            w.write("text", "Größe in µm");
            w.setAttribute("text", "checksum", "00ab");
            w.write("empty text", "");
            w.write("double", -1.5e-300);
            w.write("nan", Double.NaN);
            w.write("int", -7);
            w.write("true", true);
            w.write("false", false);
            w.createGroup("group");
            w.setAttribute("group", "flag", true);
            w.setAttribute("group", "number", 42);
            w.setAttribute("group", "thickness", 0.675);
            w.write("/group//array", new double[]{1, 2.5, Double.POSITIVE_INFINITY});
            w.write("group/no values", new double[0]);
            w.write("group/matrix/deep/values", new double[][]{{1, 2, 3}, {4, 5, 6}});
            w.write("group/texts", new String[]{"a", "", "Schicht ß"});
            List<Map<String, Object>> rows = new ArrayList<>();
            for (int i = 1; i <= 3; i++) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("number", i);
                row.put("σ11", i / 3.0);
                row.put("failure", i == 2);
                row.put("type", "x".repeat(i));
                rows.add(row);
            }
            w.writeCompound("group/compound", rows.get(1));
            w.writeCompounds("group/table", rows);
            Map<String, Object> wide = new LinkedHashMap<>();
            for (int i = 0; i < 40; i++) {
                wide.put("value " + i, (double) i);
            }
            w.writeCompound("group/wide", wide);
            for (int i = 0; i < 300; i++) {
                w.createGroup("many/" + i);
            }
        }
    }

    /** Erneuert die Referenzdatei. */
    public static void main(String[] args) throws IOException {
        write(new File(args[0]));
    }
}
