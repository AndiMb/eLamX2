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
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Test;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public class SavedClassTest {

    public static class Model {

        private double b = 0.3;
        private int n = 7;
        private boolean open = true;

        public double getB() {
            return b;
        }

        public void setB(double b) {
            this.b = b;
        }

        public int getN() {
            return n;
        }

        public void setN(int n) {
            this.n = n;
        }

        public boolean isOpen() {
            return open;
        }

        public void setOpen(boolean open) {
            this.open = open;
        }
    }

    private final Document doc;
    private final Element element;

    public SavedClassTest() throws Exception {
        doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        element = doc.createElement("layer");
        doc.appendChild(element);
        element.setAttribute("name", "Lage 1");
        LoadReport.drain();
    }

    @Test
    public void renamedClassesAreFound() {
        Map<String, String> aliases = Map.of("alt.Puck", "neu.Puck");
        assertEquals("neu.Puck", SavedClass.getCurrentName("alt.Puck", aliases));
        assertEquals("neu.Puck", SavedClass.getCurrentName("neu.Puck", aliases));
        assertNull(SavedClass.getCurrentName(null, aliases));
        assertEquals("alt.Puck", SavedClass.getSavedName("neu.Puck", aliases));
        assertEquals("neu.Hashin", SavedClass.getSavedName("neu.Hashin", aliases));
    }

    @Test
    public void unknownClassesAreReplacedAndReported() {
        List<Object> candidates = List.of(1.5, "Text");
        assertEquals("Text", SavedClass.read(element, "model", candidates, String.class));
        assertTrue(LoadReport.drain().isEmpty());

        XmlValues.set(doc, element, "model", "java.lang.Double");
        assertEquals(1.5, SavedClass.read(element, "model", candidates, String.class));
        assertTrue(LoadReport.drain().isEmpty());

        XmlValues.set(doc, element, "model", "weg.Modell");
        assertEquals("Text", SavedClass.read(element, "model", candidates, String.class));
        List<String> report = LoadReport.drain();
        assertEquals(1, report.size());
        assertTrue(report.get(0), report.get(0).contains("weg.Modell") && report.get(0).contains("Lage 1"));
    }

    @Test
    public void propertiesAreStoredByName() {
        Model source = new Model();
        PropertyValues.store(doc, element, source, "b", double.class);
        PropertyValues.store(doc, element, source, "n", int.class);
        PropertyValues.store(doc, element, source, "open", boolean.class);
        assertEquals("0.3", XmlValues.getText(element, "b"));

        Model target = new Model();
        target.setB(0);
        target.setN(0);
        target.setOpen(false);
        PropertyValues.load(element, target, "b", double.class);
        PropertyValues.load(element, target, "n", int.class);
        PropertyValues.load(element, target, "open", boolean.class);
        assertEquals(0.3, target.getB(), 0.0);
        assertEquals(7, target.getN());
        assertTrue(target.isOpen());
    }

    @Test
    public void extensionIsAddedBeforeTheChecks() {
        assertEquals(new File("a.elamx"), SaveAsAction.withExtension(new File("a")));
        assertEquals(new File("a.b.elamx"), SaveAsAction.withExtension(new File("a.b")));
        assertEquals(new File("a.ELAMX"), SaveAsAction.withExtension(new File("a.ELAMX")));
    }
}
