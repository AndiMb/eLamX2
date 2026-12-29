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

import java.lang.reflect.InvocationTargetException;
import java.util.Locale;
import org.openide.util.Exceptions;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Überträgt Eigenschaften, die ein Modul nur mit Name und Typ beschreibt
 * (Ausschnittgeometrien, Steifen, Spring-In-Modelle), in die Projektdatei und
 * zurück. Andere Typen als double, int und boolean werden nicht gespeichert.
 */
public final class PropertyValues {

    private PropertyValues() {
    }

    /** Liest einen Wert und setzt ihn; fehlt er, gilt 0 oder false. */
    public static void load(Element element, Object target, String name, Class<?> type) {
        Object value;
        if (type == double.class) {
            value = XmlValues.getDouble(element, name, 0.0);
        } else if (type == int.class) {
            value = XmlValues.getInt(element, name, 0);
        } else if (type == boolean.class) {
            value = XmlValues.getBoolean(element, name, false);
        } else {
            return;
        }
        try {
            target.getClass().getMethod(getMethodName("set", name), type).invoke(target, value);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException ex) {
            Exceptions.printStackTrace(ex);
        }
    }

    public static void store(Document doc, Element element, Object source, String name, Class<?> type) {
        if (type != double.class && type != int.class && type != boolean.class) {
            return;
        }
        try {
            Object value = source.getClass().getMethod(getMethodName(type == boolean.class ? "is" : "get", name)).invoke(source);
            XmlValues.add(doc, element, name, value.toString());
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException ex) {
            Exceptions.printStackTrace(ex);
        }
    }

    private static String getMethodName(String prefix, String name) {
        return prefix + name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1);
    }
}
