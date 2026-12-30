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
package de.elamx.laminate.addFailureCriteriaLSDYNA;

import de.elamx.laminate.Material;
import org.openide.util.NbBundle;

/** Gemeinsame Prüfung der Kriterien mit Faserknicken. */
final class KinkBand {

    private KinkBand() {
    }

    /**
     * Der Knickwinkel folgt aus der Bedingung, dass die Lage bei reinem Längsdruck
     * genau bei ihrer Druckfestigkeit versagt. Ist die Schubfestigkeit im Vergleich
     * dazu zu groß, hat die Gleichung keine reelle Lösung. Ohne diese Prüfung hielt
     * die Lage dann jeden Längsdruck aus.
     *
     * @param eta_L Reibungsbeiwert längs der Faser
     * @return Fehlertext oder {@code null}
     */
    static String getError(Material material, double eta_L) {
        double ratio = material.getRShear() / material.getRParCom();
        if (4.0 * (ratio + eta_L) * ratio <= 1.0) {
            return null;
        }
        return NbBundle.getMessage(KinkBand.class, "KinkBand.undefined", material.getRShear(), material.getRParCom(), material.getRNorCom());
    }
}
