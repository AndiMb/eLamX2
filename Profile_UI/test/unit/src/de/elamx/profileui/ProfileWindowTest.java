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
package de.elamx.profileui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.calculation.ModuleWindow;
import de.elamx.clt.calculation.QuantityModuleData;
import de.elamx.clt.plate.BucklingInput;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plateui.buckling.BucklingModuleData;
import de.elamx.clt.plateui.deformation.DeformationModuleData;
import de.elamx.clt.plateui.vibration.VibrationModuleData;
import de.elamx.core.GlobalProperties;
import de.elamx.core.RawDataExportService;
import de.elamx.core.SnapshotService;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.profile.ProfileInput;
import de.elamx.profile.ProfileQuantity;
import de.elamx.profile.ProfileResult;
import de.elamx.profile.ProfileShape;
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

/** Bedient das Fenster, dazu Übernahme als Steife, Speichern, Laden und Batchlauf. */
public class ProfileWindowTest {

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
            ProfileWindowTest.<AbstractButton>find(window, "calculate").doClick(0);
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

    private ProfileModuleData create() {
        ProfileModuleData data = new ProfileModuleData(laminate);
        laminate.getLookup().add(data);
        data.getInput().set(ProfileQuantity.FORCE_N, -1000.0);
        return data;
    }

    @Test
    public void everyShapeIsCalculatedAndDrawn() throws Exception {
        ProfileModuleData data = create();
        ProfileTopComponent[] window = new ProfileTopComponent[1];
        EventQueue.invokeAndWait(() -> window[0] = new ProfileTopComponent(data));
        for (ProfileShape shape : ProfileShape.values()) {
            EventQueue.invokeAndWait(() -> {
                ProfileWindowTest.<JComboBox<Object>>find(window[0], "shape").setSelectedItem(shape);
                assertEquals(shape, data.getInput().getShape());
                assertEquals(shape.isUsed(ProfileQuantity.FLANGE_WIDTH_TOP), find(window[0], "FLANGE_WIDTH_TOP").isEnabled());
                assertEquals(shape.hasFlanges(), find(window[0], "flange").isEnabled());
                paint(window[0]);
            });
            calculate(window[0], data);
            EventQueue.invokeAndWait(() -> {
                paint(window[0]);
                assertEquals(data.getResult().walls().size(), ProfileWindowTest.<JTable>find(window[0], "walls").getRowCount());
                assertNotNull(window[0].getLookup().lookup(RawDataExportService.class));
            });
        }
        EventQueue.invokeAndWait(() -> {
            StringWriter text = new StringWriter();
            try {
                window[0].getLookup().lookup(RawDataExportService.class).export(text);
            } catch (IOException ex) {
                throw new AssertionError(ex);
            }
            assertTrue(text.toString().contains("profile.ei_y [Nmm^2]"));
            assertNotNull(window[0].getLookup().lookup(SnapshotService.class));
            ProfileWindowTest.<JFormattedTextField>find(window[0], "LENGTH").setValue(700.0);
            assertNull(data.getResult());
            assertFalse(find(window[0], "stiffener").isEnabled());
            window[0].componentClosed();
        });
        assertTrue(MESSAGES.isEmpty());
    }

    @Test
    public void unknownFixityIsKept() throws Exception {
        ProfileModuleData data = create();
        data.getInput().set(ProfileQuantity.FIXITY, 1.7);
        EventQueue.invokeAndWait(() -> {
            ProfileTopComponent window = new ProfileTopComponent(data);
            JComboBox<Object> fixity = find(window, "FIXITY");
            assertEquals(1.7, (Double) fixity.getSelectedItem(), 0.0);
            assertEquals(5, fixity.getItemCount());
            fixity.setSelectedItem(4.0);
            assertEquals(4.0, data.getInput().get(ProfileQuantity.FIXITY), 0.0);
            window.componentClosed();
        });
    }

    @Test
    public void becomesAStiffenerOfThePlate() throws Exception {
        ProfileModuleData data = create();
        ProfileTopComponent[] window = new ProfileTopComponent[1];
        EventQueue.invokeAndWait(() -> window[0] = new ProfileTopComponent(data));
        calculate(window[0], data);
        EventQueue.invokeAndWait(() -> {
            // Ohne Platte gibt es eine Meldung
            ProfileWindowTest.<AbstractButton>find(window[0], "stiffener").doClick(0);
            assertEquals(1, MESSAGES.size());
            BucklingModuleData plate = new BucklingModuleData(other);
            other.getLookup().add(plate);
            other.getLookup().add(new DeformationModuleData(other));
            laminate.getLookup().add(new VibrationModuleData(laminate));
            assertEquals(3, StiffenerPanel.getTargets().size());

            BucklingInput input = plate.getBucklingInput();
            ProfileResult result = data.getResult();
            assertNotNull(StiffenerPanel.add(result.stiffener(), "S", input, StiffenerProperties.X_DIRECTION, input.getWidth(), true));
            assertTrue(input.getStiffenerProperties().isEmpty());
            assertNull(StiffenerPanel.add(result.stiffener(), "S", input, StiffenerProperties.Y_DIRECTION, 10.0, true));
            StiffenerProperties stiffener = input.getStiffenerProperties().get(0);
            assertEquals("S", stiffener.getName());
            assertEquals(StiffenerProperties.Y_DIRECTION, stiffener.getDirection());
            assertEquals(10.0, stiffener.getPosition(), 0.0);
            assertEquals(result.ea(), stiffener.getE() * stiffener.getA(), 1.0E-6);
            assertEquals(result.gj(), stiffener.getG() * stiffener.getJ(), 1.0E-6);
            assertEquals(result.eiY() + result.ea() * stiffener.getZ() * stiffener.getZ(), stiffener.getE() * stiffener.getI(), 1.0E-3);
            assertEquals(result.mass(), stiffener.getRho() * stiffener.getA(), 1.0E-18);
            window[0].componentClosed();
        });
    }

    @Test
    public void savedProfilesAreLoadedAgain() throws Exception {
        ProfileModuleData data = create();
        data.setName("Spant");
        ProfileInput input = data.getInput();
        input.setShape(ProfileShape.HAT);
        input.setFlangeUuid(other.getUUID());
        int number = 1;
        for (ProfileQuantity quantity : ProfileQuantity.values()) {
            input.set(quantity, number++ / 7.0);
        }
        Element root = createRoot();
        ProfileLoadSaveHook hook = new ProfileLoadSaveHook();
        hook.store(root.getOwnerDocument(), root, laminate);
        assertEquals("hat", root.getElementsByTagName("shape").item(0).getTextContent());
        Laminat loaded = createLaminate("C", 0.0);
        hook.load(root, loaded);
        ProfileModuleData again = loaded.getLookup().lookup(ProfileModuleData.class);
        assertEquals("Spant", again.getName());
        assertEquals(ProfileShape.HAT, again.getInput().getShape());
        assertEquals(other.getUUID(), again.getInput().getFlangeUuid());
        for (ProfileQuantity quantity : ProfileQuantity.values()) {
            assertEquals(quantity.name(), input.get(quantity), again.getInput().get(quantity), 0.0);
        }
        root.getElementsByTagName("shape").item(0).setTextContent("z");
        assertThrows(IllegalArgumentException.class, () -> hook.load(root, createLaminate("D", 0.0)));
    }

    @Test
    public void batchRun() {
        create();
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(text, true, StandardCharsets.UTF_8);
        assertTrue(new ProfileBatchRunService().performBatchTasksAndOutput(laminate, out, null, "").isEmpty());
        assertTrue(text.toString(StandardCharsets.UTF_8).contains("profile.p_column [N]"));
        laminate.setSymmetric(false);
        assertEquals(1, new ProfileBatchRunService().performBatchTasksAndOutput(laminate, out, null, "").size());
    }

    @Test
    public void failedCheckNeverLooksFulfilled() {
        assertEquals("0.9996", ProfileResultPanel.format(GlobalProperties.FORMAT_RESERVE_FACTOR, 0.9996).replace(',', '.'));
    }
}
