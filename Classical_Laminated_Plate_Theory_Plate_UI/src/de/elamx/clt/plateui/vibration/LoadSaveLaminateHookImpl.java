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
package de.elamx.clt.plateui.vibration;

import de.elamx.clt.plateui.LoadSaveAnsatz;
import de.elamx.clt.plate.VibrationInput;
import de.elamx.clt.plateui.stiffenerui.LoadSaveDMatrixService;
import de.elamx.clt.plateui.stiffenerui.LoadSaveStiffeners;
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

    @Override
    public void load(Element laminateElement, Laminat laminate) {
        for (Element VibrationElement : XmlValues.getElements(laminateElement, "vibration")) {
            String name = VibrationElement.getAttribute("name");

            VibrationInput input = new VibrationInput();
            
            input.setLength(XmlValues.getDouble(VibrationElement, "length"));
            input.setWidth(XmlValues.getDouble(VibrationElement, "width"));
            
            input.setBcx(XmlValues.getInt(VibrationElement, "bcx"));
            input.setBcy(XmlValues.getInt(VibrationElement, "bcy"));
            
            input.setM(XmlValues.getInt(VibrationElement, "m"));
            input.setN(XmlValues.getInt(VibrationElement, "n"));

            input.setDMatrixService(LoadSaveDMatrixService.loadDMatrixService(VibrationElement));

            LoadSaveAnsatz.load(VibrationElement, input);

            LoadSaveStiffeners.loadStiffeners(VibrationElement, input);
            
            VibrationModuleData data = new VibrationModuleData(laminate, input);
            data.setName(name);

            laminate.getLookup().add(data);
        }
    }

    @Override
    public void store(Document doc, Element laminateElement, Laminat laminate) {

        Collection<? extends VibrationModuleData> col = laminate.getLookup().lookupAll(VibrationModuleData.class);

        for (VibrationModuleData data : col) {
            VibrationInput input = data.getVibrationInput();

            Element dataElement = doc.createElement("vibration");
            dataElement.setAttribute("name", data.getName());
            
            XmlValues.add(doc, dataElement, "length", input.getLength());
            XmlValues.add(doc, dataElement, "width", input.getWidth());
            
            XmlValues.add(doc, dataElement, "bcx", input.getBcx());
            XmlValues.add(doc, dataElement, "bcy", input.getBcy());
            
            XmlValues.add(doc, dataElement, "m", input.getM());
            XmlValues.add(doc, dataElement, "n", input.getN());
            
            LoadSaveDMatrixService.storeDMatrixService(doc, dataElement, input.getDMatrixService());

            LoadSaveAnsatz.store(doc, dataElement, input);
                
            LoadSaveStiffeners.storeStiffeners(doc, dataElement, input);

            laminateElement.appendChild(dataElement);
        }
    }
}
