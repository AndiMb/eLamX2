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
package de.elamx.clt.pressurevesselui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.pressurevessel.PressureVesselInput;
import de.elamx.clt.pressurevessel.Tube;
import de.elamx.clt.pressurevessel.TubeInput;
import de.elamx.clt.pressurevessel.TubeQuantity;
import de.elamx.clt.pressurevessel.optimization.MinimalReserveFactorImplementation;
import de.elamx.clt.pressurevessel.optimization.TubeReserveFactorImplementation;
import de.elamx.clt.pressurevesselui.services.ConstraintDefintionServiceImpl;
import de.elamx.clt.pressurevesselui.services.TubeConstraintService;
import de.elamx.clt.pressurevesselui.services.TubeModuleDataGenerator;
import de.elamx.core.ELamXDecimalFormat;
import de.elamx.core.GlobalProperties;
import de.elamx.core.RawDataExportService;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Material;
import de.elamx.laminate.failure.Puck;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringWriter;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.Before;
import org.junit.Test;
import org.openide.nodes.Node;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

public class TubeWindowTest {

    private final Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Laminat", false);
    private final PressureVesselModuleData data = new PressureVesselModuleData(laminat, new PressureVesselInput());
    private CLT_PressureVesselTopComponent window;

    @Before
    public void setUp() throws Exception {
        for (String key : new String[]{Puck.PSPD, Puck.PSPZ, Puck.A0, Puck.LAMBDA_MIN}) {
            Material.putDefaultAdditionlValue(key, 0.5, key, key, key, 0.0, 1.0);
        }
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "Mat", 181000.0, 10300.0, 0.28, 7170.0, 1.6E-9, false);
        material.setRParTen(1500.0);
        material.setRParCom(1500.0);
        material.setRNorTen(40.0);
        material.setRNorCom(246.0);
        material.setRShear(68.0);
        material.putAdditionalValue(Puck.PSPD, 0.3);
        material.putAdditionalValue(Puck.PSPZ, 0.35);
        material.putAdditionalValue(Puck.A0, 0.5);
        material.putAdditionalValue(Puck.LAMBDA_MIN, 0.5);
        for (double angle : new double[]{45.0, -45.0, 0.0, 90.0}) {
            laminat.addLayer(new DataLayer(UUID.randomUUID().toString(), "Lage", material, angle, 0.125));
        }
        laminat.setSymmetric(true);
        data.getPressureVesselInput().setRadius(50.0);
        data.getPressureVesselInput().setPressure(1.0);
        data.setName("Rohr");
    }

    private void open() throws Exception {
        EventQueue.invokeAndWait(() -> window = new CLT_PressureVesselTopComponent(data));
    }

    private void addLoads() {
        PressureVesselInput input = data.getPressureVesselInput();
        input.setPressure(0.0);
        input.getTube().set(TubeQuantity.AXIAL_FORCE, -20000.0);
        input.getTube().set(TubeQuantity.BENDING_MOMENT, 1.0E6);
        input.getTube().set(TubeQuantity.TORQUE, 5.0E5);
        input.getTube().set(TubeQuantity.LENGTH, 1000.0);
    }

    private static <T extends Component> T find(Container parent, Class<T> type, String name) {
        for (Component c : parent.getComponents()) {
            if (type.isInstance(c) && name.equals(c.getName())) {
                return type.cast(c);
            }
            T found = c instanceof Container container ? find(container, type, name) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private String export() throws Exception {
        StringWriter writer = new StringWriter();
        window.getLookup().lookup(RawDataExportService.class).export(writer);
        return writer.toString();
    }

    private Element store() throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element element = doc.createElement("laminate");
        laminat.getLookup().add(data);
        new LoadSaveLaminateHookImpl().store(doc, element, laminat);
        return element;
    }

    private static PressureVesselModuleData load(Element element) {
        Laminat other = new Laminat(UUID.randomUUID().toString(), "Laminat", false);
        new LoadSaveLaminateHookImpl().load(element, other);
        return other.getLookup().lookup(PressureVesselModuleData.class);
    }

    @Test
    public void vesselLooksAndIsStoredAsBefore() throws Exception {
        open();
        assertFalse(find(window, JToggleButton.class, "tube").isSelected());
        assertFalse(find(window, JComboBox.class, "side").isVisible());
        assertFalse(export().contains("tube."));
        Element element = store();
        assertEquals(1, element.getChildNodes().getLength());
        Element vessel = (Element) element.getFirstChild();
        assertEquals("pressurevessel", vessel.getTagName());
        assertEquals(3, vessel.getChildNodes().getLength());
        assertFalse(load(element).getPressureVesselInput().getTube().isUsed());
    }

    @Test
    public void tubeIsStoredAndLoaded() throws Exception {
        addLoads();
        data.getPressureVesselInput().setPressure(-0.01);
        data.getPressureVesselInput().setRadiusType(PressureVesselInput.RADIUSTYPE_OUTER);
        data.getPressureVesselInput().getTube().setEndCaps(false);
        Element element = store();
        assertEquals(0, element.getElementsByTagName("pressurevessel").getLength());
        PressureVesselModuleData loaded = load(element);
        PressureVesselInput input = loaded.getPressureVesselInput();
        assertEquals("Rohr", loaded.getName());
        assertEquals(-0.01, input.getPressure(), 0.0);
        assertEquals(50.0, input.getRadius(), 0.0);
        assertEquals(PressureVesselInput.RADIUSTYPE_OUTER, input.getRadiusType());
        for (TubeQuantity quantity : TubeQuantity.values()) {
            assertEquals(data.getPressureVesselInput().getTube().get(quantity), input.getTube().get(quantity), 0.0);
        }
        assertFalse(input.getTube().isEndCaps());
        element.getElementsByTagName("length").item(0).setTextContent("-1");
        assertThrows(IllegalArgumentException.class, () -> load(element));
    }

    /** Eine nicht angegebene Länge bleibt beim Speichern offen. */
    @Test
    public void missingLengthStaysMissing() throws Exception {
        data.getPressureVesselInput().getTube().set(TubeQuantity.TORQUE, 3.0);
        assertTrue(Double.isNaN(load(store()).getPressureVesselInput().getTube().get(TubeQuantity.LENGTH)));
    }

    @Test
    public void showsBothSidesOfTheBending() throws Exception {
        addLoads();
        open();
        EventQueue.invokeAndWait(() -> {
            assertTrue(find(window, JToggleButton.class, "tube").isSelected());
            assertEquals(3, find(window, JTable.class, "shares").getRowCount());
            assertTrue(find(window, JLabel.class, "critical").getText().startsWith(find(window, JLabel.class, "buckling").getText()));
        });
        JComboBox<?> side = find(window, JComboBox.class, "side");
        assertTrue(side.isVisible());
        String first = export();
        assertTrue(first.contains("tube.rf_buckling"));
        EventQueue.invokeAndWait(() -> side.setSelectedIndex(1 - side.getSelectedIndex()));
        assertFalse(first.equals(export()));
        EventQueue.invokeAndWait(() -> data.getPressureVesselInput().getTube().set(TubeQuantity.BENDING_MOMENT, 0.0));
        assertFalse(side.isVisible());
        assertEquals(2, find(window, JTable.class, "shares").getRowCount());
    }

    /** Änderungen im Fenster rechnen neu, Außendruck klappt die Länge auf. */
    @Test
    public void reactsToInput() throws Exception {
        open();
        EventQueue.invokeAndWait(() -> {
            data.getPressureVesselInput().setPressure(-0.01);
            assertTrue(find(window, JToggleButton.class, "tube").isSelected());
            assertEquals("–", find(window, JLabel.class, "buckling").getText());
            data.getPressureVesselInput().getTube().set(TubeQuantity.LENGTH, 1000.0);
            String capped = find(window, JLabel.class, "buckling").getText();
            assertFalse("–".equals(capped));
            find(window, JCheckBox.class, "endCaps").doClick(0);
            assertFalse(capped.equals(find(window, JLabel.class, "buckling").getText()));
            // Kein Ergebnis bei unmöglichem Radius
            data.getPressureVesselInput().setRadius(0.3);
            assertEquals(" ", find(window, JLabel.class, "critical").getText());
            assertEquals(0, find(window, JTable.class, "shares").getRowCount());
        });
    }

    @Test
    public void batchPrintsOnlyTubes() throws Exception {
        laminat.getLookup().add(data);
        assertEquals("", batch(List.of()));
        addLoads();
        String text = batch(List.of());
        assertTrue(text, text.contains("*TUBE*") && text.contains("Rohr") && text.contains("tube.rf_strength"));
        data.getPressureVesselInput().setRadius(0.3);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertEquals(1, new TubeBatchRunService().performBatchTasksAndOutput(laminat, new PrintStream(out), null, "").size());
    }

    private String batch(List<String> unsolved) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertEquals(unsolved, new TubeBatchRunService().performBatchTasksAndOutput(laminat, new PrintStream(out, true, StandardCharsets.UTF_8), null, ""));
        return out.toString(StandardCharsets.UTF_8);
    }

    /** Ältere Versionen kennen die Klasse nicht und übergehen die Optimierung. Als Drucktank läse sie niemand richtig. */
    @Test
    public void constraintKeepsAllInputs() throws Exception {
        addLoads();
        PressureVesselInput input = data.getPressureVesselInput();
        input.setPressure(-0.5);
        input.getTube().setEndCaps(false);
        TubeReserveFactorImplementation constraint = new TubeReserveFactorImplementation(input);
        Element element = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument().createElement("minimalReserverFactorCalculator");
        TubeModuleDataGenerator generator = new TubeModuleDataGenerator();
        generator.store(element.getOwnerDocument(), element, constraint);
        assertEquals(0, element.getElementsByTagName("pressure").getLength());

        TubeReserveFactorImplementation loaded = (TubeReserveFactorImplementation) generator.load(element);
        assertEquals(constraint.getHtmlString(), loaded.getHtmlString());
        assertFalse(loaded.getInput().getTube().isEndCaps());
        for (TubeQuantity quantity : TubeQuantity.values()) {
            assertEquals(input.getTube().get(quantity), loaded.getInput().getTube().get(quantity), 0.0);
        }
        assertTrue(generator.generateELamXModuleData(laminat, loaded));
        assertEquals(1000.0, laminat.getLookup().lookup(PressureVesselModuleData.class).getPressureVesselInput().getTube().get(TubeQuantity.LENGTH), 0.0);
    }

    @Test
    public void constraintIsEditedInTheProperties() throws Exception {
        Node node = new TubeConstraintService().getNewNode();
        TubeReserveFactorImplementation constraint = node.getLookup().lookup(TubeReserveFactorImplementation.class);
        int found = 0;
        for (Node.Property<?> property : node.getPropertySets()[0].getProperties()) {
            assertFalse(property.getDisplayName().contains("InputPanel"));
            for (TubeQuantity quantity : TubeQuantity.values()) {
                if (quantity.name().equals(property.getName())) {
                    @SuppressWarnings("unchecked")
                    Node.Property<Double> value = (Node.Property<Double>) property;
                    value.setValue(7.0);
                    assertEquals(7.0, constraint.getInput().getTube().get(quantity), 0.0);
                    assertThrows(IllegalArgumentException.class, () -> value.setValue(Double.NaN));
                    found++;
                }
            }
        }
        assertEquals(TubeQuantity.values().length, found);
    }

    /** Die Nebenbedingung für Drucktanks kennt keine Länge und sagt, wenn das Beulen fehlt. */
    @Test
    public void vesselConstraintNamesTheMissingBuckling() {
        Node node = new ConstraintDefintionServiceImpl().getNewNode();
        PressureVesselInput input = node.getLookup().lookup(MinimalReserveFactorImplementation.class).getInput();
        input.setPressure(1.0);
        String name = node.getDisplayName();
        input.setPressure(-1.0);
        assertTrue(node.getDisplayName(), node.getDisplayName().startsWith(name + " "));
    }

    /** Ohne Last ist der Reservefaktor unendlich; das Feld zeigte eine Zahl mit 309 Stellen und die Lage 0. */
    @Test
    public void noLoadGivesAnInfiniteReserveFactor() throws Exception {
        data.getPressureVesselInput().setPressure(0.0);
        open();
        EventQueue.invokeAndWait(() -> {
            assertEquals("\u221e", find(window, JLabel.class, "critical").getText());
            assertEquals("\u221e", find(window, JLabel.class, "strength").getText());
        });
        assertFalse(export().contains("E308"));
    }

    /** Eine Auslastung knapp über 1 sieht nicht erfüllt aus, auch nicht mit „Abrunden“. */
    @Test
    public void utilizationIsNeverRoundedOntoTheLimit() throws Exception {
        addLoads();
        TubeInput tube = data.getPressureVesselInput().getTube();
        tube.set(TubeQuantity.BENDING_MOMENT, 0.0);
        tube.set(TubeQuantity.TORQUE, 0.0);
        double ratio = 1.0 / Tube.calc(new CLT_Laminate(laminat), data.getPressureVesselInput()).bucklingReserveFactor();
        tube.set(TubeQuantity.AXIAL_FORCE, -20000.0 * 1.0004 / ratio);
        ELamXDecimalFormat format = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_RESERVE_FACTOR);
        try {
            for (RoundingMode mode : new RoundingMode[]{RoundingMode.HALF_EVEN, RoundingMode.DOWN}) {
                format.setRoundingMode(mode);
                open();
                assertEquals("1.0004", find(window, JTable.class, "shares").getValueAt(0, 5).toString().replace(',', '.'));
                assertTrue(find(window, JLabel.class, "buckling").getText().replace(',', '.').startsWith("0.999"));
            }
        } finally {
            format.setRoundingMode(RoundingMode.HALF_EVEN);
        }
    }
}
