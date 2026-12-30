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
package de.elamx.export;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.export.Abaqus.AbaqusExport;
import de.elamx.export.Ansys.AnsysExport;
import de.elamx.export.Ansys.AnsysExportOptions;
import de.elamx.export.Nastran.NastranCardCreator;
import de.elamx.export.Nastran.NastranExport;
import de.elamx.export.lsdyna.LS_Dyna_Mat22_Writer;
import de.elamx.export.lsdyna.LS_Dyna_Mat54_55_Writer;
import de.elamx.export.lsdyna.LS_Dyna_Mat58_Writer;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.Test;

public class ExportTest {

    private static final double[] ANGLES = {0.0, 30.0, 80.0};

    private static Laminat createLaminate(boolean symmetric, boolean middleLayer, boolean invertZ, double offset) {
        Laminat laminate = new Laminat("1", "Laminat", false);
        DefaultMaterial cfk = new DefaultMaterial("2", "CFK", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        DefaultMaterial gfk = new DefaultMaterial("3", "GFK", 45000.0, 12000.0, 0.28, 5000.0, 2.0E-9, false);
        double[] thicknesses = {0.125, 0.25, 0.5};
        for (int ii = 0; ii < ANGLES.length; ii++) {
            laminate.addLayer(new DataLayer("L" + ii, "Lage", ii == 1 ? gfk : cfk, ANGLES[ii], thicknesses[ii]));
        }
        laminate.setSymmetric(symmetric);
        laminate.setWithMiddleLayer(middleLayer);
        laminate.setInvertZ(invertZ);
        laminate.setOffset(offset);
        return laminate;
    }

    private static List<Double> getAngles(boolean symmetric, boolean middleLayer, boolean invertZ) {
        List<Double> angles = new ArrayList<>();
        for (Layer layer : new NastranExport(createLaminate(symmetric, middleLayer, invertZ, 0.0)).getAllLayers()) {
            angles.add(layer.getAngle());
        }
        return angles;
    }

    @Test
    public void invertedLaminatesAreInvertedOnce() {
        assertEquals(List.of(0.0, 30.0, 80.0, 80.0, 30.0, 0.0), getAngles(true, false, true));
        assertEquals(List.of(0.0, 30.0, 80.0, 30.0, 0.0), getAngles(true, true, true));
        assertEquals(List.of(0.0, 30.0, 80.0), getAngles(false, false, true));
        assertEquals(List.of(80.0, 30.0, 0.0), getAngles(false, false, false));
    }

    /** Was ein FE-Programm aus der Datei liest: Lagen {Dicke, Winkel, Werkstoffnummer} von unten nach oben und Höhe der Unterseite. */
    private static void assertSameABD(String name, Laminat laminate, List<double[]> layers, double bottom) {
        double[][] expected = new CLT_Laminate(laminate).getABDMatrix();
        double[][] abd = new double[6][6];
        double[][] constants = {{141000.0, 9340.0, 0.35, 4500.0}, {45000.0, 12000.0, 0.28, 5000.0}};
        double z = bottom;
        for (double[] layer : layers) {
            double[][] q = getStiffness(constants[(int) layer[2] - 1], Math.toRadians(layer[1]));
            double top = z + layer[0];
            for (int ii = 0; ii < 3; ii++) {
                for (int jj = 0; jj < 3; jj++) {
                    abd[ii][jj] += q[ii][jj] * (top - z);
                    abd[ii][jj + 3] += q[ii][jj] * (top * top - z * z) / 2.0;
                    abd[ii + 3][jj] += q[ii][jj] * (top * top - z * z) / 2.0;
                    abd[ii + 3][jj + 3] += q[ii][jj] * (top * top * top - z * z * z) / 3.0;
                }
            }
            z = top;
        }
        for (int ii = 0; ii < 6; ii++) {
            assertArrayEquals(name + ", Zeile " + ii, expected[ii], abd[ii], 1.0);
        }
    }

    private static double[][] getStiffness(double[] constants, double angle) {
        double nue21 = constants[2] * constants[1] / constants[0];
        double factor = 1.0 / (1.0 - constants[2] * nue21);
        double q11 = factor * constants[0], q22 = factor * constants[1], q12 = constants[2] * q22, q66 = constants[3];
        double c = Math.cos(angle), s = Math.sin(angle);
        double[][] q = new double[3][3];
        q[0][0] = q11 * c * c * c * c + 2.0 * (q12 + 2.0 * q66) * c * c * s * s + q22 * s * s * s * s;
        q[1][1] = q11 * s * s * s * s + 2.0 * (q12 + 2.0 * q66) * c * c * s * s + q22 * c * c * c * c;
        q[0][1] = q[1][0] = (q11 + q22 - 4.0 * q66) * c * c * s * s + q12 * (c * c * c * c + s * s * s * s);
        q[2][2] = (q11 + q22 - 2.0 * q12 - 2.0 * q66) * c * c * s * s + q66 * (c * c * c * c + s * s * s * s);
        q[0][2] = q[2][0] = (q11 - q12 - 2.0 * q66) * c * c * c * s + (q12 - q22 + 2.0 * q66) * c * s * s * s;
        q[1][2] = q[2][1] = (q11 - q12 - 2.0 * q66) * c * s * s * s + (q12 - q22 + 2.0 * q66) * c * c * c * s;
        return q;
    }

    private static List<String[]> getFields(String text, String regex) {
        List<String[]> lines = new ArrayList<>();
        for (String line : text.split("\n")) {
            if (line.matches(regex)) {
                lines.add(line.split("\\s*,\\s*"));
            }
        }
        return lines;
    }

    private static double[] toLayer(String thickness, String angle, String material) {
        return new double[]{Double.parseDouble(thickness.trim()), Double.parseDouble(angle.trim()), Double.parseDouble(material.trim().replace("mat", ""))};
    }

    @Test
    public void exportedLaminatesHaveTheSameABDMatrix() {
        for (int ii = 0; ii < 12; ii++) {
            boolean symmetric = ii / 4 > 0;
            Laminat laminate = createLaminate(symmetric, ii / 4 > 1, ii % 2 > 0, ii % 4 > 1 ? 0.3 : 0.0);
            double thickness = laminate.getThickness();

            NastranExport nastran = new NastranExport(laminate);
            nastran.getOptions().setFormatType(NastranCardCreator.LARGE_FORMAT);
            nastran.exportMaterials();
            List<String> fields = new ArrayList<>();
            for (String line : nastran.exportLaminate().split("\n")) {
                for (int column = 8; !line.startsWith("$") && column + 16 <= line.length(); column += 16) {
                    fields.add(line.substring(column, column + 16).trim());
                }
            }
            List<double[]> layers = new ArrayList<>();
            for (int first = 8; first + 2 < fields.size() && !fields.get(first).isEmpty(); first += 4) {
                layers.add(toLayer(fields.get(first + 1), fields.get(first + 2), fields.get(first)));
            }
            assertSameABD("Nastran " + ii, laminate, layers, fields.get(1).isEmpty() ? -thickness / 2.0 : Double.parseDouble(fields.get(1)));

            AbaqusExport abaqus = new AbaqusExport(laminate);
            abaqus.exportMaterials();
            String text = abaqus.exportLaminate();
            layers.clear();
            for (String[] line : getFields(text, "\\d.*")) {
                layers.add(toLayer(line[0], line[3], line[2]));
            }
            Matcher offset = Pattern.compile("COMPOSITE, OFFSET=(.*)").matcher(text);
            assertSameABD("Abaqus " + ii, laminate, layers, (-0.5 - (offset.find() ? Double.parseDouble(offset.group(1)) : 0.0)) * thickness);

            AnsysExport ansys = new AnsysExport(laminate);
            ansys.getOptions().setExportType(AnsysExportOptions.TYPE_SECTION);
            ansys.exportMaterials();
            text = ansys.exportLaminate();
            layers.clear();
            for (String[] line : getFields(text, "SECDATA.*")) {
                layers.add(toLayer(line[1], line[3], line[2]));
            }
            offset = Pattern.compile("SECOFFSET, USER, (.*)").matcher(text);
            assertSameABD("Ansys " + ii, laminate, layers, -thickness / 2.0 - (offset.find() ? Double.parseDouble(offset.group(1)) : 0.0));
            ansys.getOptions().setExportType(AnsysExportOptions.TYPE_REAL);
            text = ansys.exportLaminate();
            layers.clear();
            for (String[] line : getFields(text, "RMODIF.*")) {
                layers.add(toLayer(line[5], line[4], line[3]));
            }
            if (laminate.getOffset() == 0.0) {
                assertSameABD("Ansys R " + ii, laminate, layers, -thickness / 2.0);
            } else {
                assertTrue(text, text.contains("! WARNING"));
            }
        }
    }

    private static Laminat createLaminateWithStrengths() {
        Laminat laminate = new Laminat("1", "Laminat", false);
        DefaultMaterial cfk = new DefaultMaterial("2", "CFK", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        cfk.setRParTen(1900.0);
        cfk.setRParCom(1250.0);
        cfk.setRNorTen(62.0);
        cfk.setRNorCom(210.0);
        cfk.setRShear(95.0);
        cfk.setBetaPar(0.01);
        cfk.setBetaNor(0.5);
        laminate.addLayer(new DataLayer("L", "Lage", cfk, 0.0, 0.125));
        return laminate;
    }

    /** Abaqus Analysis User's Guide 22.2.3: Druckwerte müssen negativ sein. */
    @Test
    public void abaqusExpectsNegativeCompressiveStrengths() {
        AbaqusExport abaqus = new AbaqusExport(createLaminateWithStrengths());
        abaqus.getOptions().setStrength(true);
        String text = abaqus.exportMaterials();
        assertTrue(text, text.contains("*FAIL STRESS\n1900.0, -1250.0, 62.0, -210.0, 95.0\n"));
    }

    /** MP kennt BETX und BETY (coefficient of diffusion expansion); FC erwartet Druckwerte negativ. */
    @Test
    public void ansysKnowsTheLabels() {
        AnsysExport ansys = new AnsysExport(createLaminateWithStrengths());
        ansys.getOptions().setHygrothermal(true);
        ansys.getOptions().setStrength(true);
        String text = ansys.exportMaterials();
        assertTrue(text, text.contains("MP, BETX,1,0.01\n") && text.contains("MP, BETY,1,0.5\n"));
        assertTrue(text, text.contains("XCMP, -1250.0\n") && text.contains("YCMP, -210.0\n"));
        Matcher labels = Pattern.compile("MP, (\\w+),").matcher(text);
        while (labels.find()) {
            assertTrue(labels.group(1), List.of("EX", "EY", "PRXY", "GXY", "GXZ", "GYZ", "BETX", "BETY", "CTEX", "CTEY", "DENS").contains(labels.group(1)));
        }
    }

    @Test
    public void keywordsOfLSDynaHaveNoSpaces() {
        Laminat laminate = createLaminateWithStrengths();
        String text = new LS_Dyna_Mat22_Writer(laminate, 1.0, 1.0, 1.0).exportMaterials();
        assertTrue(text, text.startsWith("*MAT_COMPOSITE_DAMAGE\n"));
        text += new LS_Dyna_Mat54_55_Writer(laminate, 1.0, 1.0, 1.0, "54").exportMaterials() + new LS_Dyna_Mat58_Writer(laminate, 1.0, 1.0, 1.0).exportMaterials();
        for (String line : text.split("\n")) {
            assertTrue(line, !line.startsWith("*") || line.matches("\\*[A-Z_]+"));
        }
    }
}
