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
package de.elamx.clt.plateui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.BucklingInput;
import de.elamx.clt.plate.Input;
import de.elamx.clt.plate.Mechanical.SurfaceLoad_const_full;
import de.elamx.clt.plateui.buckling.BucklingModuleData;
import de.elamx.clt.plateui.buckling.CLT_BucklingTopComponent;
import de.elamx.clt.plateui.deformation.CLT_DeformationTopComponent;
import de.elamx.clt.plateui.deformation.DeformationModuleData;
import de.elamx.clt.plateui.vibration.CLT_VibrationTopComponent;
import de.elamx.clt.plateui.vibration.VibrationModuleData;
import de.elamx.core.ELamXDecimalFormat;
import de.elamx.core.GlobalProperties;
import de.elamx.core.RawDataExportService;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Material;
import de.elamx.laminate.failure.Puck;
import de.elamx.laminate.modules.eLamXModuleData;
import de.elamx.clt.plateui.stiffenerui.StiffenerPanel;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.UIManager;
import org.junit.Before;
import org.junit.Test;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.windows.TopComponent;

/** Rechnet in den Fenstern und prüft, wann Ergebnisse verworfen werden. */
public class PlateWindowsTest {

    static final List<Integer> MESSAGES = new ArrayList<>();

    public static class Displayer extends DialogDisplayer {

        @Override
        public Object notify(NotifyDescriptor descriptor) {
            MESSAGES.add(descriptor.getMessageType());
            return NotifyDescriptor.OK_OPTION;
        }

        @Override
        public Dialog createDialog(DialogDescriptor descriptor) {
            throw new UnsupportedOperationException();
        }
    }

    private final Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Laminat", false);
    private TopComponent window;

    @Before
    public void setUp() throws Exception {
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "Mat", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        List<DataLayer> layers = new ArrayList<>();
        for (double angle : new double[]{0.0, 90.0, 0.0}) {
            layers.add(new DataLayer(UUID.randomUUID().toString(), "Lage", material, angle, 0.5));
        }
        laminat.addLayers(layers);
        EventQueue.invokeAndWait(MESSAGES::clear);
    }

    private static <T extends Component> void collect(Container parent, Class<T> type, List<T> found) {
        for (Component c : parent.getComponents()) {
            if (type.isInstance(c)) {
                found.add(type.cast(c));
            }
            if (c instanceof Container container) {
                collect(container, type, found);
            }
        }
    }

    /** Der Rechenknopf ist der einzige Knopf direkt im ControlPanel. */
    private JButton calculationButton() {
        List<JButton> buttons = new ArrayList<>();
        collect(window, JButton.class, buttons);
        return buttons.stream().filter(b -> b.getParent().getClass().getSimpleName().equals("ControlPanel")).findFirst().orElseThrow();
    }

    private void calculate(eLamXModuleData data) throws Exception {
        CountDownLatch finished = new CountDownLatch(1);
        EventQueue.invokeAndWait(() -> {
            data.addPropertyChangeListener("PROP_RESULT", evt -> finished.countDown());
            calculationButton().doClick(0);
        });
        assertTrue(finished.await(60, TimeUnit.SECONDS));
    }

    private void check(eLamXModuleData data, Input input, Supplier<TopComponent> open, Supplier<Object> result) throws Exception {
        EventQueue.invokeAndWait(() -> window = open.get());
        calculate(data);
        EventQueue.invokeAndWait(() -> {
            assertNotNull(result.get());
            assertTrue(calculationButton().isEnabled());
            assertNotNull(window.getLookup().lookup(RawDataExportService.class));
            laminat.setName("Neuer Name");
            assertNotNull(result.get());
            input.setLength(input.getLength() + 1.0);
            assertNull(result.get());
            assertNull(window.getLookup().lookup(RawDataExportService.class));
        });
        calculate(data);
        EventQueue.invokeAndWait(() -> {
            assertNotNull(result.get());
            laminat.getOriginalLayers().get(0).setAngle(45.0);
            assertNull(result.get());
        });
        calculate(data);
        EventQueue.invokeAndWait(() -> {
            assertNotNull(result.get());
            MESSAGES.clear();
            // Mit Legendre-Polynomen schwingt auch eine ganz freie Platte
            input.setAnsatz(Ansatz.BEAM);
            input.setBcx(3);
            input.setBcy(3);
            calculationButton().doClick(0);
            assertEquals(List.of(NotifyDescriptor.ERROR_MESSAGE), MESSAGES);
            assertTrue(calculationButton().isEnabled());
            assertNull(result.get());
        });
    }

    @Test
    public void buckling() throws Exception {
        BucklingModuleData data = new BucklingModuleData(laminat);
        data.getBucklingInput().setNx(-1.0);
        check(data, data.getBucklingInput(), () -> new CLT_BucklingTopComponent(data), data::getResult);
    }

    /** Die Warnung vor zu wenigen Termen steht mit Symbol am Ergebnis und verschwindet mit genug Termen. */
    @Test
    public void warnsAboutTooFewTerms() throws Exception {
        BucklingModuleData data = new BucklingModuleData(laminat);
        BucklingInput input = data.getBucklingInput();
        input.setNxy(1.0);
        input.setLength(3.0 * input.getWidth());
        input.setAnsatz(Ansatz.LEGENDRE);
        input.setM(4);
        input.setN(4);
        EventQueue.invokeAndWait(() -> window = new CLT_BucklingTopComponent(data));
        calculate(data);
        EventQueue.invokeAndWait(() -> {
            assertTrue(data.getResult().isInaccurate());
            assertEquals(1, warnings());
            input.setM(20);
            input.setN(20);
        });
        calculate(data);
        EventQueue.invokeAndWait(() -> {
            assertFalse(data.getResult().isInaccurate());
            assertEquals(0, warnings());
        });
        // Mit Balken-Eigenformen nennt die Warnung den Ausweg
        EventQueue.invokeAndWait(() -> {
            laminat.getOriginalLayers().forEach(layer -> layer.setAngle(45.0));
            input.setNx(-1.0);
            input.setNxy(0.0);
            input.setLength(input.getWidth());
            input.setAnsatz(Ansatz.BEAM);
            input.setM(10);
            input.setN(10);
        });
        calculate(data);
        EventQueue.invokeAndWait(() -> {
            assertEquals(1, warnings());
            List<JLabel> labels = new ArrayList<>();
            collect(window, JLabel.class, labels);
            assertTrue(labels.stream().anyMatch(l -> l.getIcon() != null && l.getText().contains("Legendre")));
        });
    }

    private long warnings() {
        List<JLabel> labels = new ArrayList<>();
        collect(window, JLabel.class, labels);
        return labels.stream().filter(l -> l.getIcon() != null && l.getIcon() == UIManager.getIcon("OptionPane.warningIcon") && l.isVisible()).count();
    }

    @Test
    public void vibration() throws Exception {
        VibrationModuleData data = new VibrationModuleData(laminat);
        check(data, data.getVibrationInput(), () -> new CLT_VibrationTopComponent(data), data::getResult);
    }

    @Test
    public void deformation() throws Exception {
        DeformationModuleData data = new DeformationModuleData(laminat);
        check(data, data.getDeformationInput(), () -> new CLT_DeformationTopComponent(data), data::getResult);
    }

    @Test
    public void keepsTheSelectedEigenvector() throws Exception {
        BucklingModuleData data = new BucklingModuleData(laminat);
        data.getBucklingInput().setNx(-1.0);
        EventQueue.invokeAndWait(() -> window = new CLT_BucklingTopComponent(data));
        calculate(data);
        EventQueue.invokeAndWait(() -> {
            assertFalse(Double.isNaN(data.getResult().getRefinementChange()));
            eigenvalues().setSelectedIndex(2);
            data.getBucklingInput().setLength(300.0);
            assertEquals(0, eigenvalues().getItemCount());
        });
        calculate(data);
        EventQueue.invokeAndWait(() -> assertEquals(2, eigenvalues().getSelectedIndex()));
    }

    /** Die Auswahl der Ansatzfunktionen begrenzt die Terme und erreicht die Eingaben. */
    @Test
    public void shapeFunctionsLimitTheTerms() throws Exception {
        BucklingModuleData data = new BucklingModuleData(laminat);
        EventQueue.invokeAndWait(() -> {
            window = new CLT_BucklingTopComponent(data);
            List<AnsatzComboBox> boxes = new ArrayList<>();
            collect(window, AnsatzComboBox.class, boxes);
            assertEquals(Ansatz.LEGENDRE, boxes.get(0).getAnsatz());
            List<JSpinner> spinners = new ArrayList<>();
            collect(boxes.get(0).getParent(), JSpinner.class, spinners);
            assertEquals(2, spinners.size());
            assertEquals(Ansatz.LEGENDRE.getDefaultTerms(), spinners.get(0).getValue());
            spinners.get(0).setValue(28);
            assertEquals(28, data.getBucklingInput().getM());
            boxes.get(0).setSelectedItem(Ansatz.BEAM);
            assertEquals(Ansatz.BEAM, data.getBucklingInput().getAnsatz());
            assertEquals(20, data.getBucklingInput().getM());
            assertEquals(Ansatz.LEGENDRE.getDefaultTerms(), data.getBucklingInput().getN());
            List<JCheckBox> loads = new ArrayList<>();
            List<StiffenerPanel> stiffeners = new ArrayList<>();
            collect(window, StiffenerPanel.class, stiffeners);
            collect(stiffeners.get(0), JCheckBox.class, loads);
            assertTrue(loads.get(0).isSelected());
            loads.get(0).doClick(0);
            assertFalse(data.getBucklingInput().isStiffenerLoad());
        });
    }

    @SuppressWarnings("rawtypes")
    private JComboBox eigenvalues() {
        List<JComboBox> boxes = new ArrayList<>();
        collect(window, JComboBox.class, boxes);
        return boxes.stream().filter(b -> b.getParent().getClass().getSimpleName().equals("ResultPanel")).findFirst().orElseThrow();
    }

    /** Ein Eigenwert knapp unter 1 heißt, dass die Platte beult. */
    @Test
    public void eigenvalueIsNeverRoundedOntoTheLimit() throws Exception {
        BucklingModuleData data = new BucklingModuleData(laminat);
        data.getBucklingInput().setNx(-1.0);
        EventQueue.invokeAndWait(() -> window = new CLT_BucklingTopComponent(data));
        calculate(data);
        EventQueue.invokeAndWait(() -> data.getBucklingInput().setNx(-data.getResult().getEigenvalues_()[0] / 0.99996));
        calculate(data);
        EventQueue.invokeAndWait(() -> assertEquals("1. 0.99996", eigenvalues().getItemAt(0).toString().replace(',', '.')));
    }

    /** Der kleinste Reservefaktor einer Lage steht im Format der Reservefaktoren, nicht der Spannungen. */
    @Test
    public void reserveFactorOfTheDeformedPlate() throws Exception {
        for (String key : new String[]{Puck.PSPD, Puck.PSPZ, Puck.A0, Puck.LAMBDA_MIN}) {
            Material.putDefaultAdditionlValue(key, 0.5, key, key, key, 0.0, 1.0);
        }
        DefaultMaterial material = (DefaultMaterial) laminat.getOriginalLayers().get(0).getMaterial();
        material.putAdditionalValue(Puck.PSPD, 0.3);
        material.putAdditionalValue(Puck.PSPZ, 0.35);
        material.putAdditionalValue(Puck.A0, 0.5);
        material.putAdditionalValue(Puck.LAMBDA_MIN, 0.5);
        material.setRParTen(1500.0);
        material.setRParCom(1500.0);
        material.setRNorTen(40.0);
        material.setRNorCom(246.0);
        material.setRShear(68.0);
        DeformationModuleData data = new DeformationModuleData(laminat);
        SurfaceLoad_const_full load = new SurfaceLoad_const_full("q", 0.01);
        data.getDeformationInput().addLoad(load);
        ELamXDecimalFormat format = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_RESERVE_FACTOR);
        String pattern = format.toPattern();
        try {
            format.applyPattern("0.0000000000");
            EventQueue.invokeAndWait(() -> window = new CLT_DeformationTopComponent(data));
            calculate(data);
            double[] smallest = new double[1];
            EventQueue.invokeAndWait(() -> smallest[0] = Double.parseDouble(smallestReserveFactor()));
            format.applyPattern("0.0#");
            EventQueue.invokeAndWait(() -> load.setForce(0.01 * smallest[0] / 0.9996));
            calculate(data);
            EventQueue.invokeAndWait(() -> assertEquals("0.9996", smallestReserveFactor()));
        } finally {
            format.applyPattern(pattern);
        }
    }

    private String smallestReserveFactor() {
        List<JComboBox> boxes = new ArrayList<>();
        collect(window, JComboBox.class, boxes);
        boxes.stream().filter(box -> box.getItemCount() == 8).findFirst().get().setSelectedIndex(7);
        List<JLabel> labels = new ArrayList<>();
        collect(window, JLabel.class, labels);
        // Bei der einen Lage sind nur der kleinste und der größte Wert Zahlen
        return labels.stream().map(label -> label.getText().replace(',', '.')).filter(text -> text.matches("\\d+\\.\\d+"))
                .min(Comparator.comparingDouble(Double::parseDouble)).get();
    }
}
