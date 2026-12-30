/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and
 *  numerical methods.
 *
 *  Further information can be found here:
 *  http://www.elamx.de
 *
 *  Copyright (C) 2026 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.clt.pressurevesselui.services;

import de.elamx.clt.pressurevessel.optimization.TubeReserveFactorImplementation;
import de.elamx.clt.pressurevesselui.LoadSaveLaminateHookImpl;
import de.elamx.clt.pressurevesselui.PressureVesselModuleData;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.optimization.MRFC_ModuleDataGenerator;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Speichert die Nebenbedingung mit den Elementen des Rohres und legt am optimierten Laminat das Rohr an. */
@ServiceProvider(service = MRFC_ModuleDataGenerator.class)
public class TubeModuleDataGenerator implements MRFC_ModuleDataGenerator {

    @Override
    public boolean generateELamXModuleData(Laminat laminat, MinimalReserveFactorCalculator calculator) {
        if (calculator instanceof TubeReserveFactorImplementation tube) {
            laminat.getLookup().add(new PressureVesselModuleData(laminat, tube.getInput().copy()));
            return true;
        }
        return false;
    }

    @Override
    public String getCalculatorClassName() {
        return TubeReserveFactorImplementation.class.getName();
    }

    @Override
    public MinimalReserveFactorCalculator load(Element element) {
        return new TubeReserveFactorImplementation(LoadSaveLaminateHookImpl.loadTube(element));
    }

    @Override
    public void store(Document doc, Element element, MinimalReserveFactorCalculator calculator) {
        if (calculator instanceof TubeReserveFactorImplementation tube) {
            LoadSaveLaminateHookImpl.storeTube(doc, element, tube.getInput());
        }
    }
}
