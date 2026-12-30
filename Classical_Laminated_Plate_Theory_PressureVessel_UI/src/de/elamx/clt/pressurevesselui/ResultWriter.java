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
package de.elamx.clt.pressurevesselui;

import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.pressurevessel.PressureVesselInput;
import de.elamx.laminate.Laminat;
import java.io.IOException;
import java.io.Writer;
import java.io.PrintWriter;
import java.util.Locale;
import org.openide.util.NbBundle;

/**
 *
 * @author Andreas Hauffe
 */
public class ResultWriter {

    public static void writeResults(Writer file, Laminat laminate, PressureVesselInput input, CLT_LayerResult[] results) throws IOException {
        de.elamx.clt.calculation.calc.ResultWriter.writeReport(file, "Pressure Vessel", laminate, results, 0, out -> writeLoads(out, input));
    }

    private static void writeLoads(PrintWriter out, PressureVesselInput input) {
        Locale lo = Locale.ENGLISH;

        out.println("Pressue load :");
        out.println();
        out.printf(lo,"  nxx  = %-17.10E%n", input.getRadius());
        out.printf(lo,"  nyy  = %-17.10E%n", input.getPressure());
        
        switch (input.getRadiusType()){
            case PressureVesselInput.RADIUSTYPE_INNER:
            out.printf(lo,"  nxy  = %s%n", NbBundle.getMessage(CLT_PressureVesselTopComponent.class, "CLT_PressureVesselTopComponent.radiusTypeBox.item0"));
            break;
            case PressureVesselInput.RADIUSTYPE_MEAN:
            out.printf(lo,"  nxy  = %s%n", NbBundle.getMessage(CLT_PressureVesselTopComponent.class, "CLT_PressureVesselTopComponent.radiusTypeBox.item1"));
            break;
            case PressureVesselInput.RADIUSTYPE_OUTER:
            out.printf(lo,"  nxy  = %s%n", NbBundle.getMessage(CLT_PressureVesselTopComponent.class, "CLT_PressureVesselTopComponent.radiusTypeBox.item2"));
            break;
            default:
            out.printf(lo,"  nxy  = %s%n", NbBundle.getMessage(CLT_PressureVesselTopComponent.class, "CLT_PressureVesselTopComponent.radiusTypeBox.item1"));
        }
        if (input.isBucklingUnchecked()) {
            out.println();
            out.println("Buckling under external pressure is not checked, the length is missing.");
        }
    }

}
