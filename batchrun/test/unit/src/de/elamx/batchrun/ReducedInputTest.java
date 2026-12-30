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
package de.elamx.batchrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Input;
import de.elamx.clt.calculation.CalculationModuleData;
import de.elamx.clt.calculation.lastplyfailureui.LastPlyFailureModuleData;
import de.elamx.filesupport.LoadReport;
import de.elamx.filesupport.NewFileCreator;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.ELamXObject;
import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plateui.buckling.BucklingModuleData;
import de.elamx.laminate.Interlaminar;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.reducedinput.ReducedInputHandler;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class ReducedInputTest {

    private static final String FILE = """
            <elamx version="1">
              <materials>
                <material name="M1">
                  <Epar>141000.0</Epar><Enor>9340.0</Enor><nue12>0.35</nue12><G>4500.0</G><rho>1.7E-9</rho>
                  <alphaTPar>1.0E-6</alphaTPar><alphaTNor>3.0E-5</alphaTNor><betaPar>0.01</betaPar><betaNor>0.2</betaNor>
                  <criterion> de.elamx.laminate.addFailureCriteria.FMC </criterion>
                  <thickness>0.125</thickness>
                </material>
              </materials>
              <laminates>
                <laminate name="L1" offset="0.5">
                  <layer name="1"><angle>30</angle><material> M1 </material></layer>
                  <loadcase name="A">
                    <n_x>1</n_x><n_y>2</n_y><n_xy>3</n_xy><m_x>4</m_x><m_y>5</m_y><m_xy>6</m_xy>
                    <deltat>-100</deltat><deltah>0.3</deltah>
                  </loadcase>
                  <calculation name="C"><loadcase>A</loadcase></calculation>
                  <lastplyfailure name="LPF"><loadcase>A</loadcase><degradationFactor>0.1</degradationFactor><epsilon_crit>0.003</epsilon_crit></lastplyfailure>
                </laminate>
              </laminates>
            </elamx>
            """;

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @BeforeClass
    public static void startModules() {
        LayerRepository.startModules();
    }

    @Before
    public void createProject() throws Exception {
        ProjectFileTest.setModified(false);
        NewFileCreator.create();
    }

    @After
    public void leaveUnmodified() throws Exception {
        ProjectFileTest.setModified(false);
    }

    private void load(String xml) throws IOException {
        File file = folder.newFile();
        Files.writeString(file.toPath(), xml);
        ReducedInputHandler.load(file);
    }

    @Test
    public void temperatureAndMoistureReachTheCalculations() throws IOException {
        load(FILE);
        assertEquals(List.of(), LoadReport.drain());
        DefaultMaterial material = eLamXLookup.getDefault().lookup(DefaultMaterial.class);
        assertEquals(1.0E-6, material.getAlphaTPar(), 0.0);
        assertEquals(3.0E-5, material.getAlphaTNor(), 0.0);
        assertEquals(0.01, material.getBetaPar(), 0.0);
        assertEquals(0.2, material.getBetaNor(), 0.0);

        Laminat laminate = eLamXLookup.getDefault().lookup(Laminat.class);
        assertEquals(0.5, laminate.getOffset(), 0.0);
        assertEquals("FMC", laminate.getOriginalLayers().get(0).getCriterion().getClass().getSimpleName());
        CLT_Input calculation = laminate.getLookup().lookup(CalculationModuleData.class).getDataHolder();
        assertEquals(-100.0, calculation.getLoad().getDeltaT(), 0.0);
        LastPlyFailureModuleData failure = laminate.getLookup().lookup(LastPlyFailureModuleData.class);
        assertEquals(6.0, failure.getLastPlyFailureInput().getLoad().getM_xy(), 0.0);
        assertEquals(-100.0, failure.getLastPlyFailureInput().getLoad().getDeltaT(), 0.0);
        assertEquals(0.3, failure.getLastPlyFailureInput().getLoad().getDeltaH(), 0.0);
    }

    @Test
    public void loadCaseKeepsTemperatureAndMoistureConstant() throws IOException {
        for (boolean constant : new boolean[]{false, true}) {
            eLamXLookup.getDefault().lookupAll(Laminat.class).forEach(eLamXLookup.getDefault()::remove);
            load(constant ? FILE.replace("</deltah>", "</deltah><keepHygrothermalConstant>true</keepHygrothermalConstant>") : FILE);
            assertEquals(List.of(), LoadReport.drain());
            Laminat laminate = eLamXLookup.getDefault().lookup(Laminat.class);
            assertEquals(constant, laminate.getLookup().lookup(CalculationModuleData.class).getDataHolder().isKeepHygrothermalConstant());
            assertEquals(constant, laminate.getLookup().lookup(LastPlyFailureModuleData.class).getLastPlyFailureInput().isKeepHygrothermalConstant());
        }
    }

    /** Angaben der Lage gehen vor, sonst gelten die des Werkstoffs. */
    @Test
    public void secondCriterionAndTransverseForces() throws IOException {
        load(FILE.replace("<thickness>", "<criterion2>de.elamx.laminate.failure.Puck</criterion2><criterion2_level>0.6667</criterion2_level><r13>90</r13><thickness>")
                .replace("</layer>", "<criterion_level>0.5</criterion_level><criterion2_level>0.75</criterion2_level></layer><layer name=\"2\"><angle>0</angle><material>M1</material></layer>")
                .replace("<deltat>", "<q_x>7</q_x><q_y>-8</q_y><deltat>"));
        assertEquals(List.of(), LoadReport.drain());
        Laminat laminate = eLamXLookup.getDefault().lookup(Laminat.class);
        double[] levels = {0.5, 1.0};
        double[] secondLevels = {0.75, 0.6667};
        for (int i = 0; i < 2; i++) {
            assertEquals("Puck", laminate.getOriginalLayers().get(i).getSecondCriterion().getClass().getSimpleName());
            assertEquals(levels[i], laminate.getOriginalLayers().get(i).getCriterionLevel(), 0.0);
            assertEquals(secondLevels[i], laminate.getOriginalLayers().get(i).getSecondCriterionLevel(), 0.0);
        }
        CLT_Input input = laminate.getLookup().lookup(CalculationModuleData.class).getDataHolder();
        assertEquals(7.0, input.getQ_x(), 0.0);
        assertEquals(-8.0, input.getQ_y(), 0.0);
        assertEquals(90.0, laminate.getOriginalLayers().get(0).getMaterial().getAdditionalValue(Interlaminar.R13), 0.0);
        assertThrows(IOException.class, () -> load(FILE.replace("</layer>", "<criterion_level>0</criterion_level></layer>")));
    }

    @Test
    public void shapeFunctionsOfBuckling() throws IOException {
        String buckling = "<buckling name=\"B\"><loadcase>A</loadcase><length>500</length><width>400</width><bcx>0</bcx><bcy>1</bcy><n>8</n>%s</buckling></laminate>";
        for (String ansatz : new String[]{"", "<ansatz>beam</ansatz>", "<ansatz> Legendre </ansatz>"}) {
            eLamXLookup.getDefault().lookupAll(Laminat.class).forEach(eLamXLookup.getDefault()::remove);
            load(FILE.replace("</laminate>", String.format(buckling, ansatz)));
            assertEquals(List.of(), LoadReport.drain());
            Collection<? extends BucklingModuleData> data = eLamXLookup.getDefault().lookup(Laminat.class).getLookup().lookupAll(BucklingModuleData.class);
            assertEquals(2, data.size()); // das unsymmetrische Laminat rechnet auch mit D tilde
            for (BucklingModuleData b : data) {
                assertEquals(ansatz.contains("L") ? Ansatz.LEGENDRE : Ansatz.BEAM, b.getBucklingInput().getAnsatz());
            }
        }
        eLamXLookup.getDefault().lookupAll(Laminat.class).forEach(eLamXLookup.getDefault()::remove);
        assertThrows(IOException.class, () -> load(FILE.replace("</laminate>", String.format(buckling, "<ansatz>sinus</ansatz>"))));
    }

    @Test
    public void mistakesNameTheLineAndLeaveTheProjectAlone() {
        String[][] mistakes = {
            {"Criteria.FMC", "Criteria.FCM"}, {"Criteria.FMC", "Criteria"}, {"<material> M1", "<material> M2"},
            {"<angle>30", "<angle>3o"}, {"<angle>30</angle>", ""}, {"<loadcase>A", "<loadcase>B"},
            {"<n_x>1</n_x>", ""}, {"<rho>1.7E-9</rho>", ""}, {"offset=\"0.5\"", "offset=\"x\""}, {"</laminates>", ""},
            {"</deltah>", "</deltah><keepHygrothermalConstant>ja</keepHygrothermalConstant>"}};
        for (String[] mistake : mistakes) {
            String xml = FILE.replace(mistake[0], mistake[1]);
            assertTrue(mistake[0], !xml.equals(FILE));
            String message = assertThrows(mistake[1], IOException.class, () -> load(xml)).getMessage();
            assertTrue(message, message.matches("(Zeile|Line) \\d+: .+"));
            assertEquals(List.of(), new ArrayList<>(eLamXLookup.getDefault().lookupAll(ELamXObject.class)));
        }
    }

    @Test
    public void unknownElementsAreReported() throws IOException {
        load(FILE.replace("<thickness>", "<dicke>1</dicke><thickness>").replace("<laminates>", "<notiz/><laminates>"));
        List<String> report = LoadReport.drain();
        assertEquals(report.toString(), 2, report.size());
        assertTrue(report.get(0), report.get(0).contains("dicke") && report.get(0).contains("7"));
        assertEquals(1, eLamXLookup.getDefault().lookupAll(Laminat.class).size());
    }
}
