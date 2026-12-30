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
package de.elamx.sandwichui;

import de.elamx.core.RawDataExportService;
import de.elamx.filesupport.LoadReport;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.laminate.failure.Puck;
import de.elamx.sandwich.CoreTemplate;
import de.elamx.sandwich.EdgeSupport;
import de.elamx.sandwich.MeshQuality;
import de.elamx.sandwich.Quantity;
import de.elamx.sandwich.SandwichCalculator;
import de.elamx.sandwich.SandwichInput;
import de.elamx.sandwich.Structure;
import de.elamx.sandwichui.actions.CopySandwichAction;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.AbstractButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JTable;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Bedient das Fenster und prüft, wann Ergebnisse verfallen, dazu Speichern und Laden. */
public class SandwichWindowTest {

    static final List<Object> MESSAGES = new ArrayList<>();

    /** Merkt sich die Meldungen, angemeldet in META-INF/services */
    public static class Displayer extends DialogDisplayer {
        @Override
        public Object notify(NotifyDescriptor descriptor) {
            MESSAGES.add(descriptor.getMessage());
            return NotifyDescriptor.OK_OPTION;
        }

        @Override
        public Dialog createDialog(DialogDescriptor descriptor) {
            throw new UnsupportedOperationException();
        }
    }

    private Laminat laminate;
    private SandwichModuleData data;
    private SandwichTopComponent window;

    @Before
    public void setUp() throws Exception {
        if (eLamXLookup.getDefault().getFileObject() == null) {
            // Ohne Projektdatei nimmt der Lookup nichts auf
            eLamXLookup.getDefault().setFileObject(FileUtil.createMemoryFileSystem().getRoot().createData("project", "txt"));
        }
        laminate = createLaminate("A");
        eLamXLookup.getDefault().add(laminate);
        SandwichInput input = new SandwichInput();
        input.setMesh(MeshQuality.COARSE);
        data = new SandwichModuleData(input, laminate);
        eLamXLookup.getDefault().add(data);
        EventQueue.invokeAndWait(MESSAGES::clear);
    }

    @After
    public void tearDown() throws Exception {
        EventQueue.invokeAndWait(() -> {
            if (window != null) {
                window.componentClosed();
            }
            eLamXLookup.getDefault().clear();
        });
    }

    static Laminat createLaminate(String name) throws Exception {
        FileObject file = FileUtil.createMemoryFileSystem().getRoot().createData("puck");
        file.setAttribute("displayName", "Puck");
        file.setAttribute("description", "");
        for (String color : new String[]{"color.r", "color.g", "color.b"}) {
            file.setAttribute(color, "0.5");
        }
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "CFK", 140000.0, 9000.0, 0.3, 4600.0, 1.6E-9, false);
        material.setRParTen(1500.0);
        material.setRParCom(1200.0);
        material.setRNorTen(50.0);
        material.setRNorCom(200.0);
        material.setRShear(70.0);
        material.putAdditionalValue(Puck.PSPD, 0.3);
        material.putAdditionalValue(Puck.PSPZ, 0.35);
        material.putAdditionalValue(Puck.A0, 0.5);
        material.putAdditionalValue(Puck.LAMBDA_MIN, 0.5);
        Laminat laminate = new Laminat(UUID.randomUUID().toString(), name, false);
        for (double angle : new double[]{0.0, 45.0, -45.0, 90.0}) {
            DataLayer layer = new DataLayer(UUID.randomUUID().toString(), "Lage", material, angle, 0.125);
            layer.setCriterion(new Puck(file));
            laminate.addLayer(layer);
        }
        return laminate;
    }

    @SuppressWarnings("unchecked")
    private <T extends Component> T find(Container parent, String name) {
        for (Component c : parent.getComponents()) {
            if (name.equals(c.getName())) {
                return (T) c;
            }
            T found = c instanceof Container container ? find(container, name) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private void calculate() throws Exception {
        CountDownLatch finished = new CountDownLatch(1);
        EventQueue.invokeAndWait(() -> {
            data.addPropertyChangeListener(evt -> {
                if (SandwichModuleData.PROP_RESULT.equals(evt.getPropertyName()) && evt.getNewValue() != null) {
                    finished.countDown();
                }
            });
            this.<AbstractButton>find(window, "calculate").doClick(0);
        });
        assertTrue("" + MESSAGES, finished.await(60, TimeUnit.SECONDS));
        // Der Knopf wird vor dem Ergebnis frei, die Anzeige folgt im selben Ereignis
        EventQueue.invokeAndWait(() -> assertTrue(find(window, "calculate").isEnabled()));
    }

    /** Pfeile für Auflager und Stempel gibt es nur bei der Biegeprobe mit einer Kraft. */
    @Test
    public void bendingSpecimenShowsItsForces() throws Exception {
        assumeTrue("Rust-Kern nicht gebaut", SandwichCalculator.isAvailable() || System.getenv("CI") != null);
        EventQueue.invokeAndWait(() -> {
            window = new SandwichTopComponent(data);
            assertFalse(find(window, "forces").isEnabled());
            data.getInput().setStructure(Structure.BENDING);
            assertTrue(find(window, "forces").isEnabled());
            data.getInput().set(Quantity.FORCE, 0.0);
            assertFalse(find(window, "forces").isEnabled());
            data.getInput().set(Quantity.FORCE, 500.0);
            data.getInput().set(Quantity.LOAD_SPAN, 0.0);
        });
        calculate();
        EventQueue.invokeAndWait(() -> assertTrue(find(window, "forces").isEnabled()));
    }

    @Test
    public void resultExpiresWithItsInput() throws Exception {
        assumeTrue("Rust-Kern nicht gebaut", SandwichCalculator.isAvailable() || System.getenv("CI") != null);
        EventQueue.invokeAndWait(() -> window = new SandwichTopComponent(data));
        calculate();
        EventQueue.invokeAndWait(() -> {
            JTable table = find(window, "reserves");
            assertEquals(data.getResult().getReserves().size(), table.getRowCount());
            assertNotNull(window.getLookup().lookup(RawDataExportService.class));
            // Der kritische Nachweis ist gewählt
            assertEquals(data.getResult().getCriticalCheck().toString(), table.getValueAt(table.getSelectedRow(), 0));
            // Alle Darstellungen zeichnen
            JComboBox<Object> field = find(window, "field");
            for (int i = 0; i < field.getItemCount(); i++) {
                field.setSelectedIndex(i);
            }
            laminate.setName("Neuer Name");
            assertNotNull(data.getResult());
            laminate.getOriginalLayers().get(0).setAngle(30.0);
            assertNull(data.getResult());
            assertEquals(0, table.getRowCount());
            assertNull(window.getLookup().lookup(RawDataExportService.class));
        });
        EventQueue.invokeAndWait(() -> data.getInput().set(Quantity.NX, -10.0));
        calculate();
        EventQueue.invokeAndWait(() -> {
            assertEquals(5, data.getResult().getEigenvalues().length);
            JComboBox<Object> field = find(window, "field");
            assertEquals(9, field.getItemCount());
            field.setSelectedIndex(8);
            this.<JComboBox<Object>>find(window, "template").setSelectedItem(CoreTemplate.ALUMINIUM_HONEYCOMB);
            assertNull(data.getResult());
            assertEquals(1000.0, data.getInput().get(Quantity.CORE_ET), 0.0);
            assertEquals(1000.0, ((Number) this.<QuantityField>find(window, "CORE_ET").getValue()).doubleValue(), 0.0);
        });
        assertTrue(MESSAGES.isEmpty());
    }

    @Test
    public void impossibleInputIsRejected() throws Exception {
        EventQueue.invokeAndWait(() -> {
            window = new SandwichTopComponent(data);
            QuantityField length = find(window, "LENGTH");
            length.setValue(-5.0);
            assertEquals(500.0, ((Number) length.getValue()).doubleValue(), 0.0);
            assertEquals(500.0, data.getInput().get(Quantity.LENGTH), 0.0);

            for (int e = 0; e < SandwichInput.EDGES; e++) {
                this.<JComboBox<Object>>find(window, "edge" + e).setSelectedItem(EdgeSupport.FREE);
            }
            AbstractButton button = find(window, "calculate");
            button.doClick(0);
            assertEquals(1, MESSAGES.size());
            this.<JComboBox<Object>>find(window, "edge0").setSelectedItem(EdgeSupport.CLAMPED);

            this.<JCheckBox>find(window, "mirrored").doClick(0);
            assertFalse(data.isMirrored());
            button.doClick(0);
            assertEquals(2, MESSAGES.size());
            assertTrue(button.isEnabled());
        });
    }

    /** Ein gelöschtes Laminat verschwindet aus dem Sandwich. */
    @Test
    public void deletedLaminateIsReleased() throws Exception {
        EventQueue.invokeAndWait(() -> {
            data.setLowerLaminate(laminate);
            eLamXLookup.getDefault().remove(laminate);
            assertNull(data.getUpperLaminate());
            assertNull(data.getLowerLaminate());
            assertFalse(data.isComplete());
        });
    }

    @Test
    public void copyIsIndependent() throws Exception {
        EventQueue.invokeAndWait(() -> {
            data.setMirrored(false);
            data.setLowerLaminate(laminate);
            data.setName("Platte");
            new CopySandwichAction(List.of(data)).actionPerformed(null);
            SandwichModuleData copy = eLamXLookup.getDefault().lookupAll(SandwichModuleData.class).stream()
                    .filter(s -> s != data).findFirst().orElseThrow();
            assertTrue(copy.getName().startsWith("Platte-"));
            assertSame(laminate, copy.getUpperLaminate());
            assertSame(laminate, copy.getLowerLaminate());
            assertFalse(copy.isMirrored());
            assertEquals(MeshQuality.COARSE, copy.getInput().getMesh());
            copy.getInput().set(Quantity.LENGTH, 700.0);
            assertEquals(500.0, data.getInput().get(Quantity.LENGTH), 0.0);
        });
    }

    @Test
    public void savedSandwichIsLoadedAgain() throws Exception {
        Laminat other = createLaminate("B");
        eLamXLookup.getDefault().add(other);
        SandwichInput input = data.getInput();
        int number = 1;
        for (Quantity quantity : Quantity.values()) {
            input.set(quantity, number++ / 7.0);
        }
        input.setStructure(Structure.BENDING);
        input.setMesh(MeshQuality.FINE);
        input.setEdge(1, EdgeSupport.CLAMPED);
        input.setEdge(3, EdgeSupport.FREE);
        data.setLowerLaminate(other);
        data.setMirrored(false);
        data.setName("Probe <1>");

        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element root = doc.createElement("elamx");
        doc.appendChild(root);
        SandwichLoadSaveHook hook = new SandwichLoadSaveHook();
        hook.store(doc, root);
        // Zweimal speichern ergibt keinen zweiten Eintrag
        hook.store(doc, root);
        eLamXLookup.getDefault().remove(data);
        hook.load(root);

        List<SandwichModuleData> all = new ArrayList<>(eLamXLookup.getDefault().lookupAll(SandwichModuleData.class));
        assertEquals(1, all.size());
        SandwichModuleData loaded = all.get(0);
        assertEquals("Probe <1>", loaded.getName());
        assertSame(laminate, loaded.getUpperLaminate());
        assertSame(other, loaded.getLowerLaminate());
        assertFalse(loaded.isMirrored());
        assertEquals(Structure.BENDING, loaded.getInput().getStructure());
        assertEquals(MeshQuality.FINE, loaded.getInput().getMesh());
        for (int e = 0; e < SandwichInput.EDGES; e++) {
            assertEquals(input.getEdge(e), loaded.getInput().getEdge(e));
        }
        for (Quantity quantity : Quantity.values()) {
            assertEquals(quantity.name(), input.get(quantity), loaded.getInput().get(quantity), 0.0);
        }

        LoadReport.drain();
        root.getElementsByTagName("length").item(0).setTextContent("-1");
        hook.load(root);
        assertEquals(1, LoadReport.drain().size());
        assertEquals(1, eLamXLookup.getDefault().lookupAll(SandwichModuleData.class).size());
    }

    @Test
    public void failedCheckNeverLooksFulfilled() {
        assertEquals("0.9996", ReserveTable.format(0.9996).replace(',', '.'));
    }
}
