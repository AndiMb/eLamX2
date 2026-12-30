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
package de.elamx.clt.calculation.lastplyfailureui;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_LastPlyFailureResult;
import de.elamx.clt.calculation.lastplyfailure.LastPlyFailureInput;
import de.elamx.clt.calculation.lastplyfailureui.batchrun.LastPlyFailureOutputWriterServiceImpl;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.failure.Puck;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JTextField;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.xy.XYDataset;
import org.junit.Before;
import org.junit.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.util.NbBundle;

public class LastPlyFailureWindowTest {

    private final DefaultMaterial material = material();
    private final Laminat laminat = new Laminat("l", "Laminat", false);
    private final LastPlyFailureModuleData data = new LastPlyFailureModuleData(laminat);
    private final LastPlyFailureInput input = data.getLastPlyFailureInput();
    private CLT_LastPlyFailureTopComponent window;

    private static DefaultMaterial material() {
        DefaultMaterial material = new DefaultMaterial("m", "M", 132700.0, 9300.0, 0.28, 4600.0, 0.0, false);
        material.putAdditionalValue(Puck.PSPD, 0.3);
        material.putAdditionalValue(Puck.PSPZ, 0.35);
        material.putAdditionalValue(Puck.A0, 0.5);
        material.putAdditionalValue(Puck.LAMBDA_MIN, 0.5);
        material.setRParTen(2000.0);
        material.setRParCom(1500.0);
        material.setRNorTen(60.0);
        material.setRNorCom(200.0);
        material.setRShear(90.0);
        material.setAlphaTNor(30.0e-6);
        material.setBetaNor(2.0e-3);
        return material;
    }

    @Before
    public void setUp() throws Exception {
        FileObject file = FileUtil.createMemoryFileSystem().getRoot().createData("puck");
        file.setAttribute("displayName", "Puck");
        file.setAttribute("description", "");
        for (String color : new String[]{"color.r", "color.g", "color.b"}) {
            file.setAttribute(color, "0.5");
        }
        Puck puck = new Puck(file);
        // Vorgaben gleich den Kennwerten: So hängt der Vergleich nicht daran, welche der Rechenkern nimmt.
        for (String key : material.getAdditionalValueKeySet()) {
            DefaultMaterial.putDefaultAdditionlValue(key, material.getAdditionalValue(key), key, key, "", 0.0, 1.0);
        }
        for (double angle : new double[]{0.0, 45.0, -45.0, 90.0}) {
            laminat.addLayer(new DataLayer("" + angle, "", material, angle, 0.125, puck));
        }
        laminat.setSymmetric(true);
        input.getLoad().setN_x(100.0);
        input.getLoad().setM_y(3.0);
    }

    private CLT_LastPlyFailureResult direct() {
        return CLT_Calculator.determineValuesLastPlyFailure(new CLT_Laminate(laminat), input.getLoad(), input.getStrain(),
                input.isUseStrains(), input.getDegradationFactor(), input.getEpsilon_crit(), input.getJ_a(), input.isDegradeAllOnFibreFailure());
    }

    @Test
    public void calculatesWithTheInputsAtTheStart() {
        LastPlyFailureCalculation calculation = new LastPlyFailureCalculation(laminat, input);
        Double[] expected = direct().getRf_min();
        assertTrue(expected.length > 1);

        material.setEpar(1.0);
        material.setRNorTen(1.0);
        laminat.getOriginalLayers().get(0).setAngle(30.0);
        input.getLoad().setN_x(7.0);
        input.setJ_a(9.0);
        assertArrayEquals(expected, calculation.call().getRf_min());
    }

    @Test
    public void considersTheOffsetAndTheDirectionOfTheLaminate() {
        laminat.setSymmetric(false);
        laminat.setInvertZ(true);
        laminat.setOffset(0.8);
        assertArrayEquals(direct().getRf_min(), new LastPlyFailureCalculation(laminat, input).call().getRf_min());
    }

    @SuppressWarnings("unchecked")
    private static <T extends Component> T find(Container parent, Class<T> type, String text) {
        for (Component c : parent.getComponents()) {
            if (type.isInstance(c) && (text == null || text.equals(((JButton) c).getText()))) {
                return (T) c;
            }
            T found = c instanceof Container ? find((Container) c, type, text) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private JButton button() {
        return find(window, JButton.class, NbBundle.getMessage(CLT_LastPlyFailureTopComponent.class, "CLT_LastPlyFailureTopComponent.calculationButton.text"));
    }

    private JTable table() {
        return find(window, JTable.class, null);
    }

    private void calculate() throws Exception {
        CountDownLatch shown = new CountDownLatch(1);
        EventQueue.invokeAndWait(() -> {
            table().getModel().addTableModelListener(e -> {
                if (table().getRowCount() > 0) {
                    shown.countDown();
                }
            });
            button().doClick();
        });
        assertTrue(shown.await(60, TimeUnit.SECONDS));
    }

    @Test
    public void resultDisappearsWithEveryChangeOfTheLaminate() throws Exception {
        EventQueue.invokeAndWait(() -> window = new CLT_LastPlyFailureTopComponent(data));
        calculate();
        EventQueue.invokeAndWait(() -> {
            assertEquals(16, table().getRowCount());
            assertTrue(button().isEnabled());
            laminat.getOriginalLayers().get(0).setAngle(30.0);
            assertEquals(0, table().getRowCount());
        });

        // Auch ein erst später gewählter Werkstoff wird beobachtet.
        DefaultMaterial second = material();
        EventQueue.invokeAndWait(() -> laminat.getOriginalLayers().get(1).setMaterial(second));
        calculate();
        EventQueue.invokeAndWait(() -> {
            second.setRParTen(10.0);
            assertEquals(0, table().getRowCount());
        });
    }

    @Test
    public void changeAndCloseDiscardTheRunningCalculation() throws Exception {
        EventQueue.invokeAndWait(() -> {
            window = new CLT_LastPlyFailureTopComponent(data);
            button().doClick();
            assertTrue(!button().isEnabled());
            input.getLoad().setN_x(5.0);
            assertTrue(button().isEnabled());

            button().doClick();
            window.componentClosed();
            assertTrue(button().isEnabled());
        });
    }

    @Test
    public void temperatureMoistureAndSwitchReachTheCalculation() throws Exception {
        input.getLoad().setDeltaT(-40.0);
        double before = new LastPlyFailureCalculation(laminat, input).call().getRf_min()[0];
        EventQueue.invokeAndWait(() -> {
            window = new CLT_LastPlyFailureTopComponent(data);
            List<JFormattedTextField> fields = new ArrayList<>();
            collect(window, JFormattedTextField.class, fields);
            // ΔT steht schon im Feld, Δc ist das Feld danach
            int temperature = 0;
            while (((Number) fields.get(temperature).getValue()).doubleValue() != -40.0) {
                temperature++;
            }
            fields.get(temperature).setValue(-50.0);
            fields.get(temperature + 1).setValue(0.25);

            String text = NbBundle.getMessage(CLT_LastPlyFailureTopComponent.class, "CLT_LastPlyFailureTopComponent.keepHygrothermalConstantBox.text");
            List<JCheckBox> boxes = new ArrayList<>();
            collect(window, JCheckBox.class, boxes);
            JCheckBox box = boxes.stream().filter(b -> text.equals(b.getText())).findFirst().orElseThrow();
            assertFalse(box.isSelected());
            box.doClick();
        });
        assertEquals(-50.0, input.getLoad().getDeltaT(), 0.0);
        assertEquals(0.25, input.getLoad().getDeltaH(), 0.0);
        assertTrue(input.isKeepHygrothermalConstant());

        input.getLoad().setDeltaT(-40.0);
        input.getLoad().setDeltaH(0.0);
        assertTrue(Math.abs(before - new LastPlyFailureCalculation(laminat, input).call().getRf_min()[0]) > 0.01);
    }

    private static <T> void collect(Container parent, Class<T> type, List<T> found) {
        for (Component c : parent.getComponents()) {
            if (type.isInstance(c)) {
                found.add(type.cast(c));
            } else if (c instanceof Container) {
                collect((Container) c, type, found);
            }
        }
    }

    /** Ein Reservefaktor knapp unter 1 sieht weder im Fenster noch im Diagramm noch im Text erfüllt aus. */
    @Test
    public void neverShowsAFailedCheckAsFulfilled() throws Exception {
        double factor = direct().getRf_min()[0] / 0.9999998;
        input.getLoad().setN_x(100.0 * factor);
        input.getLoad().setM_y(3.0 * factor);
        EventQueue.invokeAndWait(() -> window = new CLT_LastPlyFailureTopComponent(data));
        calculate();
        EventQueue.invokeAndWait(() -> {
            List<JTextField> fields = new ArrayList<>();
            collect(window, JTextField.class, fields);
            List<String> texts = fields.stream().map(field -> field.getText().replace(',', '.')).toList();
            assertTrue(texts.toString(), texts.contains("0.9999998"));
            List<ChartPanel> charts = new ArrayList<>();
            collect(window, ChartPanel.class, charts);
            XYPlot plot = charts.get(0).getChart().getXYPlot();
            XYDataset dataset = plot.getDataset();
            String tip = plot.getRenderer().getToolTipGenerator(0, 0).generateToolTip(dataset, 0, 0).replace(',', '.');
            assertTrue(tip, tip.contains("0.9999998"));
        });
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new LastPlyFailureOutputWriterServiceImpl().writeResults(new PrintStream(out), data, new LastPlyFailureCalculation(laminat, input).call());
        assertTrue(out.toString().lines().anyMatch(line -> line.matches("RF Iteration: + 9\\.99999E-01")));
        assertTrue(out.toString().lines().anyMatch(line -> line.matches(".*er .* 9\\.99999E-01 +\\S+ +\\S+")));
    }

    /** Das Lastniveau geht nicht in die Rechnung ein, das muss bei den Ergebnissen stehen. */
    @Test
    public void tellsThatLoadLevelsAreNotApplied() throws Exception {
        assertFalse(text().contains("load level"));
        EventQueue.invokeAndWait(() -> {
            window = new CLT_LastPlyFailureTopComponent(data);
            List<JLabel> labels = new ArrayList<>();
            collect(window, JLabel.class, labels);
            JLabel notes = labels.stream().filter(label -> "notes".equals(label.getName())).findFirst().orElseThrow();
            assertFalse(notes.isVisible());
            laminat.getOriginalLayers().get(0).setCriterionLevel(1.5);
            assertTrue(notes.isVisible());
            laminat.getOriginalLayers().get(0).setCriterionLevel(1.0);
            assertFalse(notes.isVisible());
            // Ohne zweites Kriterium zählt dessen Lastniveau nicht
            laminat.getOriginalLayers().get(0).setSecondCriterionLevel(1.5);
            assertFalse(notes.isVisible());
            laminat.getOriginalLayers().get(0).setSecondCriterion(laminat.getOriginalLayers().get(0).getCriterion());
            assertTrue(notes.isVisible());
        });
        assertTrue(text().contains("load level"));
    }

    private String text() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new LastPlyFailureOutputWriterServiceImpl().writeResults(new PrintStream(out), data, new LastPlyFailureCalculation(laminat, input).call());
        return out.toString();
    }
}
