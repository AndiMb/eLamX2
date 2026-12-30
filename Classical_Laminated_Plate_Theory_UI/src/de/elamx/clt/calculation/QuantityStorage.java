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
package de.elamx.clt.calculation;

import de.elamx.core.InputQuantity;
import de.elamx.core.QuantityInput;
import de.elamx.filesupport.XmlValues;
import org.openide.util.NbBundle;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Speichert die Werte einer {@link QuantityInput}. Nicht angegebene Werte haben kein Element; fehlt eines, gilt die Vorgabe. */
public final class QuantityStorage {

    private QuantityStorage() {
    }

    public static <Q extends Enum<Q> & InputQuantity> void store(Document doc, Element element, QuantityInput<Q> input, Iterable<Q> quantities) {
        for (Q quantity : quantities) {
            if (input.isGiven(quantity)) {
                XmlValues.add(doc, element, quantity.getTag(), input.get(quantity));
            }
        }
    }

    /** @throws IllegalArgumentException mit Meldung, wenn ein Wert unlesbar oder unzulässig ist */
    public static <Q extends Enum<Q> & InputQuantity> void load(Element element, QuantityInput<Q> input) {
        for (Q quantity : input.getQuantities()) {
            String text = XmlValues.getText(element, quantity.getTag());
            if (text != null) {
                double value = XmlValues.getDouble(element, quantity.getTag());
                if (!quantity.isAllowed(value)) {
                    throw invalid(element, quantity.getTag(), text);
                }
                input.set(quantity, value);
            }
        }
    }

    /**
     * @param values erlaubte Werte
     * @return Wert, dessen Name klein geschrieben im Element steht; fehlt es, die Vorgabe
     */
    public static <T extends Enum<T>> T load(Element element, String tag, T[] values, T defaultValue) {
        String text = XmlValues.getText(element, tag);
        if (text == null) {
            return defaultValue;
        }
        for (T value : values) {
            if (value.name().equalsIgnoreCase(text)) {
                return value;
            }
        }
        throw invalid(element, tag, text);
    }

    /** Verweis auf ein Laminat, {@code null} für dasselbe */
    public static void storeLaminate(Document doc, Element parent, String tag, String uuid) {
        if (uuid != null) {
            Element element = doc.createElement(tag);
            element.setAttribute("uuid", uuid);
            parent.appendChild(element);
        }
    }

    public static String loadLaminate(Element parent, String tag) {
        for (Element element : XmlValues.getElements(parent, tag)) {
            String uuid = element.getAttribute("uuid").strip();
            return uuid.isEmpty() ? null : uuid;
        }
        return null;
    }

    public static IllegalArgumentException invalid(Element element, String tag, String text) {
        return new IllegalArgumentException(NbBundle.getMessage(QuantityStorage.class, "QuantityStorage.invalid", tag, element.getTagName(), element.getAttribute("name"), text));
    }
}
