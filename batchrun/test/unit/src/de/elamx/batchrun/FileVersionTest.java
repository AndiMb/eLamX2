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

import de.elamx.clt.cutout.NotchQuantity;
import de.elamx.filesupport.LoadReport;
import de.elamx.filesupport.LoadSaveHook;
import de.elamx.filesupport.LoadSaveLaminateHook;
import de.elamx.filesupport.ProjectOpener;
import de.elamx.filesupport.ProjectXml;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.laminate.optimization.ConstraintDefinitionService;
import de.elamx.utilities.SecureXml;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import javax.swing.event.ChangeListener;
import org.junit.After;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.netbeans.api.actions.Savable;
import org.openide.awt.StatusDisplayer;
import org.openide.filesystems.FileUtil;
import org.openide.util.Lookup;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;

/**
 * Dateien mit Eingaben, die eLamX² bis 3.3 falsch auswertet oder beim Speichern löscht, haben die Version 2, alle anderen die
 * Version 1. Wer etwas Neues speichert, muss hier entscheiden, was davon gilt.
 */
public class FileVersionTest {

    private static final String TUBE_CONSTRAINT = "de.elamx.clt.pressurevessel.optimization.TubeReserveFactorImplementation";

    /** Neu seit 3.4.0, aber ohne Einfluss auf die Rechnungen von 3.3 und dort beim Speichern erhalten */
    private static final Set<String> HARMLESS = Set.of("elamx/coupontests", "material/@source", "material/@basis",
            "material/de.elamx.laminate.Interlaminar.r13", "material/de.elamx.laminate.Interlaminar.r23", "material/de.elamx.laminate.Interlaminar.r33t");

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private String old;

    @BeforeClass
    public static void startModules() {
        LayerRepository.startModules();
    }

    @Before
    public void readFile() throws IOException {
        try (InputStream in = FileVersionTest.class.getResourceAsStream("alle-berechnungsarten.elamx")) {
            old = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @After
    public void leaveUnmodified() throws Exception {
        ProjectFileTest.setModified(false);
    }

    /** Je neuem Element ein Projekt, das nur dieses zusätzlich enthält */
    private Map<String, String> newInputs() {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("layer/criterion_level", before("</layer>", "<criterion_level>1.5</criterion_level>"));
        files.put("layer/criterion2", before("</layer>", "<criterion2 level=\"1.0\">de.elamx.laminate.failure.Puck</criterion2>"));
        files.put("calculation/q_x", before("</calculation>", "<q_x>40.0</q_x>"));
        files.put("calculation/q_y", before("</calculation>", "<q_y>-40.0</q_y>"));
        files.put("springIn/opening_moment", before("</springIn>", "<opening_moment>10.0</opening_moment>"));
        files.put("cutout/notch_method", before("</cutout>", "<notch_method>asc</notch_method>"));
        for (NotchQuantity quantity : NotchQuantity.values()) {
            files.put("cutout/" + quantity.getTag(), before("</cutout>", "<" + quantity.getTag() + ">500.0</" + quantity.getTag() + ">"));
        }
        String tube = "<tube_pressure>1.0</tube_pressure><tube_radius>100.0</tube_radius><tube_radiustype>0</tube_radiustype>"
                + "<axial_force>1000.0</axial_force><end_caps>true</end_caps>";
        files.put("laminate/tube", before("</laminate>", "<tube name=\"R\">" + tube + "</tube>"));
        files.put("laminate/boltedjoint", before("</laminate>", "<boltedjoint name=\"B\"/>"));
        files.put("laminate/bondedjoint", before("</laminate>", "<bondedjoint name=\"K\"/>"));
        files.put("laminate/profile", before("</laminate>", "<profile name=\"P\"/>"));
        files.put(TUBE_CONSTRAINT, before("</optimization>",
                "<minimalReserverFactorCalculator classname=\"" + TUBE_CONSTRAINT + "\">" + tube + "</minimalReserverFactorCalculator>"));
        return files;
    }

    private String before(String tag, String inserted) {
        int position = old.indexOf(tag);
        return old.substring(0, position) + inserted + old.substring(position);
    }

    /** Öffnet das Projekt und speichert es wieder. */
    private String save(String xml) throws Exception {
        LoadReport.drain();
        File project = new File(folder.newFile().getPath() + ".elamx");
        Files.writeString(project.toPath(), xml);
        ProjectOpener.load(FileUtil.toFileObject(FileUtil.normalizeFile(project)));
        ProjectFileTest.setModified(false);
        assertEquals(List.of(), LoadReport.drain());
        return new String(ProjectXml.store(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8))), StandardCharsets.UTF_8);
    }

    private static Element root(String xml) throws Exception {
        return SecureXml.parse(new InputSource(new ByteArrayInputStream(xml.getBytes(StandardCharsets.UTF_8)))).getDocumentElement();
    }

    private static String version(String xml) throws Exception {
        return root(xml).getAttribute("version");
    }

    @Test
    public void everyNewInputRaisesTheVersion() throws Exception {
        for (Map.Entry<String, String> file : newInputs().entrySet()) {
            String saved = save(file.getValue());
            assertEquals(file.getKey(), "2", version(saved));
            assertEquals(file.getKey(), saved, save(saved));
        }
    }

    @Test
    public void projectsWithoutNewInputsStayReadableEverywhere() throws Exception {
        assertEquals("1", version(save(old)));
        // Ohne die neuen Eingaben gilt wieder die alte Version
        assertEquals("1", version(save(old.replace("version=\"1\"", "version=\"2\""))));
        // Vorgaben und leere Eingaben
        for (String[] unused : new String[][]{{"</layer>", "<criterion_level>1.0</criterion_level>"}, {"</calculation>", "<q_x>0.0</q_x><q_y>0.0</q_y>"},
            {"</springIn>", "<opening_moment>0.0</opening_moment>"}, {"</cutout>", "<notch_method>psc</notch_method><notch_strength0/>"}}) {
            assertEquals(unused[1], "1", version(save(before(unused[0], unused[1]))));
        }
        // 3.3 rechnet damit nichts und behält es
        String harmless = before("</elamx>", "<coupontests><coupontest name=\"V\" unit=\"MPa\" modifiedcv=\"false\"><values>1 2 3</values></coupontest></coupontests>")
                .replaceFirst("</RShear>", "$0<de.elamx.laminate.Interlaminar.r13>80.0</de.elamx.laminate.Interlaminar.r13>");
        assertEquals("1", version(save(harmless)));
    }

    @Test
    public void exampleFilesHaveTheRightVersion() throws Exception {
        for (File file : examples()) {
            String xml = Files.readString(file.toPath());
            assertEquals(file.getName(), version(save(xml)), version(xml));
        }
    }

    private static File[] examples() {
        return new File(System.getProperty("example.files")).listFiles((dir, name) -> name.endsWith(".elamx"));
    }

    /** Vergleicht mit den Dateien ohne neue Eingaben. Was dort fehlt, muss die Version erhöhen oder ausdrücklich unbedenklich sein. */
    @Test
    public void noNewElementIsForgotten() throws Exception {
        Map<String, String> newInputs = newInputs();
        // Schreibt schon 3.3.0, aber nur auf Wunsch
        Set<String> known = new TreeSet<>(Set.of("calculation/keepHygrothermalConstant"));
        collect(root(save(old)), known, null);
        for (String name : new String[]{"batchexample1", "sandwichexample1"}) {
            collect(root(save(Files.readString(new File(System.getProperty("example.files"), name + ".elamx").toPath()))), known, null);
        }
        Set<String> added = new TreeSet<>();
        for (File file : examples()) {
            collect(root(save(Files.readString(file.toPath()))), added, known);
        }
        for (String xml : newInputs.values()) {
            collect(root(save(xml)), added, known);
        }
        added.removeAll(HARMLESS);
        assertEquals(new TreeSet<>(newInputs.keySet()), added);
    }

    /** @param known bekannte Elemente; unterhalb eines unbekannten wird nicht weitergesucht. {@code null} sammelt alle. */
    private static void collect(Element element, Set<String> found, Set<String> known) {
        for (int ii = 0; ii < element.getAttributes().getLength(); ii++) {
            String path = getName(element) + "/@" + element.getAttributes().item(ii).getNodeName();
            if (known == null || !known.contains(path)) {
                found.add(path);
            }
        }
        for (Node node = element.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element child) {
                // Restriktionen unterscheiden sich nur in der Klasse
                String path = child.hasAttribute("classname") ? child.getAttribute("classname") : getName(element) + "/" + child.getTagName();
                boolean isNew = known != null && !known.contains(path);
                if (known == null || isNew) {
                    found.add(path);
                }
                if (!isNew) {
                    collect(child, found, known);
                }
            }
        }
    }

    private static String getName(Element element) {
        return element.hasAttribute("classname") ? element.getAttribute("classname") : element.getTagName();
    }

    /** Speichert ein weiteres Modul in die Datei oder kommt eine Restriktion hinzu, ist über die Version zu entscheiden. */
    @Test
    public void newModulesMustDecideAboutTheVersion() {
        assertEquals(Set.of("DefaultMaterialLoadSaveImpl", "LaminateLoadSaveImpl", "MicroMechanicLoadSaveImpl", "OptimizationLoadSaveHookImpl",
                "SandwichLoadSaveHook", "CouponLoadSaveHook", "MaterialOrigin"), names(LoadSaveHook.class));
        assertEquals(Set.of("calculation", "lastplyfailureui", "cutoutui", "pressurevesselui", "springinui", "buckling", "deformation", "vibration",
                "jointsui", "profileui"), Lookup.getDefault().lookupAll(LoadSaveLaminateHook.class).stream()
                        .map(hook -> hook.getClass().getPackageName().replaceAll(".*\\.", "")).collect(Collectors.toSet()));
        assertEquals(Set.of("de.elamx.clt.reservefactor.MinimalReserveFactorImplementation", "de.elamx.clt.plate.MinimalBucklingReserveFactorImpl",
                "de.elamx.clt.plate.MinimalDeformationReserveFactorImpl", "de.elamx.clt.pressurevessel.optimization.MinimalReserveFactorImplementation",
                TUBE_CONSTRAINT), Lookup.getDefault().lookupAll(ConstraintDefinitionService.class).stream()
                        .map(ConstraintDefinitionService::getMRFCClassName).collect(Collectors.toSet()));
    }

    private static Set<String> names(Class<?> service) {
        return Lookup.getDefault().lookupAll(service).stream().map(hook -> hook.getClass().getSimpleName()).collect(Collectors.toSet());
    }

    @Test
    public void newerFilesAreRejectedAsAWhole() throws Exception {
        File file = folder.newFile("neuer.elamx");
        String xml = old.replace("version=\"1\"", "version=\"3\"");
        Files.writeString(file.toPath(), xml);
        IOException error = assertThrows(IOException.class, () -> ProjectOpener.load(FileUtil.toFileObject(FileUtil.normalizeFile(file))));
        assertTrue(error.getMessage(), error.getMessage().contains("newer version") || error.getMessage().contains("neueren Version"));
        assertEquals(0, eLamXLookup.getDefault().lookupAll(Laminat.class).size());
        assertEquals(xml, Files.readString(file.toPath()));
    }

    /** Ohne Programmfenster erscheint der Hinweis in der Statuszeile. */
    @Test
    public void savingTellsOnceThatOlderVersionsCannotOpenTheFile() throws Exception {
        File file = folder.newFile("projekt.elamx");
        Files.writeString(file.toPath(), newInputs().get("calculation/q_x"));
        ProjectOpener.load(FileUtil.toFileObject(FileUtil.normalizeFile(file)));
        assertTrue(savingTells());
        assertEquals("2", version(Files.readString(file.toPath())));
        assertFalse(savingTells());
    }

    private static boolean savingTells() throws Exception {
        List<String> texts = new ArrayList<>();
        ChangeListener listener = e -> texts.add(StatusDisplayer.getDefault().getStatusText());
        ProjectFileTest.setModified(true);
        StatusDisplayer.getDefault().addChangeListener(listener);
        try {
            eLamXLookup.getDefault().getDataObject().getLookup().lookup(Savable.class).save();
            ProjectFileTest.waitForSwing();
        } finally {
            StatusDisplayer.getDefault().removeChangeListener(listener);
        }
        return texts.stream().anyMatch(text -> text.contains("3.3"));
    }
}
