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
package de.elamx.jointsui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.calculation.ModuleWindow;
import de.elamx.clt.calculation.QuantityModuleData;
import de.elamx.core.GlobalProperties;
import de.elamx.core.RawDataExportService;
import de.elamx.core.SnapshotService;
import de.elamx.joints.BoltQuantity;
import de.elamx.joints.BoltedJointInput;
import de.elamx.joints.BondQuantity;
import de.elamx.joints.BondedJointInput;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.EventQueue;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JFormattedTextField;
import javax.swing.JTable;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.filesystems.FileUtil;
import org.openide.windows.TopComponent;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Bedient beide Fenster, dazu Speichern, Laden und Batchlauf. */
public class JointsWindowTest {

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
    private Laminat other;

    @Before
    public void setUp() throws Exception {
        if (eLamXLookup.getDefault().getFileObject() == null) {
            // Ohne Projektdatei nimmt der Lookup nichts auf
            eLamXLookup.getDefault().setFileObject(FileUtil.createMemoryFileSystem().getRoot().createData("project", "txt"));
        }
        laminate = createLaminate("A", 0.0, 45.0, -45.0, 90.0);
        other = createLaminate("B", 0.0, 90.0);
        eLamXLookup.getDefault().add(laminate);
        eLamXLookup.getDefault().add(other);
        EventQueue.invokeAndWait(MESSAGES::clear);
    }

    @After
    public void tearDown() throws Exception {
        EventQueue.invokeAndWait(() -> eLamXLookup.getDefault().clear());
    }

    private static Laminat createLaminate(String name, double... angles) {
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "CFK", 140000.0, 9000.0, 0.3, 4600.0, 1.6E-9, false);
        Laminat laminate = new Laminat(UUID.randomUUID().toString(), name, false);
        List<DataLayer> layers = new ArrayList<>();
        for (double angle : angles) {
            layers.add(new DataLayer(UUID.randomUUID().toString(), "Lage", material, angle, 0.5));
        }
        laminate.addLayers(layers);
        laminate.setSymmetric(true);
        return laminate;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Component> T find(Container parent, String name) {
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

    private static void calculate(TopComponent window, QuantityModuleData<?, ?> data) throws Exception {
        CountDownLatch finished = new CountDownLatch(1);
        EventQueue.invokeAndWait(() -> {
            data.addPropertyChangeListener(ModuleWindow.PROP_RESULT, evt -> {
                if (evt.getNewValue() != null) {
                    finished.countDown();
                }
            });
            JointsWindowTest.<AbstractButton>find(window, "calculate").doClick(0);
        });
        assertTrue("" + MESSAGES, finished.await(60, TimeUnit.SECONDS));
        EventQueue.invokeAndWait(() -> assertTrue(find(window, "calculate").isEnabled()));
    }

    private static void paint(TopComponent window) {
        window.setSize(1200, 800);
        layout(window);
        BufferedImage image = new BufferedImage(1200, 800, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        window.paint(g);
        g.dispose();
    }

    private static void layout(Container parent) {
        parent.doLayout();
        for (Component c : parent.getComponents()) {
            if (c instanceof Container container) {
                layout(container);
            }
        }
    }

    private static Element createRoot() throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element root = doc.createElement("laminate");
        doc.appendChild(root);
        return root;
    }

    private BoltedJointModuleData bolted() {
        BoltedJointModuleData data = new BoltedJointModuleData(laminate);
        laminate.getLookup().add(data);
        data.getInput().set(BoltQuantity.LOAD, 5000.0);
        return data;
    }

    private BondedJointModuleData bonded() {
        BondedJointModuleData data = new BondedJointModuleData(laminate);
        laminate.getLookup().add(data);
        data.getInput().set(BondQuantity.LOAD, 100.0);
        data.getInput().set(BondQuantity.ADHESIVE_E, 2800.0);
        data.getInput().set(BondQuantity.ADHESIVE_G, 1000.0);
        return data;
    }

    @Test
    public void boltedJoint() throws Exception {
        BoltedJointModuleData data = bolted();
        BoltedJointTopComponent[] window = new BoltedJointTopComponent[1];
        EventQueue.invokeAndWait(() -> {
            window[0] = new BoltedJointTopComponent(data);
            paint(window[0]);
            assertFalse(find(window[0], "PITCH_LENGTH").isEnabled());
            JointsWindowTest.<JComboBox<Object>>find(window[0], "bolts").setSelectedItem(3);
            assertTrue(find(window[0], "PITCH_LENGTH").isEnabled());
            JointsWindowTest.<JFormattedTextField>find(window[0], "ALLOW_BEARING").setValue(400.0);
            assertEquals(400.0, data.getInput().get(BoltQuantity.ALLOW_BEARING), 0.0);
        });
        calculate(window[0], data);
        EventQueue.invokeAndWait(() -> {
            assertEquals(4, JointsWindowTest.<JTable>find(window[0], "checks").getRowCount());
            assertEquals(3, JointsWindowTest.<JTable>find(window[0], "loads").getRowCount());
            assertTrue(find(window[0], "notes").isVisible());
            assertNotNull(window[0].getLookup().lookup(RawDataExportService.class));
            assertNotNull(window[0].getLookup().lookup(SnapshotService.class));
            paint(window[0]);
            // Ein unzulässiger Wert springt zurück, ein leeres Feld löscht die Festigkeit
            JFormattedTextField diameter = find(window[0], "DIAMETER");
            diameter.setValue(-1.0);
            assertEquals(6.0, ((Number) diameter.getValue()).doubleValue(), 0.0);
            assertNotNull(data.getResult());
            JointsWindowTest.<JFormattedTextField>find(window[0], "ALLOW_BEARING").setValue(null);
            assertFalse(data.getInput().isGiven(BoltQuantity.ALLOW_BEARING));
            assertNull(data.getResult());
            assertNull(window[0].getLookup().lookup(RawDataExportService.class));
            assertEquals(0, JointsWindowTest.<JTable>find(window[0], "checks").getRowCount());
        });
        assertTrue(MESSAGES.isEmpty());
        EventQueue.invokeAndWait(window[0]::componentClosed);
    }

    @Test
    public void secondLaminateIsWatched() throws Exception {
        BoltedJointModuleData data = bolted();
        BoltedJointTopComponent[] window = new BoltedJointTopComponent[1];
        EventQueue.invokeAndWait(() -> {
            window[0] = new BoltedJointTopComponent(data);
            JComboBox<Object> partner = find(window[0], "partner");
            assertEquals(2, partner.getItemCount());
            partner.setSelectedIndex(1);
            assertEquals(other.getUUID(), data.getInput().getPartnerUuid());
        });
        calculate(window[0], data);
        EventQueue.invokeAndWait(() -> {
            other.setName("Neuer Name");
            assertNotNull(data.getResult());
            other.getOriginalLayers().get(0).setAngle(30.0);
            assertNull(data.getResult());
        });
        calculate(window[0], data);
        EventQueue.invokeAndWait(() -> {
            eLamXLookup.getDefault().remove(other);
            assertNull(data.getResult());
            // Der Verweis bleibt, gerechnet wird nicht
            assertEquals(other.getUUID(), data.getInput().getPartnerUuid());
            JointsWindowTest.<AbstractButton>find(window[0], "calculate").doClick(0);
            assertEquals(1, MESSAGES.size());
            assertNull(data.getResult());
            JointsWindowTest.<JComboBox<Object>>find(window[0], "partner").setSelectedIndex(0);
            assertNull(data.getInput().getPartnerUuid());
        });
        calculate(window[0], data);
        EventQueue.invokeAndWait(window[0]::componentClosed);
        EventQueue.invokeAndWait(() -> assertNull(data.getResult()));
    }

    @Test
    public void bondedJoint() throws Exception {
        BondedJointModuleData data = bonded();
        BondedJointTopComponent[] window = new BondedJointTopComponent[1];
        EventQueue.invokeAndWait(() -> {
            window[0] = new BondedJointTopComponent(data);
            assertFalse(find(window[0], "laps").isEnabled());
        });
        calculate(window[0], data);
        EventQueue.invokeAndWait(() -> {
            assertEquals(2, JointsWindowTest.<JTable>find(window[0], "checks").getRowCount());
            paint(window[0]);
            StringWriter text = new StringWriter();
            try {
                window[0].getLookup().lookup(RawDataExportService.class).export(text);
            } catch (IOException ex) {
                throw new AssertionError(ex);
            }
            assertTrue(text.toString().contains("bond.tau_max [MPa]"));
            JointsWindowTest.<JComboBox<Object>>find(window[0], "type").setSelectedItem(BondedJointInput.Type.DOUBLE);
            assertTrue(find(window[0], "laps").isEnabled());
            assertNull(data.getResult());
        });
        calculate(window[0], data);
        EventQueue.invokeAndWait(() -> {
            assertEquals(1, JointsWindowTest.<JTable>find(window[0], "checks").getRowCount());
            window[0].componentClosed();
        });
    }

    @Test
    public void missingInputIsReported() throws Exception {
        BondedJointModuleData data = new BondedJointModuleData(laminate);
        laminate.getLookup().add(data);
        BondedJointTopComponent[] window = new BondedJointTopComponent[1];
        EventQueue.invokeAndWait(() -> {
            window[0] = new BondedJointTopComponent(data);
            JointsWindowTest.<AbstractButton>find(window[0], "calculate").doClick(0);
        });
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        while (MESSAGES.isEmpty() && System.nanoTime() < end) {
            Thread.sleep(20);
        }
        assertEquals(1, MESSAGES.size());
        assertNull(data.getResult());
        EventQueue.invokeAndWait(window[0]::componentClosed);
    }

    @Test
    public void copyIsIndependent() {
        BoltedJointModuleData data = bolted();
        data.setName("Rumpf");
        BoltedJointModuleData copy = data.copy(other);
        assertEquals("Rumpf", copy.getName());
        assertEquals(other, copy.getLaminat());
        copy.getInput().set(BoltQuantity.LOAD, 1.0);
        assertEquals(5000.0, data.getInput().get(BoltQuantity.LOAD), 0.0);
    }

    @Test
    public void savedJointsAreLoadedAgain() throws Exception {
        BoltedJointInput laminated = bolted().getInput();
        laminated.setPartnerUuid(other.getUUID());
        laminated.setBolts(4);
        laminated.setShearPlanes(2);
        laminated.setFastener(BoltedJointInput.Fastener.METAL_RIVETED);
        laminated.set(BoltQuantity.ALLOW_TENSION, 412.5);
        BoltedJointInput plate = bolted().getInput();
        plate.setPartnerPlate(true);
        plate.set(BoltQuantity.PARTNER_E, 210000.0);
        BondedJointInput bonded = bonded().getInput();
        bonded.setType(BondedJointInput.Type.DOUBLE);
        bonded.setPartnerUuid(other.getUUID());

        Element root = createRoot();
        JointsLoadSaveHook hook = new JointsLoadSaveHook();
        hook.store(root.getOwnerDocument(), root, laminate);
        assertEquals(0, root.getElementsByTagName("allow_bearing").getLength());
        assertEquals(1, root.getElementsByTagName("partner_e").getLength());
        Laminat loaded = createLaminate("C", 0.0);
        hook.load(root, loaded);
        List<BoltedJointModuleData> all = new ArrayList<>(loaded.getLookup().lookupAll(BoltedJointModuleData.class));
        assertEquals(2, all.size());
        BoltedJointInput[] expected = {laminated, plate};
        for (int i = 0; i < 2; i++) {
            BoltedJointInput input = all.get(i).getInput();
            for (BoltQuantity quantity : BoltQuantity.values()) {
                assertEquals(quantity.name(), expected[i].get(quantity), input.get(quantity), 0.0);
            }
            assertEquals(expected[i].getBolts(), input.getBolts());
            assertEquals(expected[i].getShearPlanes(), input.getShearPlanes());
            assertEquals(expected[i].getFastener(), input.getFastener());
            assertEquals(expected[i].isPartnerPlate(), input.isPartnerPlate());
            assertEquals(expected[i].getPartnerUuid(), input.getPartnerUuid());
        }
        BondedJointInput again = loaded.getLookup().lookup(BondedJointModuleData.class).getInput();
        assertEquals(BondedJointInput.Type.DOUBLE, again.getType());
        assertEquals(other.getUUID(), again.getPartnerUuid());
        assertEquals(1000.0, again.get(BondQuantity.ADHESIVE_G), 0.0);
        assertFalse(again.isGiven(BondQuantity.ALLOW_PEEL));

        for (String[] wrong : new String[][]{{"bolts", "11"}, {"shear_planes", "3"}, {"fastener", "glue"}, {"diameter", "-1"}, {"load", "x"}}) {
            String old = root.getElementsByTagName(wrong[0]).item(0).getTextContent();
            root.getElementsByTagName(wrong[0]).item(0).setTextContent(wrong[1]);
            assertThrows(wrong[0], IllegalArgumentException.class, () -> hook.load(root, createLaminate("D", 0.0)));
            root.getElementsByTagName(wrong[0]).item(0).setTextContent(old);
        }
    }

    @Test
    public void batchRun() {
        bolted();
        BondedJointModuleData incomplete = bonded();
        incomplete.getInput().set(BondQuantity.LOAD, -1.0);
        incomplete.setName("Druck");
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(text, true, StandardCharsets.UTF_8);
        assertTrue(new BoltedJointBatchRunService().performBatchTasksAndOutput(laminate, out, null, "").isEmpty());
        assertTrue(text.toString(StandardCharsets.UTF_8).contains("bolt.flexibility [mm/N]"));
        List<String> unsolved = new BondedJointBatchRunService().performBatchTasksAndOutput(laminate, out, null, "");
        assertEquals(1, unsolved.size());
        assertTrue(unsolved.get(0).startsWith("Druck: "));
    }

    @Test
    public void failedCheckNeverLooksFulfilled() {
        assertEquals("0.9996", BoltedResultPanel.format(GlobalProperties.FORMAT_RESERVE_FACTOR, 0.9996).replace(',', '.'));
    }
}
