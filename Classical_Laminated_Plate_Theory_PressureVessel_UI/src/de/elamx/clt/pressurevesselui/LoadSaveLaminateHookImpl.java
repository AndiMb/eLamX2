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
package de.elamx.clt.pressurevesselui;

import de.elamx.clt.pressurevessel.PressureVesselInput;
import de.elamx.filesupport.LoadSaveLaminateHook;
import de.elamx.filesupport.XmlValues;
import de.elamx.laminate.Laminat;
import java.util.Collection;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 *
 * @author Andreas Hauffe
 */
@ServiceProvider(service = LoadSaveLaminateHook.class)
public class LoadSaveLaminateHookImpl implements LoadSaveLaminateHook {
    
    public static final String ELEMENT_TAG = "pressurevessel";
    public static final String NAME_TAG = "name";
    
    public static final String PRESSURE_TAG = "pressure";
    public static final String RADIUS_TAG = "radius";
    public static final String RADIUSTYPE_TAG = "radiustype";

    @Override
    public void load(Element pressureVesselElement, Laminat laminate) {
        for (Element PressureVesselElement : XmlValues.getElements(pressureVesselElement, ELEMENT_TAG)) {
            String name = PressureVesselElement.getAttribute(NAME_TAG);

            PressureVesselInput input = loadInput(PressureVesselElement);
            
            PressureVesselModuleData data = new PressureVesselModuleData(laminate, input);
            data.setName(name);

            laminate.getLookup().add(data);
        }
    }

    public static PressureVesselInput loadInput(Element PressureVesselElement) {
        PressureVesselInput input = new PressureVesselInput();
                    
        input.setPressure(XmlValues.getDouble(PressureVesselElement, PRESSURE_TAG));
        input.setRadius(XmlValues.getDouble(PressureVesselElement, RADIUS_TAG));
        input.setRadiusType(XmlValues.getInt(PressureVesselElement, RADIUSTYPE_TAG));

        return input;
    }

    @Override
    public void store(Document doc, Element cutoutElement, Laminat laminate) {

        Collection<? extends PressureVesselModuleData> col = laminate.getLookup().lookupAll(PressureVesselModuleData.class);

        for (PressureVesselModuleData data : col) {
            PressureVesselInput input = data.getPressureVesselInput();

            Element dataElement = doc.createElement(ELEMENT_TAG);
            dataElement.setAttribute(NAME_TAG, data.getName());
            
            storeInput(doc, dataElement, input);

            cutoutElement.appendChild(dataElement);
        }
    }
    
    public static void storeInput(Document doc, Element dataElement, PressureVesselInput input){
        XmlValues.add(doc, dataElement, PRESSURE_TAG, input.getPressure());
        XmlValues.add(doc, dataElement, RADIUS_TAG, input.getRadius());
        XmlValues.add(doc, dataElement, RADIUSTYPE_TAG, input.getRadiusType());
    }
}
