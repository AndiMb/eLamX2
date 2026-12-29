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
package de.elamx.clt.springinui;

import de.elamx.clt.springin.SpringInInput;
import de.elamx.clt.springin.SpringInModel;
import de.elamx.clt.springin.SpringInModel.Property;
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
public class LoadSaveSpringInModel {
    
    private static final String SPRINGINMODEL_ELEMENT = "SpringInModel";
    private static final String NAME_TAG = "name";

    public static void loadSpringInModel(Element elem, SpringInInput input) {
        load(elem, input);
    }

    private static void load(Element elem, SpringInInput input) {
        for (Element propElem : XmlValues.getElements(elem, SPRINGINMODEL_ELEMENT)) {
            String className = propElem.getAttribute("classname");
            SpringInModel model = SavedClass.find(Lookup.getDefault().lookupAll(SpringInModel.class), className);
            if (model == null) {
                LoadReport.addSkipped(propElem, className);
                continue;
            }
            model = model.getCopy();
            model.setName(propElem.getAttribute(NAME_TAG));
            for (Property p : model.getPropertyDefinitions()) {
                PropertyValues.load(propElem, model, p.getName(), p.getCl());
            }
            input.setModel(model);
        }
    }

    public static void storeSpringInModel(Document doc, Element dataElement, SpringInInput input) {
        store(doc, dataElement, input.getModel());
    }

    private static void store(Document doc, Element dataElement, SpringInModel serv) {

        Element propElem = doc.createElement(SPRINGINMODEL_ELEMENT);
        propElem.setAttribute(NAME_TAG, serv.getName());
        propElem.setAttribute("classname", serv.getClass().getName());

        for (Property p : serv.getPropertyDefinitions()) {
            PropertyValues.store(doc, propElem, serv, p.getName(), p.getCl());
        }

        dataElement.appendChild(propElem);
    }
}
