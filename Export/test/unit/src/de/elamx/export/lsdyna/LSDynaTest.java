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
package de.elamx.export.lsdyna;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.util.List;
import org.junit.Test;

public class LSDynaTest {

    private static List<LSDynaExport> createExports(double ms, double ls, double ts) {
        Laminat laminate = new Laminat("1", "Laminat", false);
        DefaultMaterial material = new DefaultMaterial("2", "CFK", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        material.setG13(4300.0);
        material.setG23(3100.0);
        material.setRParTen(1500.0);
        material.setRParCom(1000.0);
        material.setRNorTen(50.0);
        material.setRNorCom(240.0);
        material.setRShear(70.0);
        laminate.addLayer(new DataLayer("L1", "Lage", material, 0.0, 0.125));
        laminate.addLayer(new DataLayer("L2", "Lage", material, -45.0, 0.375));
        laminate.setOffset(0.1);
        return List.of(new LS_Dyna_Mat22_Writer(laminate, ms, ls, ts), new LS_Dyna_Mat54_55_Writer(laminate, ms, ls, ts, "54.0"),
                new LS_Dyna_Mat58_Writer(laminate, ms, ls, ts));
    }

    /** Wert unter der Beschriftung; Felder haben zehn Zeichen. */
    private static double getValue(String text, String label) {
        String[] lines = text.split("\n");
        for (int ii = 0; ii < lines.length; ii++) {
            int end = lines[ii].indexOf(" " + label + " ") < 0 && lines[ii].endsWith(" " + label) ? lines[ii].length() : lines[ii].indexOf(" " + label + " ") + label.length() + 1;
            if (lines[ii].startsWith("$") && end > label.length()) {
                return Double.parseDouble(lines[ii + 1].substring(end - 10, end).trim());
            }
        }
        throw new AssertionError(label);
    }

    @Test
    public void shearModuliStandUnderTheirLabels() {
        for (LSDynaExport export : createExports(1.0, 1.0, 1.0)) {
            String text = export.exportMaterials();
            assertEquals(4500.0, getValue(text, "GAB"), 0.0);
            assertEquals(3100.0, getValue(text, "GBC"), 0.0);
            assertEquals(4300.0, getValue(text, "GCA"), 0.0);
        }
    }

    @Test
    public void anglesAndOffsetAreMentioned() {
        LSDynaExport export = createExports(1.0, 1.0, 1.0).get(0);
        export.exportMaterials();
        String text = export.exportLaminate();
        assertTrue(text, text.contains("$ B1 to B2\n$  -45.000     0.000\n"));
        assertTrue(text, text.contains("NLOC = -0.4\n"));
        // unten liegt die dickere Lage 2
        assertTrue(text, text.contains("\n-0.25000007.5000e-01         1\n 0.75000002.5000e-01         1\n"));
    }

    @Test
    public void strengthsAreScaledAsStresses() {
        // aus t, mm, s werden kg, m, s: 1 MPa = 1E6 Pa
        for (LSDynaExport export : createExports(1000.0, 0.001, 1.0)) {
            String text = export.exportMaterials();
            assertEquals(141.0E9, getValue(text, "EA"), 0.0);
            assertEquals(1500.0E6, getValue(text, "XT"), 0.0);
            assertEquals(240.0E6, getValue(text, "YC"), 0.0);
            assertEquals(70.0E6, getValue(text, "SC"), 0.0);
        }
    }

    /** Das Vorzeichen darf die Felder nicht verschieben. */
    @Test
    public void negativePoissonRatioKeepsTheColumns() {
        Laminat laminate = new Laminat("1", "Laminat", false);
        laminate.addLayer(new DataLayer("2", "Lage", new DefaultMaterial("3", "CFK", 100000.0, 50000.0, -0.25, 4500.0, 1.7E-9, false), 0.0, 0.125));
        for (LSDynaExport export : List.of(new LS_Dyna_Mat22_Writer(laminate, 1.0, 1.0, 1.0), new LS_Dyna_Mat54_55_Writer(laminate, 1.0, 1.0, 1.0, "54"),
                new LS_Dyna_Mat58_Writer(laminate, 1.0, 1.0, 1.0))) {
            String text = export.exportMaterials();
            assertEquals(-0.125, getValue(text, "PRBA"), 0.0);
            for (String line : text.split("\n")) {
                assertTrue(line, line.startsWith("$") || line.startsWith("*") || line.length() % 10 == 0);
            }
        }
    }
}
