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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public class XmlValuesTest {

    private final Element element;

    public XmlValuesTest() throws Exception {
        String xml = "<buckling name=\"B1\"><n_x> 1.5E2 </n_x><m>12</m><leer/><text>abc</text><an>true</an></buckling>";
        element = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))).getDocumentElement();
    }

    @Test
    public void readsValuesAndDefaults() {
        assertEquals(150.0, XmlValues.getDouble(element, "n_x"), 0.0);
        assertEquals(12, XmlValues.getInt(element, "m"));
        assertTrue(XmlValues.getBoolean(element, "an", false));
        assertNull(XmlValues.getText(element, "leer"));
        assertEquals(3.0, XmlValues.getDouble(element, "leer", 3.0), 0.0);
        assertEquals(4, XmlValues.getInt(element, "fehlt", 4));
    }

    @Test
    public void namesTheElementOfABadValue() {
        for (String tag : new String[]{"fehlt", "leer", "text"}) {
            String message = assertThrows(IllegalArgumentException.class, () -> XmlValues.getDouble(element, tag)).getMessage();
            assertTrue(message, message.contains(tag) && message.contains("<buckling> „B1“"));
        }
        // Eine Vorgabe ersetzt nur fehlende, nicht unlesbare Werte
        assertThrows(IllegalArgumentException.class, () -> XmlValues.getDouble(element, "text", 1.0));
    }

    @Test
    public void writesValues() {
        Document doc = element.getOwnerDocument();
        XmlValues.add(doc, element, "neu", 0.1);
        XmlValues.set(doc, element, "neu", "0.2");
        XmlValues.set(doc, element, "auch_neu", "x");
        assertEquals(0.2, XmlValues.getDouble(element, "neu"), 0.0);
        assertEquals("x", XmlValues.getText(element, "auch_neu"));
    }

    @Test
    public void reportIsEmptyAfterReading() {
        LoadReport.drain();
        LoadReport.add("Lage übersprungen");
        assertEquals(List.of("Lage übersprungen"), LoadReport.drain());
        assertTrue(LoadReport.drain().isEmpty());
    }
}
