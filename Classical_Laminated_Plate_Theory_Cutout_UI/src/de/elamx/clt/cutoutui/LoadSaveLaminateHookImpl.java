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

import de.elamx.clt.calculation.QuantityStorage;
import de.elamx.clt.cutout.CutoutInput;
import de.elamx.clt.cutout.NotchInput;
import de.elamx.filesupport.LoadSaveLaminateHook;
import de.elamx.filesupport.XmlValues;
import de.elamx.laminate.Laminat;
import java.util.Collection;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 *
 * @author raedel
 */
@ServiceProvider(service = LoadSaveLaminateHook.class)
public class LoadSaveLaminateHookImpl implements LoadSaveLaminateHook {
    
    public static final String ELEMENT_TAG = "cutout";
    public static final String NAME_TAG = "name";
    
    public static final String NXX_TAG = "n_xx";
    public static final String NYY_TAG = "n_yy";
    public static final String NXY_TAG = "n_xy";
    
    public static final String MXX_TAG = "m_xx";
    public static final String MYY_TAG = "m_yy";
    public static final String MXY_TAG = "m_xy";
    
    public static final String VAL_TAG = "val";
    
    public static final String NOTCH_METHOD_TAG = "notch_method";

    @Override
    public void load(Element cutoutElement, Laminat laminate) {
        for (Element CutoutElement : XmlValues.getElements(cutoutElement, ELEMENT_TAG)) {
            String name = CutoutElement.getAttribute(NAME_TAG);

            CutoutInput input = new CutoutInput();
            
            input.setNXX(XmlValues.getDouble(CutoutElement, NXX_TAG));
            input.setNYY(XmlValues.getDouble(CutoutElement, NYY_TAG));
            input.setNXY(XmlValues.getDouble(CutoutElement, NXY_TAG));
            
            input.setMXX(XmlValues.getDouble(CutoutElement, MXX_TAG));
            input.setMYY(XmlValues.getDouble(CutoutElement, MYY_TAG));
            input.setMXY(XmlValues.getDouble(CutoutElement, MXY_TAG));
            
            input.setValues(XmlValues.getInt(CutoutElement, VAL_TAG));
            
            LoadSaveCutoutGeometry.loadCutoutGeometry(CutoutElement, input);
            
            NotchInput notch = input.getNotch();
            QuantityStorage.load(CutoutElement, notch);
            notch.setMethod(QuantityStorage.load(CutoutElement, NOTCH_METHOD_TAG, NotchInput.Method.values(), notch.getMethod()));
            
            CutoutModuleData data = new CutoutModuleData(laminate, input);
            data.setName(name);

            laminate.getLookup().add(data);
        }
    }

    @Override
    public void store(Document doc, Element cutoutElement, Laminat laminate) {

        Collection<? extends CutoutModuleData> col = laminate.getLookup().lookupAll(CutoutModuleData.class);

        for (CutoutModuleData data : col) {
            CutoutInput input = data.getCutoutInput();

            Element dataElement = doc.createElement(ELEMENT_TAG);
            dataElement.setAttribute(NAME_TAG, data.getName());
            
            XmlValues.add(doc, dataElement, NXX_TAG, input.getNXX());
            XmlValues.add(doc, dataElement, NYY_TAG, input.getNYY());
            XmlValues.add(doc, dataElement, NXY_TAG, input.getNXY());
            
            XmlValues.add(doc, dataElement, MXX_TAG, input.getMXX());
            XmlValues.add(doc, dataElement, MYY_TAG, input.getMYY());
            XmlValues.add(doc, dataElement, MXY_TAG, input.getMXY());
            
            XmlValues.add(doc, dataElement, VAL_TAG, input.getValues());
            
            LoadSaveCutoutGeometry.storeCutoutGeometry(doc, dataElement, input);
            
            // Nur Abweichungen von der Vorgabe, damit vorhandene Dateien unverändert bleiben
            NotchInput notch = input.getNotch();
            QuantityStorage.store(doc, dataElement, notch, notch.getQuantities());
            if (notch.getMethod() != NotchInput.Method.PSC) {
                XmlValues.add(doc, dataElement, NOTCH_METHOD_TAG, notch.getMethod().getKey());
            }

            cutoutElement.appendChild(dataElement);
        }
    }
}
