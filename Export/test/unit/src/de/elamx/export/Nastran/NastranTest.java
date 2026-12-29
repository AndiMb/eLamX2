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
package de.elamx.export.Nastran;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import org.junit.Test;

public class NastranTest {

    @Test
    public void numbersKeepTheirExponent() {
        double[] values = {4.5123456789012345E9, 1.2345678901234E7, 98765.43210987654, 141000.0, 0.35, 0.123456789012345678, 1.7E-9, 1.23456789012345E-9, 0.0};
        for (int digits : new int[]{8, 16}) {
            for (double value : values) {
                for (double signed : new double[]{value, -value}) {
                    String text = FixedFloat.getString(signed, digits);
                    assertEquals(text, digits, text.length());
                    assertEquals(text, signed, Double.parseDouble(text), Math.abs(value) * (digits == 8 ? 0.06 : 1.0E-9));
                }
            }
        }
    }

    private static NastranExport createExport(int format, boolean strength, boolean hygrothermal) {
        Laminat laminate = new Laminat("1", "Laminat", false);
        DefaultMaterial material = new DefaultMaterial("2", "CFK", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        material.setRParTen(1500.0);
        material.setRParCom(1000.0);
        material.setRNorTen(50.0);
        material.setRNorCom(240.0);
        material.setRShear(70.0);
        material.setAlphaTNor(3.0E-5);
        for (int ii = 0; ii < 3; ii++) {
            laminate.addLayer(new DataLayer("L" + ii, "Lage", material, 30.0 * ii, 0.125));
        }
        NastranExport export = new NastranExport(laminate);
        export.getOptions().setFormatType(format);
        export.getOptions().setStrength(strength);
        export.getOptions().setHygrothermal(hygrothermal);
        return export;
    }

    @Test
    public void strengthsDoNotNeedHygrothermalValues() {
        String without = createExport(NastranCardCreator.SMALL_FORMAT, true, false).exportMaterials();
        assertTrue(without, without.endsWith("+                                 1500.0  1000.0    50.0   240.0    70.0\n"));
        String with = createExport(NastranCardCreator.SMALL_FORMAT, true, true).exportMaterials();
        assertTrue(with, with.endsWith("+            0.0  3.0E-5          1500.0  1000.0    50.0   240.0    70.0\n"));
        assertFalse(createExport(NastranCardCreator.SMALL_FORMAT, false, false).exportMaterials().contains("1500.0"));
    }

    @Test
    public void freeFormatSeparatesFieldsWithCommas() {
        NastranExport export = createExport(NastranCardCreator.FREE_FORMAT, true, false);
        assertEquals("MAT8,1,141000.0,9340.0,0.35,4500.0,,,1.7E-9\n+,,,,1500.0,1000.0,50.0,240.0,70.0\n", export.exportMaterials());
        assertTrue(export.exportLaminate().endsWith("\nPCOMP,1\n+,1,0.125,60.0,,1,0.125,30.0\n+,1,0.125,0.0\n"));
    }
}
