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
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

/**
 * Liest und schreibt Werte der Projektdatei. Regel für alle Module: Fehlt ein
 * Wert, den ältere Dateien nicht kennen, gilt eine Vorgabe. Fehlt ein
 * notwendiger Wert oder ist er unlesbar, bricht das Laden mit einer Meldung ab,
 * die das Element nennt. Unbekannte Werkstoffe, Kriterien und Klassen meldet das
 * Modul über {@link LoadReport}.
 */
public final class XmlValues {

    private XmlValues() {
    }

    /** @return Text des ersten Elements dieses Namens, {@code null}, wenn es fehlt oder leer ist */
    public static String getText(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        if (list.getLength() == 0) {
            return null;
        }
        String text = list.item(0).getTextContent().strip();
        return text.isEmpty() ? null : text;
    }

    public static String getRequiredText(Element parent, String tag) {
        String text = getText(parent, tag);
        if (text == null) {
            throw new IllegalArgumentException(NbBundle.getMessage(XmlValues.class, "XmlValues.missing", tag, describe(parent)));
        }
        return text;
    }

    public static double getDouble(Element parent, String tag) {
        return parseDouble(parent, tag, getRequiredText(parent, tag));
    }

    public static double getDouble(Element parent, String tag, double defaultValue) {
        String text = getText(parent, tag);
        return text == null ? defaultValue : parseDouble(parent, tag, text);
    }

    public static double getDoubleAttribute(Element element, String name, double defaultValue) {
        String text = element.getAttribute(name).strip();
        return text.isEmpty() ? defaultValue : parseDouble(element, name, text);
    }

    public static int getInt(Element parent, String tag) {
        return parseInt(parent, tag, getRequiredText(parent, tag));
    }

    public static int getInt(Element parent, String tag, int defaultValue) {
        String text = getText(parent, tag);
        return text == null ? defaultValue : parseInt(parent, tag, text);
    }

    public static boolean getBoolean(Element parent, String tag, boolean defaultValue) {
        String text = getText(parent, tag);
        return text == null ? defaultValue : Boolean.parseBoolean(text);
    }

    private static double parseDouble(Element parent, String tag, String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException ex) {
            throw unreadable(parent, tag, text, ex);
        }
    }

    private static int parseInt(Element parent, String tag, String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException ex) {
            throw unreadable(parent, tag, text, ex);
        }
    }

    private static IllegalArgumentException unreadable(Element parent, String tag, String text, Exception cause) {
        return new IllegalArgumentException(NbBundle.getMessage(XmlValues.class, "XmlValues.unreadable", tag, describe(parent), text), cause);
    }

    /** @return Element mit Namen, davor die benannten Elemente, in denen es steht */
    static String describe(Element element) {
        StringBuilder text = new StringBuilder(describeOne(element));
        for (Node node = element.getParentNode(); node instanceof Element; node = node.getParentNode()) {
            if (((Element) node).hasAttribute("name")) {
                text.insert(0, describeOne((Element) node) + ", ");
            }
        }
        return text.toString();
    }

    private static String describeOne(Element element) {
        String name = element.getAttribute("name");
        return "<" + element.getTagName() + ">" + (name.isEmpty() ? "" : " „" + name + "“");
    }

    /** @return alle Elemente dieses Namens in der Reihenfolge der Datei */
    public static List<Element> getElements(Element parent, String tag) {
        NodeList list = parent.getElementsByTagName(tag);
        List<Element> elements = new ArrayList<>(list.getLength());
        for (int ii = 0; ii < list.getLength(); ii++) {
            elements.add((Element) list.item(ii));
        }
        return elements;
    }

    /** @return erstes Element dieses Namens; fehlt es, wird es angelegt */
    public static Element getOrCreate(Document doc, Element parent, String tag) {
        Element element = (Element) parent.getElementsByTagName(tag).item(0);
        if (element == null) {
            element = doc.createElement(tag);
            parent.appendChild(element);
        }
        return element;
    }

    /** Hängt ein Element mit Text an. */
    public static void add(Document doc, Element parent, String tag, String value) {
        Element element = doc.createElement(tag);
        element.appendChild(doc.createTextNode(value));
        parent.appendChild(element);
    }

    public static void add(Document doc, Element parent, String tag, double value) {
        add(doc, parent, tag, Double.toString(value));
    }

    public static void add(Document doc, Element parent, String tag, int value) {
        add(doc, parent, tag, Integer.toString(value));
    }

    public static void add(Document doc, Element parent, String tag, boolean value) {
        add(doc, parent, tag, Boolean.toString(value));
    }

    public static void set(Document doc, Element parent, String tag, double value) {
        set(doc, parent, tag, Double.toString(value));
    }

    /** Entfernt das Element, wenn es eines dieses Namens gibt. */
    public static void remove(Element parent, String tag) {
        Element element = (Element) parent.getElementsByTagName(tag).item(0);
        if (element != null) {
            element.getParentNode().removeChild(element);
        }
    }

    /** Ersetzt den Text des Elements oder legt es an. */
    public static void set(Document doc, Element parent, String tag, String value) {
        NodeList list = parent.getElementsByTagName(tag);
        if (list.getLength() == 0) {
            add(doc, parent, tag, value);
        } else {
            list.item(0).setTextContent(value);
        }
    }
}
