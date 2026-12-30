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
package de.elamx.materialdb;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.xml.sax.SAXException;

/**
 * Materialien aus allen Projektdateien eines Ordners.
 *
 * @param unreadable Namen der Dateien, die sich nicht lesen ließen
 */
record OwnLibrary(ExtendedDefaultMaterial[] materials, List<String> unreadable) {

    private static final String EXTENSION = ".elamx";

    static OwnLibrary read(File folder) {
        List<ExtendedDefaultMaterial> materials = new ArrayList<>();
        List<String> unreadable = new ArrayList<>();
        File[] files = folder.listFiles(file -> file.isFile() && file.getName().toLowerCase(Locale.ROOT).endsWith(EXTENSION));
        if (files != null) {
            Arrays.sort(files);
            for (File file : files) {
                try (InputStream in = Files.newInputStream(file.toPath())) {
                    for (ExtendedDefaultMaterial material : MaterialDataBase.readMaterials(in)) {
                        if (material.getSource().isEmpty()) {
                            material.setSource(file.getName());
                        }
                        materials.add(material);
                    }
                } catch (IOException | SAXException | RuntimeException ex) {
                    // Eine kaputte Datei darf die übrigen nicht verdecken
                    unreadable.add(file.getName());
                }
            }
        }
        return new OwnLibrary(materials.toArray(new ExtendedDefaultMaterial[0]), unreadable);
    }
}
