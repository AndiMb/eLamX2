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
                    assertEquals(text, signed, parse(text), Math.abs(value) * (digits == 8 ? 1.0E-3 : 1.0E-9));
                }
            }
        }
    }

    /** Nastran liest 1.25-6 als 1.25E-6. Im kurzen Feld bleiben so vier Stellen. */
    @Test
    public void shortFieldsKeepFourDigits() {
        java.util.Random random = new java.util.Random(1);
        for (int digits : new int[]{8, 16}) {
            for (int ii = 0; ii < 100000; ii++) {
                double value = (random.nextBoolean() ? -1.0 : 1.0) * Math.pow(10.0, 30.0 * random.nextDouble() - 15.0);
                String text = FixedFloat.getString(value, digits);
                assertEquals(text, digits, text.length());
                assertEquals(text, value, parse(text), Math.abs(value) * (digits == 8 ? 5.1E-3 : 1.0E-8));
            }
        }
        assertEquals("-1.250-6", FixedFloat.getString(-1.2501E-6, 8));
        assertEquals("4.5123+9", FixedFloat.getString(4.51234567E9, 8));
        assertEquals("-1.25E-6", FixedFloat.getString(-1.25E-6, 8));
    }

    /** Alle Größenordnungen und Vorzeichen, dazu die Nachbarn der Zehnerpotenzen, an denen das Runden eine Stelle mehr braucht. */
    @Test
    public void everyFieldCanBeReadBack() {
        java.util.Random random = new java.util.Random(2);
        for (int digits : new int[]{8, 16}) {
            for (int exponent = -30; exponent <= 30; exponent++) {
                for (int ii = 0; ii < 400; ii++) {
                    double mantissa = switch (ii % 4) {
                        case 0 -> 1.0 + 9.0 * random.nextDouble();
                        case 1 -> 10.0 - Math.pow(10.0, -random.nextInt(16));
                        case 2 -> 1.0 + Math.pow(10.0, -random.nextInt(16));
                        default -> Math.round(1.0E1 * (1.0 + 9.0 * random.nextDouble())) / 1.0E1;
                    };
                    double value = (random.nextBoolean() ? -1.0 : 1.0) * mantissa * Math.pow(10.0, exponent);
                    String text = FixedFloat.getString(value, digits);
                    assertEquals(value + ": " + text, digits, text.length());
                    // Rechtsbündig, ohne Leerzeichen in der Zahl und mit Punkt: Sonst liest Nastran etwas anderes
                    assertTrue(value + ": " + text, text.strip().matches("-?\\d*\\.\\d*(E?[+-]?\\d+)?") && !text.endsWith(" "));
                    double tolerance = digits == 8 ? 5.1E-3 : 5.1E-9;
                    if (Math.abs(value) >= 1.0 && Math.abs(value) < Math.min(1.0E7, Math.pow(10.0, digits - 2))) {
                        // Ohne Exponent zählt jede Stelle des Feldes
                        tolerance = 0.501 * Math.pow(10.0, exponent + (value < 0.0 ? 3 : 2) - digits) / Math.abs(value);
                    }
                    assertEquals(value + ": " + text, value, parse(text), Math.abs(value) * tolerance + 1.0E-14 * Math.abs(value));
                }
            }
            for (double zero : new double[]{0.0, -0.0}) {
                assertEquals(0.0, Math.abs(parse(FixedFloat.getString(zero, digits))), 0.0);
            }
        }
        assertEquals(" -1.00-9", FixedFloat.getString(-9.996E-10, 8));
        assertEquals("1.000000", FixedFloat.getString(0.99999999, 8));
        assertEquals("10.00000", FixedFloat.getString(9.99999999, 8));
    }

    private static double parse(String text) {
        return Double.parseDouble(text.trim().replaceFirst("(?<=[0-9.])([+-])", "E$1"));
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
