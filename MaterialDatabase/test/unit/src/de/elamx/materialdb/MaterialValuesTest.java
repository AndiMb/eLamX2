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
package de.elamx.materialdb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MaterialValuesTest {

    /** Kein Werkstoff bricht in Faserrichtung schon bei 0,1 % Dehnung. */
    @Test
    public void strengthsFitTheStiffness() {
        for (ExtendedDefaultMaterial material : MaterialDataBase.getMaterials()) {
            if (material.getRParTen() > 0.0) {
                assertTrue(material.getName(), material.getRParTen() / material.getEpar() > 1e-3);
                assertTrue(material.getName(), material.getRParCom() / material.getEpar() > 1e-3);
            }
        }
    }

    /** AGATE-WP3.3-033051-096 (Tomblin 2001), Tabelle 3.1.1, B-Werte bei Raumtemperatur in ksi. */
    @Test
    public void nct321MatchesItsSource() {
        double ksi = 6.894757;
        for (ExtendedDefaultMaterial material : MaterialDataBase.getMaterials()) {
            if ("NCT 321".equals(material.getMatrixName())) {
                assertEquals(268.06 * ksi, material.getRParTen(), 0.5);
                assertEquals(143.98 * ksi, material.getRParCom(), 0.5);
                assertEquals(5.95 * ksi, material.getRNorTen(), 0.5);
                assertEquals(28.30 * ksi, material.getRNorCom(), 0.5);
                assertEquals(19.76 * ksi, material.getRShear(), 0.5);
                return;
            }
        }
        throw new AssertionError("NCT 321");
    }
}
