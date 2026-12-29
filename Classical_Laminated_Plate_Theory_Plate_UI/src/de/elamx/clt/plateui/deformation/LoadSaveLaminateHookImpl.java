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
package de.elamx.clt.plateui.deformation;

import de.elamx.clt.plateui.LoadSaveAnsatz;
import de.elamx.clt.plate.DeformationInput;
import de.elamx.clt.plate.Mechanical.PointLoad;
import de.elamx.clt.plate.Mechanical.SurfaceLoad_const_full;
import de.elamx.clt.plate.Mechanical.TransverseLoad;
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
        for (Element DeformationElement : XmlValues.getElements(laminateElement, "deformation")) {
            String name = DeformationElement.getAttribute("name");

            DeformationInput input = loadInput(DeformationElement);

            DeformationModuleData data = new DeformationModuleData(laminate, input);
            data.setName(name);

            laminate.getLookup().add(data);
        }
    }

    public static DeformationInput loadInput(Element DeformationElement) {

        DeformationInput input = new DeformationInput();

        input.setLength(XmlValues.getDouble(DeformationElement, "length"));
        input.setWidth(XmlValues.getDouble(DeformationElement, "width"));

        input.setBcx(XmlValues.getInt(DeformationElement, "bcx"));
        input.setBcy(XmlValues.getInt(DeformationElement, "bcy"));

        input.setM(XmlValues.getInt(DeformationElement, "m"));
        input.setN(XmlValues.getInt(DeformationElement, "n"));

        input.setDMatrixService(LoadSaveDMatrixService.loadDMatrixService(DeformationElement));
        
        input.setMaxDisplacementInZ(XmlValues.getDouble(DeformationElement, "maxDisplacement", 0.0));

        loadPointLoad(DeformationElement, input);

        loadSurfaceLoad_const_full(DeformationElement, input);

        LoadSaveAnsatz.load(DeformationElement, input);

        LoadSaveStiffeners.loadStiffeners(DeformationElement, input);

        return input;

    }

    @Override
    public void store(Document doc, Element laminateElement, Laminat laminate) {

        Collection<? extends DeformationModuleData> col = laminate.getLookup().lookupAll(DeformationModuleData.class);

        for (DeformationModuleData data : col) {
            DeformationInput input = data.getDeformationInput();

            Element dataElement = doc.createElement("deformation");
            dataElement.setAttribute("name", data.getName());
            
            storeInput(doc, dataElement, input);

            LoadSaveStiffeners.storeStiffeners(doc, dataElement, input);

            laminateElement.appendChild(dataElement);
        }
    }

    public static void storeInput(Document doc, Element dataElement, DeformationInput input) {

        XmlValues.add(doc, dataElement, "length", input.getLength());
        XmlValues.add(doc, dataElement, "width", input.getWidth());

        XmlValues.add(doc, dataElement, "bcx", input.getBcx());
        XmlValues.add(doc, dataElement, "bcy", input.getBcy());

        XmlValues.add(doc, dataElement, "m", input.getM());
        XmlValues.add(doc, dataElement, "n", input.getN());
        
        LoadSaveDMatrixService.storeDMatrixService(doc, dataElement, input.getDMatrixService());

        LoadSaveAnsatz.store(doc, dataElement, input);
        
        XmlValues.add(doc, dataElement, "maxDisplacement", input.getMaxDisplacementInZ());

        for (TransverseLoad load : input.getLoads()) {
            if (load instanceof PointLoad) {
                savePointLoad(doc, dataElement, (PointLoad) load);
            } else if (load instanceof SurfaceLoad_const_full) {
                saveSurfaceLoad_const_full(doc, dataElement, (SurfaceLoad_const_full) load);
            }
        }

    }

    private static void savePointLoad(Document doc, Element dataElement, PointLoad pl) {

        Element plElem = doc.createElement("pointload");

        plElem.setAttribute("name", pl.getName());

        XmlValues.add(doc, plElem, "xposition", pl.getX());
        XmlValues.add(doc, plElem, "yposition", pl.getY());
        XmlValues.add(doc, plElem, "force", pl.getForce());

        dataElement.appendChild(plElem);
    }

    private static void loadPointLoad(Element DeformationElement, DeformationInput input) {

        for (Element plElem : XmlValues.getElements(DeformationElement, "pointload")) {
            String name = plElem.getAttribute("name");
            double xposition = XmlValues.getDouble(plElem, "xposition");
            double yposition = XmlValues.getDouble(plElem, "yposition");
            double force = XmlValues.getDouble(plElem, "force");

            PointLoad pl = new PointLoad(name, xposition, yposition, force);

            input.addLoad(pl);
        }
    }

    private static void saveSurfaceLoad_const_full(Document doc, Element dataElement, SurfaceLoad_const_full pl) {

        Element plElem = doc.createElement("surfaceLoad_const_full");

        plElem.setAttribute("name", pl.getName());

        XmlValues.add(doc, plElem, "force", pl.getForce());

        dataElement.appendChild(plElem);
    }

    private static void loadSurfaceLoad_const_full(Element DeformationElement, DeformationInput input) {

        for (Element plElem : XmlValues.getElements(DeformationElement, "surfaceLoad_const_full")) {
            String name = plElem.getAttribute("name");
            double force = XmlValues.getDouble(plElem, "force");

            SurfaceLoad_const_full pl = new SurfaceLoad_const_full(name, force);

            input.addLoad(pl);
        }
    }
}
