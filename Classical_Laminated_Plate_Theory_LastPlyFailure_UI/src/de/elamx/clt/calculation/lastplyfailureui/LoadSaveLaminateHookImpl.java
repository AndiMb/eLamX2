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
package de.elamx.clt.calculation.lastplyfailureui;

import de.elamx.clt.calculation.lastplyfailure.LastPlyFailureInput;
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

    public static final String ELEMENT_TAG = "lastplyfailure";
    public static final String NAME_TAG = "name";

    // Eigene Konstanten: Die Namen der Eigenschaften dürfen sich ändern, das Dateiformat nicht
    private static final String DEGRADATIONFACTOR_TAG = "degradationFactor";
    private static final String DEGRADEALLONFIBREFAILURE_TAG = "degradeAllOnFibreFailure";
    private static final String EPSILON_CRIT_TAG = "epsilon_crit";
    private static final String J_A_TAG = "j_a";
    private static final String DELTAT_TAG = "deltat";
    private static final String DELTAH_TAG = "deltah";
    private static final String KEEPHYGROTHERMALCONSTANT_TAG = "keepHygrothermalConstant";

    @Override
    public void load(Element laminateElement, Laminat laminate) {
        for (Element lastPlyFailureElement : XmlValues.getElements(laminateElement, ELEMENT_TAG)) {
            String name = lastPlyFailureElement.getAttribute(NAME_TAG);

            LastPlyFailureInput input = loadInput(lastPlyFailureElement);

            LastPlyFailureModuleData data = new LastPlyFailureModuleData(laminate, input);
            data.setName(name);

            laminate.getLookup().add(data);
        }
    }
    
    public static LastPlyFailureInput loadInput(Element LastPlyFailureElement) {
        LastPlyFailureInput input = new LastPlyFailureInput();
                    
        input.getLoad().setN_x(XmlValues.getDouble(LastPlyFailureElement, "n_x"));
        input.getLoad().setN_y(XmlValues.getDouble(LastPlyFailureElement, "n_y"));
        input.getLoad().setN_xy(XmlValues.getDouble(LastPlyFailureElement, "n_xy"));
        input.getLoad().setM_x(XmlValues.getDouble(LastPlyFailureElement, "m_x"));
        input.getLoad().setM_y(XmlValues.getDouble(LastPlyFailureElement, "m_y"));
        input.getLoad().setM_xy(XmlValues.getDouble(LastPlyFailureElement, "m_xy"));
        input.setDegradationFactor(XmlValues.getDouble(LastPlyFailureElement, DEGRADATIONFACTOR_TAG));
        input.setDegradeAllOnFibreFailure(XmlValues.getBoolean(LastPlyFailureElement, DEGRADEALLONFIBREFAILURE_TAG, false));
        input.setEpsilon_crit(XmlValues.getDouble(LastPlyFailureElement, EPSILON_CRIT_TAG));
        input.setJ_a(XmlValues.getDouble(LastPlyFailureElement, J_A_TAG));
        input.getLoad().setDeltaT(XmlValues.getDouble(LastPlyFailureElement, DELTAT_TAG, 0.0));
        input.getLoad().setDeltaH(XmlValues.getDouble(LastPlyFailureElement, DELTAH_TAG, 0.0));
        input.setKeepHygrothermalConstant(XmlValues.getBoolean(LastPlyFailureElement, KEEPHYGROTHERMALCONSTANT_TAG, false));

        return input;
    }
    
    @Override
    public void store(Document doc, Element laminateElement, Laminat laminate) {
        Collection<? extends LastPlyFailureModuleData> col = laminate.getLookup().lookupAll(LastPlyFailureModuleData.class);

        for (LastPlyFailureModuleData data : col) {
            LastPlyFailureInput input = data.getLastPlyFailureInput();

            Element dataElement = doc.createElement(ELEMENT_TAG);
            dataElement.setAttribute(NAME_TAG, data.getName());

            storeInput(doc, dataElement, input);

            laminateElement.appendChild(dataElement);
        }
    }

    private static void storeInput(Document doc, Element dataElement, LastPlyFailureInput input) {
        XmlValues.add(doc, dataElement, "n_x", input.getLoad().getN_x());
        XmlValues.add(doc, dataElement, "n_y", input.getLoad().getN_y());
        XmlValues.add(doc, dataElement, "n_xy", input.getLoad().getN_xy());
        XmlValues.add(doc, dataElement, "m_x", input.getLoad().getM_x());
        XmlValues.add(doc, dataElement, "m_y", input.getLoad().getM_y());
        XmlValues.add(doc, dataElement, "m_xy", input.getLoad().getM_xy());
        XmlValues.add(doc, dataElement, DEGRADATIONFACTOR_TAG, input.getDegradationFactor());
        XmlValues.add(doc, dataElement, DEGRADEALLONFIBREFAILURE_TAG, input.isDegradeAllOnFibreFailure());
        XmlValues.add(doc, dataElement, EPSILON_CRIT_TAG, input.getEpsilon_crit());
        XmlValues.add(doc, dataElement, J_A_TAG, input.getJ_a());
        // Nur abweichend von der Vorgabe, sonst bleibt die Datei wie bei älteren Versionen
        if (input.getLoad().getDeltaT() != 0.0) {
            XmlValues.add(doc, dataElement, DELTAT_TAG, input.getLoad().getDeltaT());
        }
        if (input.getLoad().getDeltaH() != 0.0) {
            XmlValues.add(doc, dataElement, DELTAH_TAG, input.getLoad().getDeltaH());
        }
        if (input.isKeepHygrothermalConstant()) {
            XmlValues.add(doc, dataElement, KEEPHYGROTHERMALCONSTANT_TAG, true);
        }
    }
}
