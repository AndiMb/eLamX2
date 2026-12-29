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
package de.elamx.clt.plateui.buckling;

import de.elamx.clt.plateui.LoadSaveAnsatz;
import de.elamx.clt.plate.BucklingInput;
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
 * @author Andreas Hauffe
 */
@ServiceProvider(service = LoadSaveLaminateHook.class)
public class LoadSaveLaminateHookImpl implements LoadSaveLaminateHook {

    @Override
    public void load(Element laminateElement, Laminat laminate) {
        for (Element BucklingElement : XmlValues.getElements(laminateElement, "buckling")) {
            String name = BucklingElement.getAttribute("name");

            BucklingInput input = loadInput(BucklingElement);

            BucklingModuleData data = new BucklingModuleData(laminate, input);
            data.setName(name);

            laminate.getLookup().add(data);
        }
    }

    public static BucklingInput loadInput(Element BucklingElement) {

        BucklingInput input = new BucklingInput();

        input.setNx(XmlValues.getDouble(BucklingElement, "n_x"));
        input.setNy(XmlValues.getDouble(BucklingElement, "n_y"));
        input.setNxy(XmlValues.getDouble(BucklingElement, "n_xy"));

        input.setLength(XmlValues.getDouble(BucklingElement, "length"));
        input.setWidth(XmlValues.getDouble(BucklingElement, "width"));

        input.setBcx(XmlValues.getInt(BucklingElement, "bcx"));
        input.setBcy(XmlValues.getInt(BucklingElement, "bcy"));

        input.setM(XmlValues.getInt(BucklingElement, "m"));
        input.setN(XmlValues.getInt(BucklingElement, "n"));

        input.setDMatrixService(LoadSaveDMatrixService.loadDMatrixService(BucklingElement));

        LoadSaveAnsatz.load(BucklingElement, input);
        input.setStiffenerLoad(XmlValues.getBoolean(BucklingElement, "stiffenerLoad", false));

        LoadSaveStiffeners.loadStiffeners(BucklingElement, input);

        return input;
    }

    @Override
    public void store(Document doc, Element laminateElement, Laminat laminate) {

        Collection<? extends BucklingModuleData> col = laminate.getLookup().lookupAll(BucklingModuleData.class);

        for (BucklingModuleData data : col) {
            BucklingInput input = data.getBucklingInput();

            Element dataElement = doc.createElement("buckling");
            dataElement.setAttribute("name", data.getName());
            
            storeInput(doc, dataElement, input);

            LoadSaveStiffeners.storeStiffeners(doc, dataElement, input);

            laminateElement.appendChild(dataElement);
        }
    }

    public static void storeInput(Document doc, Element dataElement, BucklingInput input) {

        XmlValues.add(doc, dataElement, "n_x", input.getNx());
        XmlValues.add(doc, dataElement, "n_y", input.getNy());
        XmlValues.add(doc, dataElement, "n_xy", input.getNxy());

        XmlValues.add(doc, dataElement, "length", input.getLength());
        XmlValues.add(doc, dataElement, "width", input.getWidth());

        XmlValues.add(doc, dataElement, "bcx", input.getBcx());
        XmlValues.add(doc, dataElement, "bcy", input.getBcy());

        XmlValues.add(doc, dataElement, "m", input.getM());
        XmlValues.add(doc, dataElement, "n", input.getN());

        LoadSaveDMatrixService.storeDMatrixService(doc, dataElement, input.getDMatrixService());

        LoadSaveAnsatz.store(doc, dataElement, input);
        if (input.isStiffenerLoad()) {
            XmlValues.add(doc, dataElement, "stiffenerLoad", true);
        }
    }
}
