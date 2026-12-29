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
import static org.junit.Assert.assertFalse;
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

    /** Positiv definite Steifigkeit, Größenordnungen in MPa und t/mm³, bekannte Herkunft. */
    @Test
    public void valuesArePlausible() {
        for (ExtendedDefaultMaterial m : MaterialDataBase.getMaterials()) {
            String name = m.getProjectName();
            assertTrue(name, m.getEpar() > 1e3 && m.getEpar() < 4e5);
            assertTrue(name, m.getEnor() > 1e3 && m.getEnor() < 1e5);
            assertTrue(name, m.getG() > 500.0 && m.getG() < 5e4);
            assertTrue(name, 1.0 - m.getNue12() * m.getNue12() * m.getEnor() / m.getEpar() > 0.0);
            assertTrue(name, m.getRho() == 0.0 || m.getRho() > 1e-9 && m.getRho() < 3e-9);
            assertTrue(name, Math.abs(m.getAlphaTPar()) < 1e-4 && Math.abs(m.getAlphaTNor()) < 1e-4);
            for (double strength : new double[]{m.getRParTen(), m.getRParCom(), m.getRNorTen(), m.getRNorCom(), m.getRShear()}) {
                assertTrue(name, strength == 0.0 || strength > 10.0 && strength < 5000.0);
            }
            assertFalse(name, m.getSource().isEmpty());
            assertFalse(name, m.getCondition().isEmpty());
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
                assertEquals(ExtendedDefaultMaterial.BASIS_B, material.getBasis());
                return;
            }
        }
        throw new AssertionError("NCT 321");
    }

    /** NCAMP NCP-RP-2009-028 Rev B, Tabelle 3-3, Mittelwerte bei 70 °F trocken in ksi und Msi. */
    @Test
    public void ncampValuesMatchTheReport() {
        double ksi = 6.894757;
        for (ExtendedDefaultMaterial material : MaterialDataBase.getMaterials()) {
            if (material.getSource().startsWith("NCAMP NCP-RP-2009-028 Rev B") && material.getSource().contains("condition RTD")) {
                assertEquals(22.99e3 * ksi, material.getEpar(), 50.0);
                assertEquals(1.30e3 * ksi, material.getEnor(), 1.0);
                assertEquals(0.68e3 * ksi, material.getG(), 1.0);
                assertEquals(362.69 * ksi, material.getRParTen(), 0.5);
                assertEquals(248.94 * ksi, material.getRParCom(), 0.5);
                assertEquals(9.29 * ksi, material.getRNorTen(), 0.05);
                assertEquals(41.44 * ksi, material.getRNorCom(), 0.05);
                assertEquals(13.22 * ksi, material.getRShear(), 0.05);
                assertEquals(ExtendedDefaultMaterial.BASIS_MEAN, material.getBasis());
                return;
            }
        }
        throw new AssertionError("8552/IM7");
    }
}
