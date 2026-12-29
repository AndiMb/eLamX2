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
package de.elamx.clt.cutoutui;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.cutout.CircularCutoutGeometry;
import de.elamx.clt.cutout.Cutout;
import de.elamx.clt.cutout.CutoutInput;
import de.elamx.clt.cutout.CutoutResult;
import de.elamx.core.RawDataExportService;
import de.elamx.core.SnapshotService;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JRadioButton;
import org.jfree.chart.ChartPanel;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class CutoutWindowTest {

    /** Zweite Form zur Auswahl, über META-INF/services angemeldet. */
    public static class OtherGeometry extends CircularCutoutGeometry {

        @Override
        public String getDisplayName() {
            return "Andere Form";
        }

        @Override
        public CircularCutoutGeometry getCopy() {
            OtherGeometry copy = new OtherGeometry();
            copy.setA(getA());
            return copy;
        }
    }

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder(new File("."));

    private final Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Laminat", false);
    private final CutoutModuleData data = new CutoutModuleData(laminat);
    private CLT_CutoutTopComponent window;

    @Before
    public void setUp() throws Exception {
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "Mat", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        List<DataLayer> layers = new ArrayList<>();
        for (double angle : new double[]{0.0, 90.0, 0.0}) {
            layers.add(new DataLayer(UUID.randomUUID().toString(), "Lage", material, angle, 0.5));
        }
        laminat.addLayers(layers);
        EventQueue.invokeAndWait(() -> window = new CLT_CutoutTopComponent(data));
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
            data.addPropertyChangeListener(CutoutModuleData.PROP_RESULT, evt -> finished.countDown());
            find(window, JButton.class, "ControlPanel").get(0).doClick(0);
        });
        assertTrue(finished.await(60, TimeUnit.SECONDS));
    }

    @Test
    public void windowsDoNotShareTheGeometry() throws Exception {
        CutoutModuleData other = new CutoutModuleData(laminat);
        EventQueue.invokeAndWait(() -> {
            CLT_CutoutTopComponent otherWindow = new CLT_CutoutTopComponent(other);
            find(window, JComboBox.class, "InputPanel").get(0).setSelectedItem("Andere Form");
            find(otherWindow, JComboBox.class, "InputPanel").get(0).setSelectedItem("Andere Form");
            assertNotSame(data.getCutoutInput().getCutoutGeometry(), other.getCutoutInput().getCutoutGeometry());
            data.getCutoutInput().getCutoutGeometry().setA(7.0);
            assertEquals(1.0, other.getCutoutInput().getCutoutGeometry().getA(), 0.0);
        });
    }

    @Test
    public void keepsTheDimensionsWhenTheShapeIsChosenAgain() throws Exception {
        EventQueue.invokeAndWait(() -> {
            data.getCutoutInput().getCutoutGeometry().setA(7.0);
            JComboBox<?> shapes = find(window, JComboBox.class, "InputPanel").get(0);
            Object first = shapes.getSelectedItem();
            shapes.setSelectedItem("Andere Form");
            shapes.setSelectedItem(first);
            assertEquals(7.0, data.getCutoutInput().getCutoutGeometry().getA(), 0.0);
        });
    }

    @Test
    public void choosingTheDiagramWithoutAResultDoesNothing() throws Exception {
        EventQueue.invokeAndWait(() -> {
            JComboBox<?> diagrams = find(window, JComboBox.class, "ResultPanel").get(0);
            diagrams.setSelectedIndex(2);
            diagrams.setSelectedIndex(1);
        });
    }

    @Test
    public void listenersAreRegisteredOnce() throws Exception {
        calculate();
        calculate();
        EventQueue.invokeAndWait(() -> {
            for (JRadioButton button : find(window, JRadioButton.class, "ResultPanel")) {
                assertEquals(1, button.getActionListeners().length);
            }
        });
    }

    @Test
    public void discardsTheResultWhenSomethingChanges() throws Exception {
        calculate();
        EventQueue.invokeAndWait(() -> {
            assertNotNull(data.getResult());
            CutoutTable table = find(window, CutoutTable.class, null).get(0);
            assertEquals(6, table.getRowCount());
            data.getCutoutInput().getCutoutGeometry().setA(5.0);
            assertNull(data.getResult());
            assertEquals(0, table.getRowCount());
            assertNull(window.getLookup().lookup(RawDataExportService.class));
        });
        calculate();
        EventQueue.invokeAndWait(() -> {
            laminat.getOriginalLayers().get(0).setThickness(0.6);
            assertNull(data.getResult());
        });
    }

    @Test
    public void rawDataHasFullPrecisionAndTheCalculatedContour() throws Exception {
        CutoutInput input = data.getCutoutInput().copy();
        CutoutResult result = Cutout.calc(new CLT_Laminate(laminat), input);
        StringWriter out = new StringWriter();
        CLT_CutoutTopComponent.writeRawData(out, result);
        String[] lines = out.toString().split("\\R");
        double[][] contour = result.getInput().getCutoutGeometry().getScaledComplexGeometry();
        assertArrayEquals(contour[1], numbers(lines[3]), 0.0);

        int header = 2 + contour.length + 3;
        assertEquals("alpha\tnxx\tnyy\tnxy\tnalpha\tmxx\tmyy\tmxy\tmalpha", lines[header]);
        assertEquals(result.getAlpha().length, lines.length - header - 1);
        assertArrayEquals(new double[]{result.getAlpha()[7], result.getNxx()[7], result.getNyy()[7], result.getNxy()[7], result.getNAlpha()[7],
            result.getMxx()[7], result.getMyy()[7], result.getMxy()[7], result.getMAlpha()[7]}, numbers(lines[header + 8]), 0.0);
    }

    private static double[] numbers(String line) {
        String[] columns = line.split("\t");
        double[] numbers = new double[columns.length];
        for (int i = 0; i < columns.length; i++) {
            numbers[i] = Double.parseDouble(columns[i]);
        }
        return numbers;
    }

    @Test
    public void snapshotIsAPng() throws Exception {
        File file = folder.newFile("bild.png");
        EventQueue.invokeAndWait(() -> {
            find(window, ChartPanel.class, null).get(0).setSize(600, 400);
            window.getLookup().lookup(SnapshotService.class).saveSnapshot(file);
        });
        try (InputStream in = new FileInputStream(file)) {
            assertArrayEquals(new byte[]{(byte) 0x89, 'P', 'N', 'G'}, in.readNBytes(4));
        }
    }

    @Test
    public void copyKeepsTheName() {
        data.setName("Mein Name");
        assertEquals("Mein Name", data.copy(laminat).getName());
    }
}
