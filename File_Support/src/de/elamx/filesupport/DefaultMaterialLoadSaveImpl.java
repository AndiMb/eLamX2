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

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.eLamXLookup;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 *
 * @author Andreas Hauffe
 */
@ServiceProvider(service = LoadSaveHook.class, position = 200)
public class DefaultMaterialLoadSaveImpl implements LoadSaveHook {

    @Override
    public void load(Element eLamXElement) {
        readDefaultMaterials(eLamXElement, true);
    }
    
    public static ArrayList<DefaultMaterial> readDefaultMaterials(Element eLamXElement, boolean addToLookup){

        ArrayList<DefaultMaterial> materialsList = new ArrayList<>();

        for (Element materials : XmlValues.getElements(eLamXElement, "materials")) {
            for (Element materialElem : XmlValues.getElements(materials, "material")) {
                if (isDefaultMaterial(materialElem)) {
                    materialsList.add(readDefaultMaterial(materialElem, addToLookup));
                }
            }
        }

        return materialsList;
    }

    private static boolean isDefaultMaterial(Element materialElem) {
        return DefaultMaterial.class.getName().equals(SavedClass.getCurrentName(materialElem.getAttribute("class")));
    }

    private static DefaultMaterial readDefaultMaterial(Element materialElem, boolean addToLookup) {
        // Erst alles lesen: Das Material meldet sich beim Anlegen im eLamXLookup an
        double Epar = XmlValues.getDouble(materialElem, "Epar");
        double Enor = XmlValues.getDouble(materialElem, "Enor");
        double nue12 = XmlValues.getDouble(materialElem, "nue12");
        double G = XmlValues.getDouble(materialElem, "G");
        double rho = XmlValues.getDouble(materialElem, "rho");
        DefaultMaterial mat = new DefaultMaterial(materialElem.getAttribute("uuid"), materialElem.getAttribute("name"), Epar, Enor, nue12, G, rho, addToLookup);
        mat.setG13(XmlValues.getDouble(materialElem, "G13", 0.0));
        mat.setG23(XmlValues.getDouble(materialElem, "G23", 0.0));
        mat.setAlphaTPar(XmlValues.getDouble(materialElem, "alphaTPar"));
        mat.setAlphaTNor(XmlValues.getDouble(materialElem, "alphaTNor"));
        mat.setBetaPar(XmlValues.getDouble(materialElem, "betaPar"));
        mat.setBetaNor(XmlValues.getDouble(materialElem, "betaNor"));
        mat.setRParTen(XmlValues.getDouble(materialElem, "RParTen"));
        mat.setRParCom(XmlValues.getDouble(materialElem, "RParCom"));
        mat.setRNorTen(XmlValues.getDouble(materialElem, "RNorTen"));
        mat.setRNorCom(XmlValues.getDouble(materialElem, "RNorCom"));
        mat.setRShear(XmlValues.getDouble(materialElem, "RShear"));
        for (String key : mat.getAdditionalValueKeySet()) {
            if (XmlValues.getText(materialElem, key) != null) {
                mat.putAdditionalValue(key, XmlValues.getDouble(materialElem, key));
            }
        }
        return mat;
    }

    @Override
    public void store(Document doc, Element eLamXElement) {
        Set<String> uuids = new HashSet<>();
        for (DefaultMaterial m : eLamXLookup.getDefault().lookupAll(DefaultMaterial.class)) {
            uuids.add(m.getUUID());
        }

        // Vorhandene Elemente werden weiterverwendet: Sie können Zusatzkennwerte nicht geladener Module enthalten
        Element materials = XmlValues.getOrCreate(doc, eLamXElement, "materials");
        HashMap<String, Element> elements = new HashMap<>();
        for (Element materialElem : XmlValues.getElements(materials, "material")) {
            String uuid = materialElem.getAttribute("uuid");
            if (uuids.contains(uuid)) {
                elements.put(uuid, materialElem);
            } else if (isDefaultMaterial(materialElem)) { // im Programmspeicher nicht mehr vorhanden
                materials.removeChild(materialElem);
            }
        }

        for (DefaultMaterial dm : eLamXLookup.getDefault().lookupAll(DefaultMaterial.class)) {
            Element materialElem = elements.remove(dm.getUUID());
            if (materialElem == null) {
                materialElem = doc.createElement("material");
                materials.appendChild(materialElem);
            }
            materialElem.setAttribute("class", DefaultMaterial.class.getName());
            materialElem.setAttribute("name", dm.getName());
            materialElem.setAttribute("uuid", dm.getUUID());
            XmlValues.set(doc, materialElem, "Epar", dm.getEpar());
            XmlValues.set(doc, materialElem, "Enor", dm.getEnor());
            XmlValues.set(doc, materialElem, "nue12", dm.getNue12());
            XmlValues.set(doc, materialElem, "G", dm.getG());
            XmlValues.set(doc, materialElem, "G13", dm.getG13());
            XmlValues.set(doc, materialElem, "G23", dm.getG23());
            XmlValues.set(doc, materialElem, "rho", dm.getRho());
            XmlValues.set(doc, materialElem, "alphaTPar", dm.getAlphaTPar());
            XmlValues.set(doc, materialElem, "alphaTNor", dm.getAlphaTNor());
            XmlValues.set(doc, materialElem, "betaPar", dm.getBetaPar());
            XmlValues.set(doc, materialElem, "betaNor", dm.getBetaNor());
            XmlValues.set(doc, materialElem, "RParTen", dm.getRParTen());
            XmlValues.set(doc, materialElem, "RParCom", dm.getRParCom());
            XmlValues.set(doc, materialElem, "RNorTen", dm.getRNorTen());
            XmlValues.set(doc, materialElem, "RNorCom", dm.getRNorCom());
            XmlValues.set(doc, materialElem, "RShear", dm.getRShear());
            for (String key : dm.getAdditionalValueKeySet()) {
                if (dm.isAdditionalValueGiven(key)) {
                    XmlValues.set(doc, materialElem, key, dm.getAdditionalValue(key));
                } else {
                    XmlValues.remove(materialElem, key);
                }
            }
        }
    }
}
