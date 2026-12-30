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
    
    public static final String ELEMENT_TAG = "springIn";
    public static final String NAME_TAG = "name";

    // Eigene Konstanten: Die Namen der Eigenschaften dürfen sich ändern, das Dateiformat nicht
    private static final String ALPHAT_THICK_TAG = "alphat_thick";
    private static final String ANGLE_TAG = "angle";
    private static final String BASETEMP_TAG = "baseTemp";
    private static final String HARDENINGTEMP_TAG = "hardeningTemp";
    private static final String OPENING_MOMENT_TAG = "opening_moment";
    private static final String RADIUS_TAG = "radius";
    private static final String USEAUTOCALCALPHAT_THICK_TAG = "useAutoCalcAlphat_thick";
    private static final String ZERODEGASCIRCUMDIR_TAG = "zeroDegAsCircumDir";

    @Override
    public void load(Element springInElement, Laminat laminate) {
        for (Element SpringInElement : XmlValues.getElements(springInElement, ELEMENT_TAG)) {
            String name = SpringInElement.getAttribute(NAME_TAG);

            SpringInInput input = new SpringInInput();
            
            input.setAlphat_thick(XmlValues.getDouble(SpringInElement, ALPHAT_THICK_TAG));
            input.setAngle(XmlValues.getDouble(SpringInElement, ANGLE_TAG));
            input.setBaseTemp(XmlValues.getDouble(SpringInElement, BASETEMP_TAG));
            input.setHardeningTemp(XmlValues.getDouble(SpringInElement, HARDENINGTEMP_TAG));
            input.setRadius(XmlValues.getDouble(SpringInElement, RADIUS_TAG));
            input.setUseAutoCalcAlphat_thick(XmlValues.getBoolean(SpringInElement, USEAUTOCALCALPHAT_THICK_TAG, false));
            input.setZeroDegAsCircumDir(XmlValues.getBoolean(SpringInElement, ZERODEGASCIRCUMDIR_TAG, false));
            
            input.setOpeningMoment(XmlValues.getDouble(SpringInElement, OPENING_MOMENT_TAG, 0.0));

            LoadSaveSpringInModel.loadSpringInModel(SpringInElement, input);
            
            SpringInModuleData data = new SpringInModuleData(laminate, input);
            data.setName(name);

            laminate.getLookup().add(data);
        }
    }

    @Override
    public void store(Document doc, Element springInElement, Laminat laminate) {

        Collection<? extends SpringInModuleData> col = laminate.getLookup().lookupAll(SpringInModuleData.class);

        for (SpringInModuleData data : col) {
            SpringInInput input = data.getSpringInInput();

            Element dataElement = doc.createElement(ELEMENT_TAG);
            dataElement.setAttribute(NAME_TAG, data.getName());
            
            XmlValues.add(doc, dataElement, ALPHAT_THICK_TAG, input.getAlphat_thick());
            XmlValues.add(doc, dataElement, ANGLE_TAG, input.getAngle());
            XmlValues.add(doc, dataElement, BASETEMP_TAG, input.getBaseTemp());
            XmlValues.add(doc, dataElement, HARDENINGTEMP_TAG, input.getHardeningTemp());
            XmlValues.add(doc, dataElement, RADIUS_TAG, input.getRadius());
            XmlValues.add(doc, dataElement, USEAUTOCALCALPHAT_THICK_TAG, input.isUseAutoCalcAlphat_thick());
            XmlValues.add(doc, dataElement, ZERODEGASCIRCUMDIR_TAG, input.isZeroDegAsCircumDir());
            
            // Nur mit Moment, sonst bleibt die Datei wie bei älteren Versionen
            if (input.getOpeningMoment() != 0.0) {
                XmlValues.add(doc, dataElement, OPENING_MOMENT_TAG, input.getOpeningMoment());
            }

            LoadSaveSpringInModel.storeSpringInModel(doc, dataElement, input);

            springInElement.appendChild(dataElement);
        }
    }
}
