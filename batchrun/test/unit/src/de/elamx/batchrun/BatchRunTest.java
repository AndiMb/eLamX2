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
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.calculation.lastplyfailure.LastPlyFailureInput;
import de.elamx.clt.calculation.lastplyfailureui.LastPlyFailureModuleData;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.sandwich.SandwichCalculator;
import java.awt.EventQueue;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.event.ChangeListener;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.netbeans.api.sendopts.CommandException;
import org.netbeans.api.sendopts.CommandLine;
import org.openide.loaders.DataObject;

public class BatchRunTest {

    private static final File EXAMPLES = new File(System.getProperty("example.files"));

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private final ByteArrayOutputStream errors = new ByteArrayOutputStream();

    @BeforeClass
    public static void startModules() {
        LayerRepository.startModules();
    }

    @Before
    public void resetExits() {
        TestLifecycle.exits = 0;
        TestLifecycle.modified = false;
        TestLifecycle.exited = new CountDownLatch(1);
    }

    private void run(String... arguments) throws CommandException {
        CommandLine.getDefault().process(arguments, InputStream.nullInputStream(), new ByteArrayOutputStream(), errors, folder.getRoot());
    }

    private String runExample(String name, String... options) throws Exception {
        String[] arguments = new String[options.length + 2];
        arguments[0] = "-i" + new File(EXAMPLES, name).getAbsolutePath();
        arguments[1] = "-oaus.txt"; // gilt ab dem Ordner des Aufrufs
        System.arraycopy(options, 0, arguments, 2, options.length);
        run(arguments);
        assertEquals(1, TestLifecycle.exits);
        return Files.readString(folder.getRoot().toPath().resolve("aus.txt"), StandardCharsets.UTF_8);
    }

    private static int count(String text, String part) {
        return text.split(Pattern.quote(part), -1).length - 1;
    }

    @Test
    public void outputNamesVersionAndBothDirections() throws Exception {
        String text = runExample("batchexample1.elamx");
        String version = text.lines().filter(line -> line.startsWith("Version: ")).findFirst().orElseThrow();
        assertFalse(version, version.contains("{"));
        Matcher matcher = Pattern.compile("Boundary conditions:\\R  x +: \\S+\\R  (\\w) +: ").matcher(text);
        assertTrue(matcher.find());
        assertEquals("y", matcher.group(1));
    }

    @Test
    public void writesTextAndHdf5() throws Exception {
        String text = runExample("batchexample1.elamx", "-haus.h5");
        assertEquals(2, count(text, "LAMINATE INFORMATION"));
        assertEquals(2, count(text, "LAST PLY FAILURE"));
        byte[] hdf5 = Files.readAllBytes(folder.getRoot().toPath().resolve("aus.h5"));
        assertEquals("\u0089HDF\r\n", new String(hdf5, 0, 6, StandardCharsets.ISO_8859_1));
        assertEquals("", errors.toString());
    }

    /** Nur Legendre-Polynome und mittragende Steifen stehen in der Ausgabe, alte Dateien behalten ihren Text. */
    @Test
    public void namesTheShapeFunctionsOfBuckling() throws Exception {
        String xml = Files.readString(new File(EXAMPLES, "batchexample1.elamx").toPath());
        int plates = count(xml, "<buckling ");
        assertTrue(plates > 0);
        for (String ansatz : new String[]{"", "<ansatz>LEGENDRE</ansatz>"}) {
            File input = folder.newFile("eingabe" + ansatz.length() + ".elamx");
            Files.writeString(input.toPath(), xml.replaceAll("(?s)(<buckling .*?</n>)", "$1" + ansatz));
            run("-i" + input, "-oaus.txt", "-haus.h5");
            String text = Files.readString(folder.getRoot().toPath().resolve("aus.txt"), StandardCharsets.UTF_8);
            assertEquals(plates, count(text, "critical load\n") + count(text, "critical load\r\n"));
            assertEquals(ansatz.isEmpty() ? 0 : plates, count(text, "Shape functions: Legendre polynomials"));
            String hdf5 = Files.readString(folder.getRoot().toPath().resolve("aus.h5"), StandardCharsets.ISO_8859_1);
            assertEquals(!ansatz.isEmpty(), hdf5.contains("shape functions"));
        }
    }

    /** Sinkt die Beullast mit doppelt so vielen Termen um mehr als 5 %, steht eine Warnung in beiden Ausgaben, sonst nicht. */
    @Test
    public void warnsAboutTooFewTerms() throws Exception {
        String xml = Files.readString(new File(EXAMPLES, "batchexample1.elamx").toPath());
        int plates = count(xml, "<buckling ");
        for (int terms : new int[]{4, 20}) {
            File input = folder.newFile("eingabe" + terms + ".elamx");
            String plate = "<n_x>0</n_x><n_y>0</n_y><n_xy>1</n_xy><length>600</length><width>200</width><bcx>0</bcx><bcy>0</bcy><m>" + terms + "</m><n>" + terms + "</n><ansatz>LEGENDRE</ansatz>";
            Files.writeString(input.toPath(), xml.replaceAll("(?s)(<buckling [^>]*>).*?</n>(.*?</buckling>)", "$1" + plate + "$2"));
            run("-i" + input, "-oaus.txt", "-haus.h5");
            String text = Files.readString(folder.getRoot().toPath().resolve("aus.txt"), StandardCharsets.UTF_8);
            String hdf5 = Files.readString(folder.getRoot().toPath().resolve("aus.h5"), StandardCharsets.ISO_8859_1);
            assertEquals(terms == 4 ? plates : 0, count(text, "WARNING: Too few terms, the critical load is not reliable. The true value is at least "));
            assertEquals(terms == 4, hdf5.contains("Too few terms"));
        }
    }

    /** Balken-Eigenformen sind bei [45] mit 10 Termen 13 % zu hoch, die Warnung nennt den Ausweg. */
    @Test
    public void warnsAboutBeamFunctions() throws Exception {
        String xml = Files.readString(new File(EXAMPLES, "batchexample1.elamx").toPath()).replaceAll("<angle>[^<]*<", "<angle>45.0<");
        File input = folder.newFile("eingabe.elamx");
        String plate = "<n_x>-1</n_x><n_y>0</n_y><n_xy>0</n_xy><length>500</length><width>500</width><bcx>0</bcx><bcy>0</bcy><m>10</m><n>10</n>";
        Files.writeString(input.toPath(), xml.replaceAll("(?s)(<buckling [^>]*>).*?</n>(.*?</buckling>)", "$1" + plate + "$2"));
        run("-i" + input, "-oaus.txt", "-haus.h5");
        String text = Files.readString(folder.getRoot().toPath().resolve("aus.txt"), StandardCharsets.UTF_8);
        assertEquals(count(xml, "<buckling "), count(text, "WARNING: Beam mode shapes are too inaccurate here"));
        assertEquals(count(xml, "<buckling "), count(text, "20 x 20 terms (Legendre polynomials): critical load "));
        assertTrue(Files.readString(folder.getRoot().toPath().resolve("aus.h5"), StandardCharsets.ISO_8859_1).contains("Use Legendre polynomials"));
    }

    /** Sandwiches gehören zu keinem Laminat und folgen am Ende. */
    @Test
    public void calculatesSandwiches() throws Exception {
        assumeTrue("Rust-Kern nicht gebaut", SandwichCalculator.isAvailable() || System.getenv("CI") != null);
        String text = runExample("sandwichexample1.elamx", "-haus.h5");
        assertEquals(1, count(text, "LAMINATE INFORMATION"));
        assertEquals(5, count(text, "  buckling factor "));
        assertEquals(2, count(text, "  deflection "));
        assertEquals(2, count(text, "  face_top "));
        String hdf5 = Files.readString(folder.getRoot().toPath().resolve("aus.h5"), StandardCharsets.ISO_8859_1);
        assertTrue(hdf5.contains("Four-point bending"));
        assertTrue(hdf5.contains("core_shear"));
    }

    /** Je Beispiel zwei Berechnungen, mit allen Zwischengrößen */
    @Test
    public void calculatesJointsProfilesAndNotches() throws Exception {
        String[][] examples = {
            {"notchexample1.elamx", "NOTCHED STRENGTH", "notch.sigma_n", "notched strength"},
            {"boltedjointexample1.elamx", "BOLTED JOINT", "bolt.flexibility", "bolted joint"},
            {"bondedjointexample1.elamx", "BONDED JOINT", "bond.tau_max", "bonded joint"},
            {"profileexample1.elamx", "PROFILE", "profile.p_column", "profile"},
            {"couponexample1.elamx", "TEST DATA EVALUATION", "coupon.b_basis", "coupon tests"},
            {"tubeexample1.elamx", "TUBE", "tube.twist", "tube"},
            {"strengthexample1.elamx", "CORNER UNFOLDING", "corner.e_theta", "corner unfolding"}};
        for (String[] example : examples) {
            resetExits();
            String text = runExample(example[0], "-haus.h5");
            assertEquals(example[0], 2, count(text, "*" + example[1] + "*"));
            assertEquals(example[0], 2, count(text, "  " + example[2] + " ["));
            String hdf5 = Files.readString(folder.getRoot().toPath().resolve("aus.h5"), StandardCharsets.ISO_8859_1);
            assertTrue(example[0], hdf5.contains(example[2]) && hdf5.contains(example[3]));
            assertEquals("", errors.toString());
        }
    }

    @Test
    public void strengthWithTwoCriteriaAndTransverseForce() throws Exception {
        String text = runExample("strengthexample1.elamx", "-haus.h5");
        assertEquals(3, count(text, "*STRENGTH*"));
        assertEquals(1, count(text, "*INTERLAMINAR SHEAR*"));
        assertEquals(1, count(text, "  ilss.tau_xz ["));
        String hdf5 = Files.readString(folder.getRoot().toPath().resolve("aus.h5"), StandardCharsets.ISO_8859_1);
        assertTrue(hdf5.contains("strength.rf_min") && hdf5.contains("ilss.rf"));
        assertEquals("", errors.toString());
    }

    /** Ohne die neuen Eingaben erscheint nichts davon. */
    @Test
    public void ordinaryProjectsHaveNoExtendedOutput() throws Exception {
        String text = runExample("batchexample1.elamx");
        for (String part : new String[]{"*STRENGTH*", "INTERLAMINAR", "UNFOLDING", "Crit. 2", "R13"}) {
            assertEquals(part, 0, count(text, part));
        }
    }

    /**
     * Mit einem als geändert gekennzeichneten Projekt fragt eLamX beim Beenden
     * nach und bleibt im Batchlauf für immer stehen. Der Swing-Thread ist hier
     * so langsam, dass er die Kennzeichnung erst nach dem Beenden löschen würde.
     */
    @Test
    public void exitsWithUnmodifiedProject() throws Exception {
        AtomicBoolean wasModified = new AtomicBoolean();
        ChangeListener slow = e -> {
            if (EventQueue.isDispatchThread() && DataObject.getRegistry().getModified().length > 0) {
                wasModified.set(true);
                try {
                    TestLifecycle.exited.await(3, TimeUnit.SECONDS);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        };
        DataObject.getRegistry().addChangeListener(slow);
        try {
            runExample("batchexample1.elamx");
        } finally {
            DataObject.getRegistry().removeChangeListener(slow);
        }
        assertTrue(wasModified.get());
        assertFalse(TestLifecycle.modified);
    }

    @Test
    public void lastPlyFailureShowsAllIterations() throws Exception {
        String text = runExample("batchexample1.elamx", "-haus.h5");
        String hdf5 = Files.readString(folder.getRoot().toPath().resolve("aus.h5"), StandardCharsets.ISO_8859_1);
        int iterations = 0;
        for (Laminat laminate : eLamXLookup.getDefault().lookupAll(Laminat.class)) {
            for (LastPlyFailureModuleData data : laminate.getLookup().lookupAll(LastPlyFailureModuleData.class)) {
                LastPlyFailureInput input = data.getLastPlyFailureInput();
                iterations += CLT_Calculator.determineValuesLastPlyFailure(new CLT_Laminate(laminate), input.getLoad(), input.getStrain(), input.isUseStrains(),
                        input.getDegradationFactor(), input.getEpsilon_crit(), input.getJ_a(), input.isDegradeAllOnFibreFailure()).getLayerResult().length;
            }
        }
        assertEquals(iterations, count(text, "*Iteration "));
        assertEquals(iterations, count(hdf5, "iteration result"));
    }

    @Test
    public void namesReserveFactorsOfTheMechanicalLoads() throws Exception {
        String note = "RF applies to the mechanical loads only";
        String xml = Files.readString(new File(EXAMPLES, "batchexample1.elamx").toPath())
                .replaceAll("<deltat>.*?</deltat>", "<deltat>-20.0</deltat>")
                .replaceAll("<lastplyfailure [^>]*>", "$0<deltat>-20.0</deltat>");
        String[] texts = new String[2];
        for (int ii = 0; ii < 2; ii++) {
            File input = folder.newFile("eingabe" + ii + ".elamx");
            Files.writeString(input.toPath(), ii == 0 ? xml : xml.replaceAll("</deltat>", "$0<keepHygrothermalConstant>true</keepHygrothermalConstant>"));
            run("-i" + input, "-oaus.txt", "-haus.h5");
            texts[ii] = Files.readString(folder.getRoot().toPath().resolve("aus.txt"), StandardCharsets.UTF_8);
        }
        assertEquals(0, count(texts[0], note));
        int calculations = count(xml, "<calculation ");
        assertTrue(calculations > 0);
        assertEquals(calculations + 2, count(texts[1], note));
        String hdf5 = Files.readString(folder.getRoot().toPath().resolve("aus.h5"), StandardCharsets.ISO_8859_1);
        // Die Eingabedatei steht als Text mit darin, je Berechnung mit zwei Tags
        assertEquals(3 * (calculations + 2), count(hdf5, "keepHygrothermalConstant"));
        // Die Spannungen bleiben, die Reservefaktoren ändern sich
        String[] rows = new String[2];
        for (int ii = 0; ii < 2; ii++) {
            rows[ii] = texts[ii].lines().filter(line -> line.contains(" upper ")).findFirst().orElseThrow();
        }
        int rf = rows[0].lastIndexOf(' ');
        assertEquals(rows[0].substring(0, rf), rows[1].substring(0, rf));
        assertNotEquals(rows[0], rows[1]);
    }

    @Test
    public void slashesInNamesOpenNoGroups() throws Exception {
        String xml = Files.readString(new File(EXAMPLES, "batchexample1.elamx").toPath());
        File input = folder.newFile("eingabe.elamx");
        Files.writeString(input.toPath(), xml.replace("name=\"Neues Laminat\"", "name=\"[0/90]\""));
        run("-i" + input, "-oaus.txt", "-haus.h5");
        String hdf5 = Files.readString(folder.getRoot().toPath().resolve("aus.h5"), StandardCharsets.ISO_8859_1);
        assertTrue(hdf5.contains("[0_90]"));
    }

    @Test
    public void namesTheLayersFromTheTop() throws Exception {
        String xml = new String(BatchRunTest.class.getResourceAsStream("alle-berechnungsarten.elamx").readAllBytes(), StandardCharsets.UTF_8);
        File input = folder.newFile("eingabe.elamx");
        // Laminat 1 ist umgekehrt und erst symmetrisch, dann nicht
        Files.writeString(input.toPath(), xml);
        assertEquals("0 1 2 ---mid-plane---", readLayup(input));
        input = folder.newFile("eingabe2.elamx");
        Files.writeString(input.toPath(), xml.replace("symmetric=\"true\"", "symmetric=\"false\""));
        assertEquals("2 1 0 ---bottom---", readLayup(input));
    }

    private String readLayup(File input) throws Exception {
        run("-i" + input, "-oaus.txt", "-haus.h5");
        String text = Files.readString(folder.getRoot().toPath().resolve("aus.txt"));
        text = text.substring(text.indexOf("*Laminat 1*"));
        text = text.substring(text.indexOf("---top---"), text.indexOf("Material data"));
        StringBuilder layup = new StringBuilder();
        Matcher matcher = Pattern.compile("Lage (\\d)|---[mb].*---").matcher(text);
        while (matcher.find()) {
            layup.append(matcher.group(1) == null ? matcher.group() : matcher.group(1) + " ");
        }
        return layup.toString();
    }

    @Test
    public void readsReducedInput() throws Exception {
        String text = runExample("reducedInputExample1.elamxb", "-b");
        assertEquals(3, count(text, "LAMINATE INFORMATION"));
        assertEquals(3, count(text, "LAST PLY FAILURE"));
    }

    @Test
    public void outputTypeIsANameOrANumber() throws Exception {
        String standard = runExample("batchexample1.elamx", "-t0");
        for (String type : new String[]{"-t1", "-t99", "-tshort"}) {
            resetExits();
            String text = runExample("batchexample1.elamx", type);
            assertTrue(type, text.startsWith("Header"));
            assertEquals(type, 2, count(text, "LAST PLY FAILURE")); // hat nur die eine Ausgabeart
        }
        for (String type : new String[]{"-t-1", "-tStandard"}) {
            resetExits();
            assertEquals(type, count(standard, "\n"), count(runExample("batchexample1.elamx", type), "\n"));
        }
    }

    @Test
    public void mistakesEndWithAnExitCode() throws IOException {
        String input = "-i" + new File(EXAMPLES, "batchexample1.elamx").getAbsolutePath();
        folder.newFile("kaputt.elamx");
        String[][] calls = {{input, "-tabc"}, {input, "-o"}, {input, "-ofehlt/aus.txt"}, {input, "-hfehlt/aus.h5"},
            {"-ifehlt.elamx"}, {"-ikaputt.elamx"}, {"-b", "-ikaputt.elamx"}, {"-oaus.txt"}};
        for (String[] call : calls) {
            errors.reset();
            CommandException ex = assertThrows(String.join(" ", call), CommandException.class, () -> run(call));
            assertEquals(1, ex.getExitCode());
            assertFalse(ex.getLocalizedMessage().isBlank());
            // NetBeans gibt die Meldung aus, sie soll nicht doppelt erscheinen
            assertEquals("", errors.toString());
        }
        assertEquals(0, TestLifecycle.exits);
    }

    @Test
    public void reportsWhatCouldNotBeRead() throws Exception {
        String xml = Files.readString(new File(EXAMPLES, "batchexample1.elamx").toPath());
        File input = folder.newFile("eingabe.elamx");
        Files.writeString(input.toPath(), xml.replaceFirst("de\\.elamx\\.laminate\\.failure\\.Puck", "de.elamx.laminate.failure.GibtEsNicht"));
        run("-i" + input, "-oaus.txt");
        assertEquals(errors.toString(), 1, count(errors.toString(), "GibtEsNicht"));
        assertEquals(1, TestLifecycle.exits);
    }

    /** 3.0.2 schrieb hier NaN und rechnete weiter. */
    @Test
    public void unsolvableCalculationDoesNotStopTheOthers() throws Exception {
        String complete = runExample("batchexample1.elamx");
        String xml = Files.readString(new File(EXAMPLES, "batchexample1.elamx").toPath());
        File input = folder.newFile("eingabe.elamx");
        Files.writeString(input.toPath(), xml.replaceFirst("<length>500.0</length>", "<length>0.0</length>"));
        CommandException ex = assertThrows(CommandException.class, () -> run("-i" + input, "-oaus.txt", "-haus.h5"));
        assertEquals(1, ex.getExitCode());
        assertTrue(ex.getLocalizedMessage(), ex.getLocalizedMessage().contains("Neues Laminat / Plattenbeulen: "));

        String text = Files.readString(folder.getRoot().toPath().resolve("aus.txt"), StandardCharsets.UTF_8);
        assertTrue(text.contains("Neues Laminat / Plattenbeulen: "));
        assertEquals(count(complete, "LAMINATE INFORMATION"), count(text, "LAMINATE INFORMATION"));
        assertEquals(count(complete, "LAST PLY FAILURE"), count(text, "LAST PLY FAILURE"));
        assertEquals(count(complete, "nx_crit") - 1, count(text, "nx_crit"));
    }

    /** Eine unbekannte Lagerung beendete den ganzen Lauf mit einer ArrayIndexOutOfBoundsException. */
    @Test
    public void unknownSupportIsReported() throws Exception {
        String xml = Files.readString(new File(EXAMPLES, "batchexample1.elamx").toPath());
        File input = folder.newFile("eingabe.elamx");
        Files.writeString(input.toPath(), xml.replaceFirst("<bcx>\\d+</bcx>", "<bcx>-1</bcx>"));
        CommandException ex = assertThrows(CommandException.class, () -> run("-i" + input, "-oaus.txt"));
        assertTrue(ex.getLocalizedMessage(), ex.getLocalizedMessage().contains("Neues Laminat / Plattenbeulen: "));
    }

    @Test
    public void openFilesAreClosedAfterAnError() throws Exception {
        String input = "-i" + new File(EXAMPLES, "batchexample1.elamx").getAbsolutePath();
        assertThrows(CommandException.class, () -> run(input, "-oaus.txt", "-hfehlt/aus.h5"));
        // Unter Windows ließe sich eine offene Datei nicht löschen
        assertTrue(new File(folder.getRoot(), "aus.txt").delete());
    }

    /** Der kleinste Reservefaktor des Laminats darf den interlaminaren Schub nicht verschweigen. */
    @Test
    public void minimalReserveFactorConsidersInterlaminarShear() throws Exception {
        String project = Files.readString(new File(EXAMPLES, "strengthexample1.elamx").toPath(), StandardCharsets.UTF_8);
        Path file = folder.getRoot().toPath().resolve("shear.elamx");
        Files.writeString(file, project.replace("<q_x>40.0</q_x>", "<q_x>400.0</q_x>"), StandardCharsets.UTF_8);
        run("-i" + file, "-oaus.txt", "-haus.h5");
        assertEquals("", errors.toString());
        String hdf5 = Files.readString(folder.getRoot().toPath().resolve("aus.h5"), StandardCharsets.ISO_8859_1);
        Matcher matcher = Pattern.compile("(.{8})Bending with transverse force\\x00*(.)\\x00{3}shear", Pattern.DOTALL).matcher(hdf5);
        assertTrue(matcher.find());
        double reserveFactor = ByteBuffer.wrap(matcher.group(1).getBytes(StandardCharsets.ISO_8859_1)).order(ByteOrder.LITTLE_ENDIAN).getDouble();
        assertEquals(0.1027, reserveFactor, 0.0001);
    }
}
