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
package de.elamx.clt.optimizationui;

import de.elamx.clt.optimization.OptimizationInput;
import de.elamx.clt.optimization.Optimizer;
import de.elamx.filesupport.LoadReport;
import de.elamx.filesupport.LoadSaveHook;
import de.elamx.filesupport.SavedClass;
import de.elamx.filesupport.XmlValues;
import de.elamx.laminate.LayerMaterial;
import de.elamx.laminate.eLamXLookup;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.optimization.MRFC_ModuleDataGenerator;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import java.util.ArrayList;
import org.openide.util.Lookup;
import org.openide.util.lookup.Lookups;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 *
 * @author Andreas Hauffe
 */
@ServiceProvider(service = LoadSaveHook.class, position = 2000)
public class OptimizationLoadSaveHookImpl implements LoadSaveHook {

    @Override
    public void load(Element eLamXElement) {
        for (Element optimizationsNode : XmlValues.getElements(eLamXElement, "optimizations")) {
            for (Element optimizationElem : XmlValues.getElements(optimizationsNode, "optimization")) {
                loadOptimization(optimizationElem);
            }
        }
    }

    private static void loadOptimization(Element optimizationElem) {
        int angletype = XmlValues.getInt(optimizationElem, "angletype");
        double thickness = XmlValues.getDouble(optimizationElem, "thickness");
        boolean symmetricLaminat = XmlValues.getBoolean(optimizationElem, "symmetriclaminat", false);

        String materialUUID = XmlValues.getRequiredText(optimizationElem, "material");
        LayerMaterial material = null;
        for (LayerMaterial m : eLamXLookup.getDefault().lookupAll(LayerMaterial.class)) {
            if (m.getUUID().equals(materialUUID)) {
                material = m;
            }
        }
        String criterionClassName = XmlValues.getRequiredText(optimizationElem, "criterion");
        Criterion criterion = SavedClass.find(Lookups.forPath("elamx/failurecriteria").lookupAll(Criterion.class), criterionClassName);
        String optimizerClassName = XmlValues.getRequiredText(optimizationElem, "optimizer");
        Optimizer optimizer = SavedClass.find(Lookup.getDefault().lookupAll(Optimizer.class), optimizerClassName);
        if (material == null || criterion == null || optimizer == null) {
            LoadReport.addSkipped(optimizationElem, material == null ? materialUUID : criterion == null ? criterionClassName : optimizerClassName);
            return;
        }

        ArrayList<MinimalReserveFactorCalculator> mrfcArrayList = new ArrayList<>();
        for (Element mrfcElem : XmlValues.getElements(optimizationElem, "minimalReserverFactorCalculator")) {
            String classname = mrfcElem.getAttribute("classname");
            MRFC_ModuleDataGenerator generator = findGenerator(SavedClass.getCurrentName(classname));
            if (generator == null) {
                // Ohne diese Nebenbedingung wäre es eine andere Optimierung
                LoadReport.addSkipped(optimizationElem, classname);
                return;
            }
            mrfcArrayList.add(generator.load(mrfcElem));
        }

        Element anglesElement = (Element) optimizationElem.getElementsByTagName("angles").item(0);
        if (anglesElement == null) {
            LoadReport.addSkipped(optimizationElem, "angles");
            return;
        }
        double[] angles = new double[(int) XmlValues.getDoubleAttribute(anglesElement, "number", 0)];
        for (int jj = 0; jj < angles.length; jj++) {
            angles[jj] = XmlValues.getDouble(anglesElement, "angle" + jj);
        }

        OptimizationInput input = new OptimizationInput(angles, thickness, material, criterion, mrfcArrayList, symmetricLaminat);

        OptimizationModuleData data = new OptimizationModuleData(input, true);
        data.setName(optimizationElem.getAttribute("name"));
        data.setAngleType(angletype);
        data.setOptimizer(optimizer);
    }

    private static MRFC_ModuleDataGenerator findGenerator(String calculatorClassName) {
        for (MRFC_ModuleDataGenerator g : Lookup.getDefault().lookupAll(MRFC_ModuleDataGenerator.class)) {
            if (g.getCalculatorClassName().equals(calculatorClassName)) {
                return g;
            }
        }
        return null;
    }

    @Override
    public void store(Document doc, Element eLamXElement) {
        Element optimizations = XmlValues.getOrCreate(doc, eLamXElement, "optimizations");
        for (Element optimizationElem : XmlValues.getElements(optimizations, "optimization")) {
            optimizations.removeChild(optimizationElem);
        }

        for (OptimizationModuleData data : eLamXLookup.getDefault().lookupAll(OptimizationModuleData.class)) {
            OptimizationInput input = data.getOptimizationInput();

            Element dataElement = doc.createElement("optimization");
            dataElement.setAttribute("name", data.getName());

            XmlValues.add(doc, dataElement, "angletype", data.getAngleType());
            XmlValues.add(doc, dataElement, "optimizer", data.getOptimizer().getClass().getName());

            XmlValues.add(doc, dataElement, "thickness", input.getThickness());
            XmlValues.add(doc, dataElement, "material", input.getMaterial().getUUID());
            XmlValues.add(doc, dataElement, "criterion", input.getCriterion().getClass().getName());
            XmlValues.add(doc, dataElement, "symmetriclaminat", input.isSymmetricLaminat());

            double[] angles = input.getAngles();

            Element anglesElem = doc.createElement("angles");
            anglesElem.setAttribute("number", Integer.toString(angles.length));
            dataElement.appendChild(anglesElem);

            for (int ii = 0; ii < angles.length; ii++) {
                XmlValues.add(doc, anglesElem, "angle" + ii, angles[ii]);
            }

            for (MinimalReserveFactorCalculator mrfc : input.getCalculators()) {
                Element calcElem = doc.createElement("minimalReserverFactorCalculator");
                calcElem.setAttribute("classname", mrfc.getClass().getName());
                findGenerator(mrfc.getClass().getName()).store(doc, calcElem, mrfc);
                dataElement.appendChild(calcElem);
            }
            optimizations.appendChild(dataElement);
        }
    }
}
