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
package de.elamx.sandwichui;

import de.elamx.filesupport.LoadReport;
import de.elamx.filesupport.LoadSaveHook;
import de.elamx.filesupport.XmlValues;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.sandwich.EdgeSupport;
import de.elamx.sandwich.MeshQuality;
import de.elamx.sandwich.Quantity;
import de.elamx.sandwich.SandwichInput;
import de.elamx.sandwich.Structure;
import java.util.Collection;
import java.util.Locale;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Speichert die Sandwiches in der Projektdatei, nach den Laminaten. */
@ServiceProvider(service = LoadSaveHook.class, position = 2100)
public class SandwichLoadSaveHook implements LoadSaveHook {

    private static final String LIST = "sandwiches";
    private static final String ITEM = "sandwich";

    @Override
    public void load(Element eLamXElement) {
        for (Element list : XmlValues.getElements(eLamXElement, LIST)) {
            for (Element element : XmlValues.getElements(list, ITEM)) {
                load(element, element.getAttribute("name"));
            }
        }
    }

    private static void load(Element element, String name) {
        SandwichInput input = new SandwichInput();
        Structure structure = find(Structure.values(), XmlValues.getRequiredText(element, "structure"));
        MeshQuality mesh = find(MeshQuality.values(), XmlValues.getRequiredText(element, "mesh"));
        String[] edges = XmlValues.getRequiredText(element, "edges").split("\\s+");
        if (structure == null || mesh == null || edges.length != SandwichInput.EDGES) {
            LoadReport.addSkipped(element, structure == null ? "structure" : mesh == null ? "mesh" : "edges");
            return;
        }
        input.setStructure(structure);
        input.setMesh(mesh);
        for (int e = 0; e < edges.length; e++) {
            EdgeSupport support = find(EdgeSupport.values(), edges[e]);
            if (support == null) {
                LoadReport.addSkipped(element, edges[e]);
                return;
            }
            input.setEdge(e, support);
        }
        for (Quantity quantity : Quantity.values()) {
            double value = XmlValues.getDouble(element, tag(quantity), quantity.getDefault());
            if (!quantity.isAllowed(value)) {
                LoadReport.addSkipped(element, tag(quantity) + " = " + value);
                return;
            }
            input.set(quantity, value);
        }
        String upper = XmlValues.getText(element, "upperlaminate");
        String lower = XmlValues.getText(element, "lowerlaminate");
        SandwichModuleData data = new SandwichModuleData(input, findLaminate(upper));
        data.setLowerLaminate(findLaminate(lower));
        data.setMirrored(XmlValues.getBoolean(element, "mirrored", true));
        data.setName(name);
        eLamXLookup.getDefault().add(data);
    }

    private static <T extends Enum<T>> T find(T[] values, String name) {
        for (T value : values) {
            if (value.name().equals(name)) {
                return value;
            }
        }
        return null;
    }

    /** @return {@code null}, wenn das Laminat fehlt; im Fenster lässt sich ein anderes wählen */
    private static Laminat findLaminate(String uuid) {
        for (Laminat laminate : eLamXLookup.getDefault().lookupAll(Laminat.class)) {
            if (laminate.getUUID().equals(uuid)) {
                return laminate;
            }
        }
        return null;
    }

    private static String tag(Quantity quantity) {
        return quantity.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public void store(Document doc, Element eLamXElement) {
        for (Element list : XmlValues.getElements(eLamXElement, LIST)) {
            eLamXElement.removeChild(list);
        }
        Collection<? extends SandwichModuleData> all = eLamXLookup.getDefault().lookupAll(SandwichModuleData.class);
        if (all.isEmpty()) {
            // Projekte ohne Sandwich bleiben, wie sie sind
            return;
        }
        Element list = XmlValues.getOrCreate(doc, eLamXElement, LIST);
        for (SandwichModuleData data : all) {
            SandwichInput input = data.getInput();
            Element element = doc.createElement(ITEM);
            element.setAttribute("name", data.getName());
            XmlValues.add(doc, element, "structure", input.getStructure().name());
            XmlValues.add(doc, element, "mesh", input.getMesh().name());
            StringBuilder edges = new StringBuilder();
            for (int e = 0; e < SandwichInput.EDGES; e++) {
                edges.append(e == 0 ? "" : " ").append(input.getEdge(e).name());
            }
            XmlValues.add(doc, element, "edges", edges.toString());
            if (data.getUpperLaminate() != null) {
                XmlValues.add(doc, element, "upperlaminate", data.getUpperLaminate().getUUID());
            }
            if (data.getLowerLaminate() != null) {
                XmlValues.add(doc, element, "lowerlaminate", data.getLowerLaminate().getUUID());
            }
            XmlValues.add(doc, element, "mirrored", data.isMirrored());
            for (Quantity quantity : Quantity.values()) {
                XmlValues.add(doc, element, tag(quantity), input.get(quantity));
            }
            list.appendChild(element);
        }
    }
}
