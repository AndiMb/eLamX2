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
package de.elamx.clt.calculation;

import de.elamx.clt.CLT_Input;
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

    private static final String KEEPHYGROTHERMALCONSTANT_TAG = "keepHygrothermalConstant";
    private static final String Q_X_TAG = "q_x";
    private static final String Q_Y_TAG = "q_y";

    @Override
    public void load(Element laminateElement, Laminat laminate) {
        for (Element calculationElement : XmlValues.getElements(laminateElement, "calculation")) {
            String name = calculationElement.getAttribute("name");

            CLT_Input dataHolder = loadInput(calculationElement);

            CalculationModuleData data = new CalculationModuleData(laminate, dataHolder);
            data.setName(name);

            laminate.getLookup().add(data);
        }
    }

    public static CLT_Input loadInput(Element calculationElement) {
        CLT_Input dataHolder = new CLT_Input();

        dataHolder.getLoad().setN_x(XmlValues.getDouble(calculationElement, "n_x"));
        dataHolder.getLoad().setN_y(XmlValues.getDouble(calculationElement, "n_y"));
        dataHolder.getLoad().setN_xy(XmlValues.getDouble(calculationElement, "n_xy"));
        dataHolder.getLoad().setM_x(XmlValues.getDouble(calculationElement, "m_x"));
        dataHolder.getLoad().setM_y(XmlValues.getDouble(calculationElement, "m_y"));
        dataHolder.getLoad().setM_xy(XmlValues.getDouble(calculationElement, "m_xy"));

        dataHolder.getLoad().setDeltaT(XmlValues.getDouble(calculationElement, "deltat"));
        dataHolder.getLoad().setDeltaH(XmlValues.getDouble(calculationElement, "deltah"));

        dataHolder.getStrains().setEpsilon_x(XmlValues.getDouble(calculationElement, "epsilon_x"));
        dataHolder.getStrains().setEpsilon_y(XmlValues.getDouble(calculationElement, "epsilon_y"));
        dataHolder.getStrains().setGamma_xy(XmlValues.getDouble(calculationElement, "gamma_xy"));
        dataHolder.getStrains().setKappa_x(XmlValues.getDouble(calculationElement, "kappa_x"));
        dataHolder.getStrains().setKappa_y(XmlValues.getDouble(calculationElement, "kappa_y"));
        dataHolder.getStrains().setKappa_xy(XmlValues.getDouble(calculationElement, "kappa_xy"));

        boolean[] boolA = new boolean[6];
        for (int jj = 0; jj < boolA.length; jj++) {
            boolA[jj] = XmlValues.getBoolean(calculationElement, "useStrain" + jj, false);
        }

        dataHolder.setUseStrains(boolA);
        dataHolder.setKeepHygrothermalConstant(XmlValues.getBoolean(calculationElement, KEEPHYGROTHERMALCONSTANT_TAG, false));

        dataHolder.setQ_x(XmlValues.getDouble(calculationElement, Q_X_TAG, 0.0));
        dataHolder.setQ_y(XmlValues.getDouble(calculationElement, Q_Y_TAG, 0.0));

        return dataHolder;
    }

    @Override
    public void store(Document doc, Element laminateElement, Laminat laminate) {

        Collection<? extends CalculationModuleData> col = laminate.getLookup().lookupAll(CalculationModuleData.class);

        for (CalculationModuleData data : col) {
            CLT_Input dataHolder = data.getDataHolder();

            Element dataElement = doc.createElement("calculation");
            dataElement.setAttribute("name", data.getName());
            
            storeInput(doc, dataElement, dataHolder);

            laminateElement.appendChild(dataElement);
        }
    }
    
    /** Nicht berechenbare Ergebnisse sind NaN. Beim Öffnen werden sie neu bestimmt, in der Datei stören sie andere Programme. */
    private static double finite(double value) {
        return Double.isNaN(value) ? 0.0 : value;
    }

    public static void storeInput(Document doc, Element dataElement, CLT_Input dataHolder){

            XmlValues.add(doc, dataElement, "n_x", finite(dataHolder.getLoad().getN_x()));
            XmlValues.add(doc, dataElement, "n_y", finite(dataHolder.getLoad().getN_y()));
            XmlValues.add(doc, dataElement, "n_xy", finite(dataHolder.getLoad().getN_xy()));
            XmlValues.add(doc, dataElement, "m_x", finite(dataHolder.getLoad().getM_x()));
            XmlValues.add(doc, dataElement, "m_y", finite(dataHolder.getLoad().getM_y()));
            XmlValues.add(doc, dataElement, "m_xy", finite(dataHolder.getLoad().getM_xy()));

            XmlValues.add(doc, dataElement, "deltat", dataHolder.getLoad().getDeltaT());
            XmlValues.add(doc, dataElement, "deltah", dataHolder.getLoad().getDeltaH());

            boolean[] boolA = dataHolder.isUseStrains();
            for (int ii = 0; ii < boolA.length; ii++) {
                XmlValues.add(doc, dataElement, "useStrain" + ii, boolA[ii]);
            }

            // Nur eingeschaltet, sonst bleibt die Datei wie bei älteren Versionen
            if (dataHolder.isKeepHygrothermalConstant()) {
                XmlValues.add(doc, dataElement, KEEPHYGROTHERMALCONSTANT_TAG, true);
            }
            if (dataHolder.getQ_x() != 0.0) {
                XmlValues.add(doc, dataElement, Q_X_TAG, dataHolder.getQ_x());
            }
            if (dataHolder.getQ_y() != 0.0) {
                XmlValues.add(doc, dataElement, Q_Y_TAG, dataHolder.getQ_y());
            }

            XmlValues.add(doc, dataElement, "epsilon_x", finite(dataHolder.getStrains().getEpsilon_x()));
            XmlValues.add(doc, dataElement, "epsilon_y", finite(dataHolder.getStrains().getEpsilon_y()));
            XmlValues.add(doc, dataElement, "gamma_xy", finite(dataHolder.getStrains().getGamma_xy()));
            XmlValues.add(doc, dataElement, "kappa_x", finite(dataHolder.getStrains().getKappa_x()));
            XmlValues.add(doc, dataElement, "kappa_y", finite(dataHolder.getStrains().getKappa_y()));
            XmlValues.add(doc, dataElement, "kappa_xy", finite(dataHolder.getStrains().getKappa_xy()));
        
    }
}
