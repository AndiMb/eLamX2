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

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/** Gemeinsame Basis aller Dienste, die im Batchlauf Ergebnisse ausgeben. */
public interface BatchOutputWriter {

    String STANDARD_TYPE = "standard";

    /** @return Name der Ausgabeart für die Option {@code -t} */
    default String getOutputType() {
        return STANDARD_TYPE;
    }

    /** @return der Dienst für die Ausgabeart; kennt sie keiner, der erste */
    static <T extends BatchOutputWriter> T find(Collection<? extends T> writers, String outputType) {
        for (T writer : writers) {
            if (writer.getOutputType().equalsIgnoreCase(outputType)) {
                return writer;
            }
        }
        return writers.iterator().next();
    }

    /**
     * @param option Name der Ausgabeart oder, wie früher, ihre Nummer; zu
     * große und negative Nummern meinen die letzte und die erste Ausgabeart
     * @return Name der Ausgabeart, {@code null}, wenn es sie nicht gibt
     */
    static String findType(Collection<? extends BatchOutputWriter> writers, String option) {
        Set<String> types = getTypes(writers);
        for (String type : types) {
            if (type.equalsIgnoreCase(option)) {
                return type;
            }
        }
        try {
            int number = Integer.parseInt(option);
            return types.toArray(new String[0])[Math.min(Math.max(number, 0), types.size() - 1)];
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    static Set<String> getTypes(Collection<? extends BatchOutputWriter> writers) {
        Set<String> types = new LinkedHashSet<>();
        for (BatchOutputWriter writer : writers) {
            types.add(writer.getOutputType());
        }
        return types;
    }
}
