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
package de.elamx.clt.cutoutui;

import de.elamx.clt.cutout.CutoutGeometry;
import de.elamx.clt.cutout.CutoutGeometry.Property;
import de.elamx.clt.cutout.CutoutInput;
import de.elamx.filesupport.LoadReport;
import de.elamx.filesupport.PropertyValues;
import de.elamx.filesupport.SavedClass;
import de.elamx.filesupport.XmlValues;
import org.openide.util.Lookup;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 *
 * @author raedel
 */
public class LoadSaveCutoutGeometry {
    
    private static final String CUTOUTGEOMETRY_ELEMENT = "CutoutGeometry";
    private static final String NAME_TAG = "name";

    public static void loadCutoutGeometry(Element elem, CutoutInput input) {
        load(elem, input);
    }

    private static void load(Element elem, CutoutInput input) {
        for (Element propElem : XmlValues.getElements(elem, CUTOUTGEOMETRY_ELEMENT)) {
            String className = propElem.getAttribute("classname");
            CutoutGeometry cg = SavedClass.find(Lookup.getDefault().lookupAll(CutoutGeometry.class), className);
            if (cg == null) {
                LoadReport.addSkipped(propElem, className);
                continue;
            }
            cg = cg.getCopy();
            cg.setName(propElem.getAttribute(NAME_TAG));
            for (Property p : cg.getPropertyDefinitions()) {
                PropertyValues.load(propElem, cg, p.getName(), p.getCl());
            }
            input.setCutoutGeometry(cg);
        }
    }
    
    public static void storeCutoutGeometry(Document doc, Element dataElement, CutoutInput input) {
        store(doc, dataElement, input.getCutoutGeometry());
    }

    private static void store(Document doc, Element dataElement, CutoutGeometry serv) {

        Element propElem = doc.createElement(CUTOUTGEOMETRY_ELEMENT);
        propElem.setAttribute(NAME_TAG, serv.getName());
        propElem.setAttribute("classname", serv.getClass().getName());

        for (Property p : serv.getPropertyDefinitions()) {
            PropertyValues.store(doc, propElem, serv, p.getName(), p.getCl());
        }

        dataElement.appendChild(propElem);
    }
}
