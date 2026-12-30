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
package de.elamx.coupontestsui;

import de.elamx.coupontests.CouponValues;
import de.elamx.filesupport.LoadSaveHook;
import de.elamx.filesupport.XmlValues;
import de.elamx.laminate.eLamXLookup;
import java.util.Collection;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Speichert die Versuchsauswertungen in der Projektdatei. */
@ServiceProvider(service = LoadSaveHook.class, position = 2200)
public class CouponLoadSaveHook implements LoadSaveHook {

    private static final String LIST = "coupontests";
    private static final String ITEM = "coupontest";
    /** Die Liste ist nicht lesbar und steht da wie getippt; ohne dieses Attribut würde „4.800“ beim Laden still zu 4,8. */
    private static final String AS_TYPED = "astyped";

    @Override
    public void load(Element eLamXElement) {
        for (Element list : XmlValues.getElements(eLamXElement, LIST)) {
            for (Element element : XmlValues.getElements(list, ITEM)) {
                CouponTestData data = new CouponTestData();
                data.setName(element.getAttribute("name"));
                if (element.hasAttribute("unit")) {
                    data.setUnit(element.getAttribute("unit"));
                }
                data.setModifiedCv(Boolean.parseBoolean(element.getAttribute("modifiedcv")));
                String values = XmlValues.getText(element, "values");
                // Eine nicht lesbare Liste bleibt stehen, das Fenster nennt den Fehler
                data.setText(values == null ? "" : element.hasAttribute(AS_TYPED) ? values : CouponValues.fromFile(values));
                eLamXLookup.getDefault().add(data);
            }
        }
    }

    @Override
    public void store(Document doc, Element eLamXElement) {
        for (Element list : XmlValues.getElements(eLamXElement, LIST)) {
            eLamXElement.removeChild(list);
        }
        Collection<? extends CouponTestData> all = eLamXLookup.getDefault().lookupAll(CouponTestData.class);
        if (all.isEmpty()) {
            // Projekte ohne Versuchsauswertung bleiben, wie sie sind
            return;
        }
        Element list = XmlValues.getOrCreate(doc, eLamXElement, LIST);
        for (CouponTestData data : all) {
            Element element = doc.createElement(ITEM);
            element.setAttribute("name", data.getName());
            element.setAttribute("unit", data.getUnit());
            element.setAttribute("modifiedcv", Boolean.toString(data.isModifiedCv()));
            try {
                XmlValues.add(doc, element, "values", CouponValues.toFile(CouponValues.parse(data.getText())));
            } catch (IllegalArgumentException ex) {
                XmlValues.add(doc, element, "values", data.getText().strip());
                element.setAttribute(AS_TYPED, "true");
            }
            list.appendChild(element);
        }
    }
}
