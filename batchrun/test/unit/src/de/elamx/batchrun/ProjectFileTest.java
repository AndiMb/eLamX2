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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.calculation.CalculationModuleData;
import de.elamx.clt.calculation.lastplyfailure.LastPlyFailureInput;
import de.elamx.clt.calculation.lastplyfailureui.LastPlyFailureModuleData;
import de.elamx.filesupport.LoadReport;
import de.elamx.filesupport.ProjectOpener;
import de.elamx.filesupport.ProjectXml;
import de.elamx.clt.optimizationui.OptimizationModuleData;
import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.Input;
import de.elamx.clt.plate.MinimalBucklingReserveFactorImpl;
import de.elamx.clt.plate.MinimalDeformationReserveFactorImpl;
import de.elamx.clt.plateui.buckling.BucklingModuleData;
import de.elamx.clt.plateui.deformation.DeformationModuleData;
import de.elamx.clt.plateui.vibration.VibrationModuleData;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import de.elamx.utilities.SecureXml;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.swing.SwingUtilities;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.openide.NotifyDescriptor;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/** Lädt und speichert Projektdateien mit allen Modulen der Anwendung. */
public class ProjectFileTest {

    private static final String EMPTY = "<elamx><laminates/><materials/></elamx>";

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private String all;

    @BeforeClass
    public static void startModules() {
        LayerRepository.startModules();
    }

    @Before
    public void readFile() throws IOException {
        try (InputStream in = ProjectFileTest.class.getResourceAsStream("alle-berechnungsarten.elamx")) {
            all = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @After
    public void leaveUnmodified() throws Exception {
        setModified(false);
    }

    private FileObject write(String xml) throws IOException {
        File project = new File(folder.newFile().getPath() + ".elamx");
        Files.writeString(project.toPath(), xml);
        return FileUtil.toFileObject(FileUtil.normalizeFile(project));
    }

    private FileObject open(String xml) throws Exception {
        LoadReport.drain();
        FileObject file = write(xml);
        ProjectOpener.load(file);
        setModified(false);
        return file;
    }

    static void setModified(boolean modified) throws Exception {
        eLamXLookup.getDefault().setModified(modified);
        waitForSwing();
    }

    /** Die Kennzeichnung als geändert geschieht erst im Swing-Thread. */
    private static void waitForSwing() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
        });
    }

    private static List<String> laminates() {
        List<String> names = new ArrayList<>();
        for (Laminat laminate : eLamXLookup.getDefault().lookupAll(Laminat.class)) {
            names.add(laminate.getName());
        }
        return names;
    }

    private static String store(String base) throws IOException {
        return new String(ProjectXml.store(new ByteArrayInputStream(base.getBytes(StandardCharsets.UTF_8))), StandardCharsets.UTF_8);
    }

    /** Alle Werte mit ihrem Weg; Geschwister mit gleichem Namen sind durchgezählt. */
    private static Map<String, String> values(String xml) throws Exception {
        Map<String, String> values = new TreeMap<>();
        collect(SecureXml.parse(new InputSource(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)))).getDocumentElement(), "", values);
        return values;
    }

    private static void collect(Element element, String path, Map<String, String> values) {
        for (int ii = 0; ii < element.getAttributes().getLength(); ii++) {
            Node attribute = element.getAttributes().item(ii);
            values.put(path + "@" + attribute.getNodeName(), attribute.getNodeValue());
        }
        Map<String, Integer> numbers = new TreeMap<>();
        NodeList children = element.getChildNodes();
        boolean leaf = true;
        for (int ii = 0; ii < children.getLength(); ii++) {
            if (children.item(ii) instanceof Element) {
                leaf = false;
                Element child = (Element) children.item(ii);
                int number = numbers.merge(child.getTagName(), 1, Integer::sum);
                collect(child, path + "/" + child.getTagName() + number, values);
            }
        }
        if (leaf) {
            values.put(path, element.getTextContent().strip());
        }
    }

    private void assertSurvives(String xml) throws Exception {
        open(xml);
        assertEquals(List.of(), LoadReport.drain());
        Map<String, String> before = values(xml);
        Map<String, String> after = values(store(xml));
        for (Map.Entry<String, String> entry : before.entrySet()) {
            assertEquals(entry.getKey(), entry.getValue(), after.get(entry.getKey()));
        }
        // Neu hinzu kommen nur Zusatzkennwerte der Kriterien
        for (String path : after.keySet()) {
            assertTrue(path, before.containsKey(path) || path.matches("/materials1/material\\d+/de\\..*|@version"));
        }

        // Ein zweiter Durchgang und eine neue Datei liefern dasselbe
        String stored = store(xml);
        open(stored);
        assertEquals(stored, store(stored));
        Map<String, String> fresh = values(store(EMPTY));
        // In einer neuen Datei stehen mikromechanische Werkstoffe vorn, die anderen Werte liegen gleich
        for (Map.Entry<String, String> entry : values(stored).entrySet()) {
            if (!entry.getKey().startsWith("/materials1")) {
                assertEquals(entry.getKey(), entry.getValue(), fresh.get(entry.getKey()));
            }
        }
        assertEquals(new TreeMap<>(values(stored)).size(), fresh.size());
    }

    @Test
    public void allKindsOfCalculationsSurvive() throws Exception {
        assertSurvives(all);
    }

    /** Ohne den Schalter bleibt die Datei wie bisher, das prüft {@link #allKindsOfCalculationsSurvive}. */
    @Test
    public void constantTemperatureAndMoistureSurvive() throws Exception {
        String flag = "<keepHygrothermalConstant>true</keepHygrothermalConstant>";
        assertSurvives(all.replaceAll("</deltah>", "$0" + flag)
                .replaceAll("<lastplyfailure [^>]*>", "$0<deltat>-40.0</deltat><deltah>0.25</deltah>" + flag));
        LastPlyFailureInput input = eLamXLookup.getDefault().lookup(Laminat.class).getLookup().lookup(LastPlyFailureModuleData.class).getLastPlyFailureInput();
        assertEquals(-40.0, input.getLoad().getDeltaT(), 0.0);
        assertEquals(0.25, input.getLoad().getDeltaH(), 0.0);
        assertTrue(input.isKeepHygrothermalConstant());

        open(all);
        Laminat laminate = eLamXLookup.getDefault().lookup(Laminat.class);
        assertFalse(laminate.getLookup().lookup(LastPlyFailureModuleData.class).getLastPlyFailureInput().isKeepHygrothermalConstant());
        assertFalse(laminate.getLookup().lookup(CalculationModuleData.class).getDataHolder().isKeepHygrothermalConstant());
    }

    /**
     * Dateien ohne Angabe rechnen wie bisher mit den Balken-Eigenformen und
     * bleiben beim Speichern unverändert, das prüft {@link #allKindsOfCalculationsSurvive}.
     */
    @Test
    public void shapeFunctionsSurvive() throws Exception {
        open(all);
        checkShapeFunctions(Ansatz.BEAM);
        String xml = all.replaceAll("(?s)(<(?:buckling|deformation|vibration) .*?</dmatrixservice>)", "$1<ansatz>LEGENDRE</ansatz>")
                .replaceAll("(?s)(<buckling .*?</ansatz>)", "$1<stiffenerLoad>true</stiffenerLoad>");
        assertSurvives(xml);
        checkShapeFunctions(Ansatz.LEGENDRE);
    }

    private static void checkShapeFunctions(Ansatz expected) {
        int inputs = 0;
        for (Laminat laminate : eLamXLookup.getDefault().lookupAll(Laminat.class)) {
            for (BucklingModuleData data : laminate.getLookup().lookupAll(BucklingModuleData.class)) {
                assertEquals(expected, data.getBucklingInput().getAnsatz());
                assertEquals(expected == Ansatz.LEGENDRE, data.getBucklingInput().isStiffenerLoad());
                inputs++;
            }
            for (DeformationModuleData data : laminate.getLookup().lookupAll(DeformationModuleData.class)) {
                assertEquals(expected, data.getDeformationInput().getAnsatz());
                inputs++;
            }
            for (VibrationModuleData data : laminate.getLookup().lookupAll(VibrationModuleData.class)) {
                assertEquals(expected, data.getVibrationInput().getAnsatz());
                inputs++;
            }
        }
        assertEquals(12, inputs);
    }

    /** Beulen und Verformung als Nebenbedingung einer Optimierung haben dieselben Eingaben wie die Berechnungen am Laminat. */
    @Test
    public void constraintsOfOptimizationsKeepTheirStiffeners() throws Exception {
        String stiffener = all.substring(all.indexOf("<Stiffener "), all.indexOf("</Stiffener>")) + "</Stiffener>";
        assertSurvives(all.replaceAll("(?s)(<minimalReserverFactorCalculator classname=\"de.elamx.clt.plate\\.\\w*\">.*?)(</minimalReserverFactorCalculator>)", "$1" + stiffener + "$2"));
        int constraints = 0;
        for (OptimizationModuleData data : eLamXLookup.getDefault().lookupAll(OptimizationModuleData.class)) {
            for (MinimalReserveFactorCalculator calculator : data.getOptimizationInput().getCalculators()) {
                Input input = calculator instanceof MinimalBucklingReserveFactorImpl buckling ? buckling.getInput()
                        : calculator instanceof MinimalDeformationReserveFactorImpl deformation ? deformation.getInput() : null;
                if (input != null) {
                    assertEquals(1, input.getStiffenerProperties().size());
                    constraints++;
                }
            }
        }
        assertTrue(constraints >= 4);
    }

    /**
     * Prüfklima, Basis und Quelle gehören zur Werkstoffdatenbank. Stehen sie
     * trotzdem in einem Projekt, bleiben sie beim Speichern in der Datei.
     */
    @Test
    public void originOfMaterialsSurvives() throws Exception {
        String origin = "<condition>70 °F, dry</condition><basis>B</basis><source>Bericht 7</source>";
        String xml = all.replaceFirst("(<material [^>]*DefaultMaterial\"[^>]*>)", "$1" + origin);
        open(xml);
        String stored = store(xml);
        for (String part : origin.split("(?<=</\\w{1,12}>)")) {
            assertTrue(part, stored.contains(part));
        }
    }

    @Test
    public void exampleFilesSurvive() throws Exception {
        File[] files = new File(System.getProperty("example.files", "../Example_Files")).listFiles((dir, name) -> name.endsWith(".elamx"));
        assertTrue(files.length > 0);
        for (File file : files) {
            assertSurvives(Files.readString(file.toPath()));
        }
    }

    @Test
    public void manyLaminatesKeepTheirOrder() throws Exception {
        StringBuilder xml = new StringBuilder("<elamx><materials/><laminates>");
        List<String> expected = new ArrayList<>();
        for (int ii = 0; ii < 40; ii++) {
            xml.append("<laminate name=\"L").append(ii).append("\" uuid=\"").append(ii).append("\"/>");
            expected.add("L" + ii);
        }
        open(xml.append("</laminates></elamx>").toString());
        assertEquals(expected, laminates());
    }

    @Test
    public void unknownObjectsAreReported() throws Exception {
        String unknown = all.replace("de.elamx.laminate.addFailureCriteria.TsaiWu</criterion>", "weg.Kriterium</criterion>")
                .replace("optimization.sda.SequentialDecisionApproach", "weg.Optimierer")
                .replace("de.elamx.clt.plate.AdditionalStiffeners.T_StiffenerProperties", "weg.Steife")
                .replace("de.elamx.clt.plate.dmatrix.DtildeDMatrixServiceImpl", "weg.DMatrix")
                .replace("de.elamx.clt.springin.additionalmodels.EnhancedRadfordSpringInModel", "weg.SpringIn")
                .replace("de.elamx.clt.plate.AdditionalCutoutGeometries.EllipticalCutoutGeometry", "weg.Loch")
                .replace("<matrix>55555555", "<matrix>99999999");
        open(unknown);
        String report = String.join("\n", LoadReport.drain());
        for (String part : new String[]{"weg.Kriterium", "weg.Optimierer", "weg.Steife", "weg.DMatrix", "weg.SpringIn", "weg.Loch", "<material> „Mikro“", "<laminate> „Laminat 0“, <layer> „Lage 1 & <x>“"}) {
            assertTrue(part + " fehlt in\n" + report, report.contains(part));
        }
        // Lage 1 jedes Laminats erhält das Kriterium Puck, Lage 2 entfällt mit ihrem Werkstoff
        for (Laminat laminate : eLamXLookup.getDefault().lookupAll(Laminat.class)) {
            assertEquals(2, laminate.getOriginalLayers().size());
        }
    }

    @Test
    public void unreadableFilesLeaveANewProject() throws Exception {
        String[] broken = {"<elamx>", "<html/>", all.replaceFirst("<n_xx>.*?</n_xx>", ""), all.replaceFirst("<bcx>\\d", "<bcx>x"),
            all.replaceFirst("<thickness>.*?</thickness>", "<thickness/>"), all.replace("elamx version=\"1\"", "elamx version=\"2\"")};
        for (String xml : broken) {
            open(all);
            assertThrows(IOException.class, () -> open(xml));
            assertEquals(List.of(), laminates());
            assertEquals(null, FileUtil.toFile(eLamXLookup.getDefault().getFileObject()));
            // Änderungen werden wieder verfolgt
            new Laminat("1", "neu", true);
            waitForSwing();
            assertTrue(eLamXLookup.getDefault().getDataObject().isModified());
            assertEquals(List.of("neu"), laminates());
            setModified(false);
        }
        open(EMPTY.replace("<materials/>", ""));
        assertTrue(store("<elamx/>").contains("<laminates/>"));
    }

    @Test
    public void cancelledClosingKeepsTheProject() throws Exception {
        FileObject file = open(all);
        new Laminat("1", "neu", true);
        waitForSwing();

        FileObject other = write(EMPTY);
        TestDialogs.answer = NotifyDescriptor.CANCEL_OPTION;
        ProjectOpener.load(other);
        assertEquals(file, eLamXLookup.getDefault().getFileObject());
        assertEquals(4, laminates().size());
        assertEquals(all, file.asText("UTF-8"));

        // Auch danach werden Änderungen verfolgt
        setModified(false);
        new Laminat("2", "noch eins", true);
        waitForSwing();
        assertTrue(eLamXLookup.getDefault().getDataObject().isModified());

        TestDialogs.answer = NotifyDescriptor.YES_OPTION;
        ProjectOpener.load(other);
        assertEquals(other, eLamXLookup.getDefault().getFileObject());
        assertTrue(file.asText("UTF-8").contains("noch eins"));
    }

    @Test
    public void failedSavingKeepsTheProject() throws Exception {
        FileObject file = open(all);
        new Laminat("1", "neu", true);
        waitForSwing();
        // Gespeichert wird in die vorhandene Datei hinein, und die ist kein XML mehr
        file.getOutputStream().close();

        TestDialogs.shown.clear();
        TestDialogs.answer = NotifyDescriptor.YES_OPTION;
        ProjectOpener.load(write(EMPTY));
        assertEquals(TestDialogs.shown.toString(), 2, TestDialogs.shown.size());
        assertEquals(file, eLamXLookup.getDefault().getFileObject());
        assertEquals(4, laminates().size());
    }

    /** Ohne Lösung sind die Ergebnisse NaN. In der Datei stören sie andere Programme. */
    @Test
    public void unsolvedCalculationsAreStoredWithoutNaN() throws Exception {
        String xml = all.replaceAll("<nue12>[^<]*<", "<nue12>5.0<");
        open(xml);
        assertFalse(store(xml).contains("NaN"));
    }
}
