/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.micromechanicsui;

import de.elamx.filesupport.SavedClass;
import de.elamx.filesupport.XmlValues;
import de.elamx.laminate.eLamXLookup;
import de.elamx.micromechanics.Fiber;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 *
 * @author Andreas
 */
public class FibreLoadSaveImpl {

    public void load(Element eLamXElement) {
        for (Element section : XmlValues.getElements(eLamXElement, "fibres")) {
            for (Element fibreElem : XmlValues.getElements(section, "fibre")) {
                if (!Fiber.class.getName().equals(SavedClass.getCurrentName(fibreElem.getAttribute("class")))) {
                    continue;
                }
                Fiber mat = new Fiber(fibreElem.getAttribute("uuid"), fibreElem.getAttribute("name"),
                        XmlValues.getDouble(fibreElem, "Epar"), XmlValues.getDouble(fibreElem, "Enor"), XmlValues.getDouble(fibreElem, "nue12"),
                        XmlValues.getDouble(fibreElem, "G"), XmlValues.getDouble(fibreElem, "rho"), true);
                mat.setG13(XmlValues.getDouble(fibreElem, "G13", 0.0));
                mat.setG23(XmlValues.getDouble(fibreElem, "G23", 0.0));
                mat.setAlphaTPar(XmlValues.getDouble(fibreElem, "alphaTPar"));
                mat.setAlphaTNor(XmlValues.getDouble(fibreElem, "alphaTNor"));
                mat.setBetaPar(XmlValues.getDouble(fibreElem, "betaPar"));
                mat.setBetaNor(XmlValues.getDouble(fibreElem, "betaNor"));
            }
        }
    }

    public void store(Document doc, Element eLamXElement) {
        Element section = XmlValues.getOrCreate(doc, eLamXElement, "fibres");
        for (Element fibreElem : XmlValues.getElements(section, "fibre")) {
            section.removeChild(fibreElem);
        }

        for (Fiber fibre : eLamXLookup.getDefault().lookupAll(Fiber.class)) {
            Element fibreElem = doc.createElement("fibre");
            fibreElem.setAttribute("class", Fiber.class.getName());
            fibreElem.setAttribute("name", fibre.getName());
            fibreElem.setAttribute("uuid", fibre.getUUID());
            XmlValues.add(doc, fibreElem, "Epar", fibre.getEpar());
            XmlValues.add(doc, fibreElem, "Enor", fibre.getEnor());
            XmlValues.add(doc, fibreElem, "nue12", fibre.getNue12());
            XmlValues.add(doc, fibreElem, "G", fibre.getG());
            XmlValues.add(doc, fibreElem, "G13", fibre.getG13());
            XmlValues.add(doc, fibreElem, "G23", fibre.getG23());
            XmlValues.add(doc, fibreElem, "rho", fibre.getRho());
            XmlValues.add(doc, fibreElem, "alphaTPar", fibre.getAlphaTPar());
            XmlValues.add(doc, fibreElem, "alphaTNor", fibre.getAlphaTNor());
            XmlValues.add(doc, fibreElem, "betaPar", fibre.getBetaPar());
            XmlValues.add(doc, fibreElem, "betaNor", fibre.getBetaNor());
            section.appendChild(fibreElem);
        }
    }
}
