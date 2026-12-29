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

import java.util.ArrayList;
import java.util.List;
import org.openide.util.NbBundle;
import org.w3c.dom.Element;

/**
 * Sammelt beim Laden, was nicht wie gespeichert übernommen werden konnte. Wer
 * das Laden anstößt, zeigt die Meldungen danach dem Nutzer.
 */
public final class LoadReport {

    private static final List<String> MESSAGES = new ArrayList<>();

    private LoadReport() {
    }

    public static synchronized void add(String message) {
        MESSAGES.add(message);
    }

    /** Meldet ein Element, das fehlt, weil es {@code missing} hier nicht gibt. */
    public static void addSkipped(Element element, String missing) {
        add(NbBundle.getMessage(LoadReport.class, "LoadReport.skipped", XmlValues.describe(element), missing));
    }

    /** Meldet, dass für {@code missing} eine Vorgabe eingesetzt wurde. */
    public static void addReplaced(Element element, String missing, String used) {
        add(NbBundle.getMessage(LoadReport.class, "LoadReport.replaced", XmlValues.describe(element), missing, used));
    }

    /** Liefert die gesammelten Meldungen und beginnt eine neue Sammlung. */
    public static synchronized List<String> drain() {
        List<String> messages = new ArrayList<>(MESSAGES);
        MESSAGES.clear();
        return messages;
    }
}
