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
package de.elamx.micromechanicsui;

import de.elamx.filesupport.LoadReport;
import de.elamx.filesupport.SavedClass;
import de.elamx.filesupport.XmlValues;
import de.elamx.laminate.ELamXObject;
import de.elamx.laminate.eLamXLookup;
import de.elamx.micromechanics.Fiber;
import de.elamx.micromechanics.Matrix;
import de.elamx.micromechanics.MicroMechanicMaterial;
import de.elamx.micromechanics.models.MicroMechModel;
import de.elamx.micromechanics.models.Mischungsregel_m;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import org.openide.util.lookup.Lookups;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 *
 * @author Andreas Hauffe
 */
public class MicroMechanicMaterialLoadSaveImpl {

    public void load(Element eLamXElement) {
        Collection<? extends MicroMechModel> models = Lookups.forPath("elamx/micromechmodel").lookupAll(MicroMechModel.class);
        for (Element materials : XmlValues.getElements(eLamXElement, "materials")) {
            for (Element materialElem : XmlValues.getElements(materials, "material")) {
                if (isMicroMechanicMaterial(materialElem)) {
                    loadMaterial(materialElem, models);
                }
            }
        }
    }

    private static boolean isMicroMechanicMaterial(Element materialElem) {
        return MicroMechanicMaterial.class.getName().equals(SavedClass.getCurrentName(materialElem.getAttribute("class")));
    }

    private static void loadMaterial(Element materialElem, Collection<? extends MicroMechModel> models) {
        String fibreUID = XmlValues.getRequiredText(materialElem, "fibre");
        Fiber fibre = find(Fiber.class, fibreUID);
        String matrixUID = XmlValues.getRequiredText(materialElem, "matrix");
        Matrix matrix = find(Matrix.class, matrixUID);
        if (fibre == null || matrix == null) {
            LoadReport.addSkipped(materialElem, fibre == null ? fibreUID : matrixUID);
            return;
        }

        MicroMechanicMaterial mat = new MicroMechanicMaterial(materialElem.getAttribute("uuid"), materialElem.getAttribute("name"),
                fibre, matrix, XmlValues.getDouble(materialElem, "phi"), true);
        /*
        * ACHTUNG: Wenn ein mikromechanisches Modell gegeben ist, werden hier nicht
        * eventuell zuvor manuell eingegebene Werte gespeichert, sondern die 
        * berechneten des mikromech. Model.
        */
        mat.setEpar(XmlValues.getDouble(materialElem, "Epar"));
        mat.setEnor(XmlValues.getDouble(materialElem, "Enor"));
        mat.setNue12(XmlValues.getDouble(materialElem, "nue12"));
        mat.setG(XmlValues.getDouble(materialElem, "G"));
        mat.setG13(XmlValues.getDouble(materialElem, "G13", 0.0));
        mat.setG23(XmlValues.getDouble(materialElem, "G23", 0.0));
        mat.setRho(XmlValues.getDouble(materialElem, "rho"));
        mat.setAlphaTPar(XmlValues.getDouble(materialElem, "alphaTPar"));
        mat.setAlphaTNor(XmlValues.getDouble(materialElem, "alphaTNor"));
        mat.setBetaPar(XmlValues.getDouble(materialElem, "betaPar"));
        mat.setBetaNor(XmlValues.getDouble(materialElem, "betaNor"));
        mat.setRParTen(XmlValues.getDouble(materialElem, "RParTen"));
        mat.setRParCom(XmlValues.getDouble(materialElem, "RParCom"));
        mat.setRNorTen(XmlValues.getDouble(materialElem, "RNorTen"));
        mat.setRNorCom(XmlValues.getDouble(materialElem, "RNorCom"));
        mat.setRShear(XmlValues.getDouble(materialElem, "RShear"));
        mat.setEParModel(SavedClass.read(materialElem, "Epar_micromechmodel", models, Mischungsregel_m.class));
        mat.setENorModel(SavedClass.read(materialElem, "Enor_micromechmodel", models, Mischungsregel_m.class));
        mat.setNue12Model(SavedClass.read(materialElem, "Nue12_micromechmodel", models, Mischungsregel_m.class));
        mat.setGModel(SavedClass.read(materialElem, "G_micromechmodel", models, Mischungsregel_m.class));
        mat.setRhoModel(SavedClass.read(materialElem, "Rho_micromechmodel", models, Mischungsregel_m.class));
        for (String key : mat.getAdditionalValueKeySet()) {
            if (XmlValues.getText(materialElem, key) != null) {
                mat.putAdditionalValue(key, XmlValues.getDouble(materialElem, key));
            }
        }
    }

    private static <T extends ELamXObject> T find(Class<T> type, String uuid) {
        for (T object : eLamXLookup.getDefault().lookupAll(type)) {
            if (object.getUUID().equals(uuid)) {
                return object;
            }
        }
        return null;
    }

    public void store(Document doc, Element eLamXElement) {
        Set<String> uuids = new HashSet<>();
        for (MicroMechanicMaterial m : eLamXLookup.getDefault().lookupAll(MicroMechanicMaterial.class)) {
            uuids.add(m.getUUID());
        }

        // Vorhandene Elemente werden weiterverwendet: Sie können Zusatzkennwerte nicht geladener Module enthalten
        Element materials = XmlValues.getOrCreate(doc, eLamXElement, "materials");
        HashMap<String, Element> elements = new HashMap<>();
        for (Element materialElem : XmlValues.getElements(materials, "material")) {
            String uuid = materialElem.getAttribute("uuid");
            if (uuids.contains(uuid)) {
                elements.put(uuid, materialElem);
            } else if (isMicroMechanicMaterial(materialElem)) { // im Programmspeicher nicht mehr vorhanden
                materials.removeChild(materialElem);
            }
        }

        for (MicroMechanicMaterial mmm : eLamXLookup.getDefault().lookupAll(MicroMechanicMaterial.class)) {
            Element materialElem = elements.remove(mmm.getUUID());
            if (materialElem == null) {
                materialElem = doc.createElement("material");
                materials.appendChild(materialElem);
            }
            materialElem.setAttribute("class", MicroMechanicMaterial.class.getName());
            materialElem.setAttribute("name", mmm.getName());
            materialElem.setAttribute("uuid", mmm.getUUID());
            XmlValues.set(doc, materialElem, "fibre", mmm.getFibre().getUUID());
            XmlValues.set(doc, materialElem, "matrix", mmm.getMatrix().getUUID());
            XmlValues.set(doc, materialElem, "phi", mmm.getPhi());
            XmlValues.set(doc, materialElem, "Epar", mmm.getEpar());
            XmlValues.set(doc, materialElem, "Enor", mmm.getEnor());
            XmlValues.set(doc, materialElem, "nue12", mmm.getNue12());
            XmlValues.set(doc, materialElem, "G", mmm.getG());
            XmlValues.set(doc, materialElem, "G13", mmm.getG13());
            XmlValues.set(doc, materialElem, "G23", mmm.getG23());
            XmlValues.set(doc, materialElem, "rho", mmm.getRho());
            XmlValues.set(doc, materialElem, "alphaTPar", mmm.getAlphaTPar());
            XmlValues.set(doc, materialElem, "alphaTNor", mmm.getAlphaTNor());
            XmlValues.set(doc, materialElem, "betaPar", mmm.getBetaPar());
            XmlValues.set(doc, materialElem, "betaNor", mmm.getBetaNor());
            XmlValues.set(doc, materialElem, "RParTen", mmm.getRParTen());
            XmlValues.set(doc, materialElem, "RParCom", mmm.getRParCom());
            XmlValues.set(doc, materialElem, "RNorTen", mmm.getRNorTen());
            XmlValues.set(doc, materialElem, "RNorCom", mmm.getRNorCom());
            XmlValues.set(doc, materialElem, "RShear", mmm.getRShear());
            XmlValues.set(doc, materialElem, "Epar_micromechmodel", mmm.getEParModel().getClass().getName());
            XmlValues.set(doc, materialElem, "Enor_micromechmodel", mmm.getENorModel().getClass().getName());
            XmlValues.set(doc, materialElem, "Nue12_micromechmodel", mmm.getNue12Model().getClass().getName());
            XmlValues.set(doc, materialElem, "G_micromechmodel", mmm.getGModel().getClass().getName());
            XmlValues.set(doc, materialElem, "Rho_micromechmodel", mmm.getRhoModel().getClass().getName());
            for (String key : mmm.getAdditionalValueKeySet()) {
                if (mmm.isAdditionalValueGiven(key)) {
                    XmlValues.set(doc, materialElem, key, mmm.getAdditionalValue(key));
                } else {
                    XmlValues.remove(materialElem, key);
                }
            }
        }
    }
}
