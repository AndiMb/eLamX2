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
package de.elamx.clt.plateui.stiffenerui;

import de.elamx.clt.plate.Input;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plateui.stiffenerui.StiffenerDefinitionService.Property;
import de.elamx.filesupport.LoadReport;
import de.elamx.filesupport.PropertyValues;
import de.elamx.filesupport.SavedClass;
import de.elamx.filesupport.XmlValues;
import org.openide.util.Lookup;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 *
 * @author Andreas Hauffe
 */
public class LoadSaveStiffeners {

    public static void loadStiffeners(Element elem, Input input) {
        load(elem, input);
    }

    private static void load(Element elem, Input input) {
        for (Element propElem : XmlValues.getElements(elem, "Stiffener")) {
            String className = propElem.getAttribute("classname");
            StiffenerDefinitionService service = SavedClass.find(Lookup.getDefault().lookupAll(StiffenerDefinitionService.class), className);
            if (service == null) {
                LoadReport.addSkipped(propElem, className);
                continue;
            }
            service = (StiffenerDefinitionService) service.getCopy();
            service.setName(propElem.getAttribute("name"));
            service.setPosition(XmlValues.getDouble(propElem, "position"));
            service.setDirection(XmlValues.getInt(propElem, "direction"));
            for (Property p : service.getPropertyDefinitions()) {
                PropertyValues.load(propElem, service, p.getName(), p.getCl());
            }
            input.addStiffenerProperty(service);
        }
    }

    public static void storeStiffeners(Document doc, Element dataElement, Input input) {
        for (StiffenerProperties props : input.getStiffenerProperties()) {
            store(doc, dataElement, (StiffenerDefinitionService) props);
        }
    }

    private static void store(Document doc, Element dataElement, StiffenerDefinitionService serv) {

        Element propElem = doc.createElement("Stiffener");
        propElem.setAttribute("name", serv.getName());
        propElem.setAttribute("classname", serv.getClass().getName());
        XmlValues.add(doc, propElem, "position", serv.getPosition());
        XmlValues.add(doc, propElem, "direction", serv.getDirection());

        for (Property p : serv.getPropertyDefinitions()) {
            PropertyValues.store(doc, propElem, serv, p.getName(), p.getCl());
        }

        dataElement.appendChild(propElem);
    }
}
