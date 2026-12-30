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
package de.elamx.clt.springinui;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeFalse;

import de.elamx.clt.springin.CornerUnfolding;
import de.elamx.clt.springin.SimpleRadfordSpringInModel;
import de.elamx.clt.springin.SpringInModel;
import de.elamx.clt.springin.SpringInInput;
import de.elamx.clt.springin.SpringInResult;
import de.elamx.clt.springinui.geometrycalculators.SimpleGeometryCalculator;
import de.elamx.core.GlobalProperties;
import de.elamx.core.SnapshotService;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Interlaminar;
import de.elamx.laminate.Laminat;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFormattedTextField;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.xml.parsers.DocumentBuilderFactory;
import org.jfree.chart.ChartPanel;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.openide.util.NbBundle;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public class SpringInWindowTest {

    /** Zweites Modell zur Auswahl, über META-INF/services angemeldet. */
    public static class OtherModel extends SimpleRadfordSpringInModel {

        @Override
        public String getDisplayName() {
            return "Anderes Modell";
        }

        @Override
        public SpringInModel getCopy() {
            OtherModel copy = new OtherModel();
            copy.setName(getName());
            return copy;
        }
    }

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder(new File("."));

    private final Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Laminat", false);
    private final SpringInModuleData data = new SpringInModuleData(laminat);
    private CLT_SpringInTopComponent window;

    @Before
    public void setUp() throws Exception {
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "Mat", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        material.setAlphaTPar(1.0E-7);
        material.setAlphaTNor(3.0E-5);
        laminat.addLayers(List.of(new DataLayer(UUID.randomUUID().toString(), "Lage", material, 0.0, 0.5)));
        EventQueue.invokeAndWait(() -> window = new CLT_SpringInTopComponent(data));
    }

    private static <T extends Component> List<T> find(Container parent, Class<T> type, String panel) {
        List<T> found = new ArrayList<>();
        for (Component c : parent.getComponents()) {
            if (type.isInstance(c) && (panel == null || parent.getClass().getSimpleName().equals(panel))) {
                found.add(type.cast(c));
            }
            if (c instanceof Container container) {
                found.addAll(find(container, type, panel));
            }
        }
        return found;
    }

    private void calculate() throws Exception {
        CountDownLatch finished = new CountDownLatch(1);
        EventQueue.invokeAndWait(() -> {
            data.addPropertyChangeListener(SpringInModuleData.PROP_RESULT, evt -> finished.countDown());
            find(window, JButton.class, "ControlPanel").get(0).doClick(0);
        });
        assertTrue(finished.await(60, TimeUnit.SECONDS));
        EventQueue.invokeAndWait(() -> assertNotNull(data.getResult()));
    }

    @Test
    public void windowsDoNotShareTheModel() throws Exception {
        SpringInModuleData other = new SpringInModuleData(laminat);
        EventQueue.invokeAndWait(() -> {
            CLT_SpringInTopComponent otherWindow = new CLT_SpringInTopComponent(other);
            find(window, JComboBox.class, "InputPanel").get(0).setSelectedItem("Anderes Modell");
            find(otherWindow, JComboBox.class, "InputPanel").get(0).setSelectedItem("Anderes Modell");
            assertSame(OtherModel.class, data.getSpringInInput().getModel().getClass());
            assertNotSame(data.getSpringInInput().getModel(), other.getSpringInInput().getModel());
        });
    }

    @Test
    public void discardsTheResultWhenSomethingChanges() throws Exception {
        calculate();
        EventQueue.invokeAndWait(() -> {
            data.getSpringInInput().setAngle(80.0);
            assertNull(data.getResult());
        });
        calculate();
        EventQueue.invokeAndWait(() -> {
            laminat.getOriginalLayers().get(0).setThickness(0.6);
            assertNull(data.getResult());
        });
        calculate();
        EventQueue.invokeAndWait(() -> {
            // steht für jeden Parameter des Modells
            data.getSpringInInput().getModel().setName("Neu");
            assertNull(data.getResult());
        });
        EventQueue.invokeAndWait(() -> find(window, JComboBox.class, "InputPanel").get(0).setSelectedItem("Anderes Modell"));
        calculate();
        EventQueue.invokeAndWait(() -> {
            data.getSpringInInput().getModel().setName("Neu");
            assertNull(data.getResult());
        });
    }

    @Test
    public void copyHasTheNameAndItsOwnModel() {
        data.setName("Mein Name");
        SpringInModuleData copy = (SpringInModuleData) data.copy(laminat);
        assertEquals("Mein Name", copy.getName());
        assertNotSame(data.getSpringInInput().getModel(), copy.getSpringInInput().getModel());
    }

    @Test
    public void rawDataHasFullPrecision() throws Exception {
        calculate();
        StringWriter out = new StringWriter();
        CLT_SpringInTopComponent.writeRawData(out, data.getResult(), laminat);
        String[] lines = out.toString().split("\\R");
        assertEquals(data.getResult().getDeltaAngle(), Double.parseDouble(lines[1]), 0.0);
        assertEquals(90.0 + data.getResult().getDeltaAngle(), Double.parseDouble(lines[3]), 0.0);
        assertEquals("x\ty", lines[6]);
        double[][] points = GlobalSpringInProperties.getInstance().getGeoCalc().getUndeformedGeometry(data.getResult(), laminat);
        assertEquals(points[1][0] + "\t" + points[1][1], lines[8]);
    }

    /** Ohne Moment steht nur das Eingabefeld da und die Datei bleibt wie bei älteren Versionen. */
    @Test
    public void cornerUnfolding() throws Exception {
        calculate();
        JLabel reserve = find(window, JLabel.class, "CornerPanel").stream().filter(label -> "cornerReserve".equals(label.getName())).findFirst().get();
        assertFalse(reserve.isVisible());
        Element plain = store();
        assertEquals(0, plain.getElementsByTagName("opening_moment").getLength());
        assertEquals(0.0, load(plain).getSpringInInput().getOpeningMoment(), 0.0);
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        assertEquals(List.of(), new CornerBatchRunService().performBatchTasksAndOutput(laminat, new PrintStream(text, true, StandardCharsets.UTF_8), null, null));
        assertEquals("", text.toString(StandardCharsets.UTF_8));

        EventQueue.invokeAndWait(() -> {
            find(window, JFormattedTextField.class, "CornerPanel").get(0).setValue(12.5);
            assertNull(data.getResult());
            data.getLaminat().getOriginalLayers().get(0).getMaterial().putAdditionalValue(Interlaminar.R33T, 40.0);
        });
        calculate();
        CornerUnfolding.Result expected = CornerUnfolding.calc(data.getResult().getLaminate(), data.getSpringInInput());
        EventQueue.invokeAndWait(() -> {
            assertTrue(reserve.isVisible());
            assertEquals(GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_RESERVE_FACTOR).format(expected.reserveFactor()), reserve.getText());
        });
        // Ein nicht erfüllter Nachweis sieht nicht erfüllt aus
        EventQueue.invokeAndWait(() -> data.getSpringInInput().setOpeningMoment(12.5 * expected.reserveFactor() / 0.9996));
        calculate();
        EventQueue.invokeAndWait(() -> assertEquals("0.9996", reserve.getText().replace(',', '.')));
        EventQueue.invokeAndWait(() -> data.getSpringInInput().setOpeningMoment(12.5));
        calculate();
        assertEquals(12.5, load(store()).getSpringInInput().getOpeningMoment(), 0.0);
        StringWriter out = new StringWriter();
        CLT_SpringInTopComponent.writeRawData(out, data.getResult(), laminat);
        assertTrue(out.toString().contains("corner.rf"));

        addToLaminate();
        new CornerBatchRunService().performBatchTasksAndOutput(laminat, new PrintStream(text, true, StandardCharsets.UTF_8), null, null);
        assertTrue(text.toString(StandardCharsets.UTF_8).contains("CORNER UNFOLDING"));
    }

    /** Mit den kurzen englischen Beschriftungen war die Spalte schmaler als das Ergebnis, das erst beim Berechnen erscheint. */
    @Test
    public void columnGrowsWithTheCornerResult() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless());
        Locale before = Locale.getDefault();
        JFrame[] frame = new JFrame[1];
        try {
            Locale.setDefault(Locale.US);
            EventQueue.invokeAndWait(() -> {
                window = new CLT_SpringInTopComponent(data);
                frame[0] = new JFrame();
                frame[0].setContentPane(window);
                frame[0].setBounds(-4000, 0, 1280, 1130);
                frame[0].setVisible(true);
                find(window, JFormattedTextField.class, "CornerPanel").get(0).setValue(12.5);
            });
            calculate();
            // Das Layout folgt als eigenes Ereignis
            EventQueue.invokeAndWait(() -> { });
            EventQueue.invokeAndWait(() -> {
                JScrollPane column = find(window, JScrollPane.class, "CLT_SpringInTopComponent").get(0);
                assertEquals(column.getPreferredSize().width, column.getWidth());
            });
        } finally {
            Locale.setDefault(before);
            EventQueue.invokeAndWait(() -> {
                if (frame[0] != null) {
                    frame[0].dispose();
                }
            });
        }
    }

    private Element store() throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element element = doc.createElement("laminate");
        addToLaminate();
        new LoadSaveLaminateHookImpl().store(doc, element, laminat);
        return element;
    }

    private SpringInModuleData load(Element element) {
        Laminat target = new Laminat(UUID.randomUUID().toString(), "Ziel", false);
        new LoadSaveLaminateHookImpl().load(element, target);
        return target.getLookup().lookup(SpringInModuleData.class);
    }

    private void addToLaminate() {
        if (laminat.getLookup().lookup(SpringInModuleData.class) == null) {
            laminat.getLookup().add(data);
        }
    }

    @Test
    public void snapshotIsAPng() throws Exception {
        File file = folder.newFile("bild.png");
        EventQueue.invokeAndWait(() -> {
            find(window, ChartPanel.class, "CLT_SpringInTopComponent").get(0).setSize(600, 400);
            window.getLookup().lookup(SnapshotService.class).saveSnapshot(file);
        });
        try (InputStream in = new FileInputStream(file)) {
            assertArrayEquals(new byte[]{(byte) 0x89, 'P', 'N', 'G'}, in.readNBytes(4));
        }
    }

    @Test
    public void actionIsRegisteredUnderItsOwnName() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/META-INF/generated-layer.xml")) {
            assertTrue(new String(in.readAllBytes(), StandardCharsets.UTF_8).contains("de-elamx-clt-springinui-actions-AddSpringInAction.instance"));
        }
    }

    /** Auch ein negativer oder riesiger Winkel lässt sich zeichnen. */
    @Test
    public void anyAngleHasAGeometry() {
        for (double angle : new double[]{-1.0E9, -100.0, -3.0, 0.0, 1.0E9}) {
            SpringInInput input = new SpringInInput();
            input.setAngle(angle);
            for (double[] point : new SimpleGeometryCalculator().getUndeformedGeometry(new SpringInResult(null, input, 0.0), laminat)) {
                assertTrue(Double.isFinite(point[0]) && Double.isFinite(point[1]));
            }
        }
    }

    /** Bei positivem Wert schließt sich der Innenwinkel, obwohl der Biegewinkel wächst; das muss dabeistehen. */
    @Test
    public void namesTheMeaningOfTheSign() throws Exception {
        calculate();
        assertTrue(data.getResult().getDeltaAngle() > 0.0);
        for (String language : new String[]{"de", "en"}) {
            ResourceBundle bundle = NbBundle.getBundle("de.elamx.clt.springinui.Bundle", Locale.forLanguageTag(language), ResultPanel.class.getClassLoader());
            boolean german = language.equals("de");
            assertEquals(german ? "Innenwinkel schließt um:" : "Included angle closes by:", bundle.getString("ResultPanel.jLabel1.text"));
            for (String key : new String[]{"ResultPanel.jLabel2.text", "InputPanel.jLabel2.text"}) {
                assertEquals(german ? "Biegewinkel:" : "Bend angle:", bundle.getString(key));
            }
        }
        StringWriter out = new StringWriter();
        CLT_SpringInTopComponent.writeRawData(out, data.getResult(), laminat);
        String[] lines = out.toString().split("\\R");
        assertEquals("delta Angle (positive: included angle closes):", lines[0]);
        assertEquals("new Angle (bend angle = 180 - included angle):", lines[2]);
    }
}
