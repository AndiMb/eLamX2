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
package de.elamx.filesupport;

import java.io.IOException;
import java.util.Set;
import org.openide.util.NbBundle;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

/**
 * Version einer Projektdatei. Ältere Programme lehnen Dateien mit einer höheren Version ab, als sie kennen. Version 2 bekommt
 * eine Datei deshalb nur mit Eingaben, die eLamX² bis 3.3 falsch auswertet oder beim Speichern löscht; alle anderen Projekte
 * bleiben überall lesbar.
 */
public final class FileVersion {

    private static final int NEWEST = 2;

    /** Elemente mit ihrem Elternelement. Gespeichert werden sie nur, wenn die Eingabe benutzt ist. */
    private static final Set<String> NEEDS_2 = Set.of(
            "layer/criterion_level", "layer/criterion2",
            "calculation/q_x", "calculation/q_y",
            "springIn/opening_moment",
            "cutout/notch_method", "cutout/notch_strength0", "cutout/notch_distance", "cutout/notch_width",
            "laminate/tube", "laminate/boltedjoint", "laminate/bondedjoint", "laminate/profile");

    /** Restriktionen der Optimierung */
    private static final Set<String> CLASSES_NEED_2 = Set.of("de.elamx.clt.pressurevessel.optimization.TubeReserveFactorImplementation");

    private FileVersion() {
    }

    /**
     * @param root Wurzel einer Projektdatei
     * @throws IOException wenn die Datei mit einem neueren Programm geschrieben wurde
     */
    public static void check(Element root) throws IOException {
        if (!(get(root) <= NEWEST)) {
            throw new IOException(NbBundle.getMessage(FileVersion.class, "FileVersion.newer"));
        }
    }

    private static double get(Element root) {
        return XmlValues.getDoubleAttribute(root, "version", 1);
    }

    /**
     * Trägt die Version ein, die der Inhalt braucht.
     *
     * @return ob ältere Programme die Datei bisher öffnen konnten und nun nicht mehr
     */
    static boolean update(Element root) {
        double old = get(root);
        int version = needs2(root) ? 2 : 1;
        root.setAttribute("version", Integer.toString(version));
        return version > old;
    }

    private static boolean needs2(Element element) {
        if (CLASSES_NEED_2.contains(element.getAttribute("classname"))) {
            return true;
        }
        for (Node node = element.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element child && (NEEDS_2.contains(element.getTagName() + "/" + child.getTagName()) || needs2(child))) {
                return true;
            }
        }
        return false;
    }
}
