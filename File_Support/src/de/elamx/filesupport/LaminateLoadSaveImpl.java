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
package de.elamx.filesupport;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import de.elamx.laminate.LayerMaterial;
import de.elamx.laminate.eLamXLookup;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.Puck;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import org.openide.util.Lookup;
import org.openide.util.lookup.Lookups;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 *
 * @author Andreas Hauffe
 */
@ServiceProvider(service=LoadSaveHook.class, position = 1000)
public class LaminateLoadSaveImpl implements LoadSaveHook{

    private static final String CRITERION_LEVEL_TAG = "criterion_level";
    private static final String SECOND_CRITERION_TAG = "criterion2";
    private static final String LEVEL_ATTRIBUTE = "level";

    @Override
    public void load(Element eLamXElement) {
        Collection<? extends Criterion> criteria = Lookups.forPath("elamx/failurecriteria").lookupAll(Criterion.class);
        HashMap<String, LayerMaterial> materialMap = new HashMap<>();
        for (LayerMaterial m : eLamXLookup.getDefault().lookupAll(LayerMaterial.class)) {
            materialMap.put(m.getUUID(), m);
        }
        for (Element laminatesNode : XmlValues.getElements(eLamXElement, "laminates")) {
            for (Element laminateElem : XmlValues.getElements(laminatesNode, "laminate")) {
                loadLaminate(laminateElem, materialMap, criteria);
            }
        }
    }

    private static void loadLaminate(Element laminateElem, Map<String, LayerMaterial> materialMap, Collection<? extends Criterion> criteria) {
        Laminat laminate = new Laminat(laminateElem.getAttribute("uuid"), laminateElem.getAttribute("name"));
        laminate.setSymmetric(Boolean.parseBoolean(laminateElem.getAttribute("symmetric")));
        laminate.setWithMiddleLayer(Boolean.parseBoolean(laminateElem.getAttribute("with_middle_layer")));
        laminate.setInvertZ(Boolean.parseBoolean(laminateElem.getAttribute("invert_z")));
        laminate.setOffset(XmlValues.getDoubleAttribute(laminateElem, "offset", 0.0));

        for (Element layerElem : XmlValues.getElements(laminateElem, "layer")) {
            double angle = XmlValues.getDouble(layerElem, "angle");
            double thickness = XmlValues.getDouble(layerElem, "thickness");
            String materialUID = XmlValues.getRequiredText(layerElem, "material");
            LayerMaterial material = materialMap.get(materialUID);
            if (material == null) {
                LoadReport.addSkipped(layerElem, materialUID);
                continue;
            }
            Criterion criterion = SavedClass.read(layerElem, "criterion", criteria, Puck.class);
            DataLayer layer = new DataLayer(layerElem.getAttribute("uuid"), layerElem.getAttribute("name"), material, angle, thickness, criterion);
            loadExtendedCheck(layerElem, layer, criteria);
            laminate.addLayer(layer);
        }

        for (LoadSaveLaminateHook lsh : Lookup.getDefault().lookupAll(LoadSaveLaminateHook.class)) {
            lsh.load(laminateElem, laminate);
        }
    }

    /** Ein unbekanntes zweites Kriterium wird ersetzt und gemeldet, sonst fehlte unbemerkt ein Nachweis. */
    private static void loadExtendedCheck(Element layerElem, DataLayer layer, Collection<? extends Criterion> criteria) {
        layer.setCriterionLevel(XmlValues.getDouble(layerElem, CRITERION_LEVEL_TAG, 1.0));
        if (XmlValues.getText(layerElem, SECOND_CRITERION_TAG) != null) {
            layer.setSecondCriterion(SavedClass.read(layerElem, SECOND_CRITERION_TAG, criteria, Puck.class));
            layer.setSecondCriterionLevel(XmlValues.getDoubleAttribute(XmlValues.getElements(layerElem, SECOND_CRITERION_TAG).get(0), LEVEL_ATTRIBUTE, 1.0));
        }
    }

    @Override
    public void store(Document doc, Element eLamXElement) {
        Element laminates = XmlValues.getOrCreate(doc, eLamXElement, "laminates");
        for (Element laminateElem : XmlValues.getElements(laminates, "laminate")) {
            laminates.removeChild(laminateElem);
        }

        for (Laminat lam : eLamXLookup.getDefault().lookupAll(Laminat.class)) {
            Element laminate = doc.createElement("laminate");
            laminate.setAttribute("uuid", lam.getUUID());
            laminate.setAttribute("name", lam.getName());
            laminate.setAttribute("symmetric", Boolean.toString(lam.isSymmetric()));
            laminate.setAttribute("with_middle_layer", Boolean.toString(lam.isWithMiddleLayer()));
            laminate.setAttribute("invert_z", Boolean.toString(lam.isInvertZ()));
            laminate.setAttribute("offset", Double.toString(lam.getOffset()));

            for (Layer lay : lam.getOriginalLayers()){
                Element layer = doc.createElement("layer");
                layer.setAttribute("uuid", lay.getUUID());
                layer.setAttribute("name", lay.getName());
                XmlValues.add(doc, layer, "thickness", lay.getThickness());
                XmlValues.add(doc, layer, "angle", lay.getAngle());
                XmlValues.add(doc, layer, "material", lay.getMaterial().getUUID());
                XmlValues.add(doc, layer, "criterion", lay.getCriterion().getClass().getName());
                if (lay.getCriterionLevel() != 1.0) {
                    XmlValues.add(doc, layer, CRITERION_LEVEL_TAG, lay.getCriterionLevel());
                }
                if (lay.getSecondCriterion() != null) {
                    Element second = doc.createElement(SECOND_CRITERION_TAG);
                    second.setAttribute(LEVEL_ATTRIBUTE, Double.toString(lay.getSecondCriterionLevel()));
                    second.setTextContent(lay.getSecondCriterion().getClass().getName());
                    layer.appendChild(second);
                }
                laminate.appendChild(layer);
            }

            for (LoadSaveLaminateHook lsh : Lookup.getDefault().lookupAll(LoadSaveLaminateHook.class)) {
                lsh.store(doc, laminate, lam);
            }

            laminates.appendChild(laminate);
        }
    }
}
