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
package de.elamx.micromechanicsui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import de.elamx.core.RawDataExportService;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.micromechanics.Fiber;
import de.elamx.micromechanics.Matrix;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.io.IOException;
import java.io.StringWriter;
import java.util.List;
import java.util.UUID;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.openide.filesystems.FileUtil;

public class PlyThicknessInputTest {

    @Before
    public void setUp() throws Exception {
        if (eLamXLookup.getDefault().getFileObject() == null) {
            eLamXLookup.getDefault().setFileObject(FileUtil.createMemoryFileSystem().getRoot().createData("project", "txt"));
        }
    }

    @After
    public void tearDown() throws Exception {
        EventQueue.invokeAndWait(eLamXLookup.getDefault()::clear);
    }

    @Test
    public void missingOrStrangeDensitiesGiveNoThickness() {
        PlyInput input = new PlyInput();
        assertNull(input.calculate());
        // 1,79 g/cm³ ohne Umrechnung eingegeben: Kein Ergebnis statt einer Dicke nahe null
        for (double wrong : new double[]{1.79, 1790.0, 0.0, Double.NaN}) {
            input.setDensities(wrong, 1.3E-9);
            assertNull(input.calculate());
            assertFalse(input.isUsable());
            assertEquals(1, input.getNotes().size());
        }
        input.setDensities(1.79E-9, 1.3E-9);
        assertEquals(0.130363, input.calculate().thickness(), 1.0E-6);
        assertTrue(input.isUsable());
    }

    @Test
    public void unusableFractionsAreNotTakenOver() {
        PlyInput input = new PlyInput();
        input.setDensities(1.79E-9, 1.3E-9);
        input.setFromPhi(true);
        input.set(PlyQuantity.PHI, 76.0);
        assertTrue(input.isUsable());
        assertEquals(2, input.getNotes().size());
        input.set(PlyQuantity.PHI, 90.7);
        assertFalse(input.isUsable());
        assertFalse(PlyQuantity.PHI.isAllowed(0.0) || PlyQuantity.PHI.isAllowed(100.0) || PlyQuantity.AREAL_WEIGHT.isAllowed(0.0)
                || PlyQuantity.RESIN_CONTENT.isAllowed(100.0));
    }

    @Test
    public void onlyLayersOfTheMaterialGetTheThickness() {
        DefaultMaterial first = new DefaultMaterial(UUID.randomUUID().toString(), "A", 1.0E5, 1.0E4, 0.3, 5000.0, 0.0, false);
        DefaultMaterial second = new DefaultMaterial(UUID.randomUUID().toString(), "B", 7.0E4, 7.0E4, 0.05, 5000.0, 0.0, false);
        Laminat laminate = new Laminat(UUID.randomUUID().toString(), "L", false);
        laminate.addLayer(new DataLayer(UUID.randomUUID().toString(), "", first, 0.0, 0.1));
        laminate.addLayer(new DataLayer(UUID.randomUUID().toString(), "", second, 0.0, 0.2));
        laminate.addLayer(new DataLayer(UUID.randomUUID().toString(), "", first, 90.0, 0.1));
        PlyTakeOver.setThickness(PlyTakeOver.getLayers(laminate, first), 0.13);
        assertEquals(List.of(0.13, 0.2, 0.13), laminate.getOriginalLayers().stream().map(DataLayer::getThickness).toList());
        // Ohne mikromechanisches Material sind keine Dichten bekannt
        assertNull(PlyThicknessDialog.createInput(laminate.getOriginalLayers()).calculate());
    }

    @Test
    public void windowUsesTheChosenFibre() throws Exception {
        Fiber fiber = new Fiber("f", "f", 230000.0, 15000.0, 0.2, 50000.0, 1.79E-9, true);
        new Matrix("m", "m", 3000.0, 0.35, 1.3E-9, true);
        EventQueue.invokeAndWait(() -> {
            MicroMechanicsTopComponent window = new MicroMechanicsTopComponent();
            window.componentOpened();
            JLabel thickness = (JLabel) find(window, "thickness");
            assertTrue(thickness.getText(), thickness.getText().contains("13"));
            RawDataExportService export = window.getLookup().lookup(RawDataExportService.class);
            // Unbenutzt ändert der Rechner den Export nicht
            StringWriter writer = new StringWriter();
            String message = null;
            try {
                export.export(writer);
            } catch (IOException ex) {
                message = ex.toString();
            }
            assertNotNull(message);

            JFormattedTextField field = (JFormattedTextField) find(window, "FIBRE_DENSITY");
            field.setValue(1.77E-9);
            ((javax.swing.AbstractButton) button(window)).doClick();
            assertEquals(1.77E-9, ((Number) field.getValue()).doubleValue(), 0.0);
            try {
                export.export(writer);
            } catch (IOException ex) {
                throw new AssertionError(ex);
            }
            assertTrue(writer.toString(), writer.toString().contains("ply.thickness") && writer.toString().contains("0.13120"));
            fiber.setRho(1.9E-9);
            assertEquals(1.9E-9, ((Number) field.getValue()).doubleValue(), 0.0);
            window.componentClosed();
        });
    }

    private static Component button(Container parent) {
        for (Component child : parent.getComponents()) {
            Component found = child instanceof javax.swing.JRadioButton radio && !radio.isSelected() ? radio : child instanceof Container c ? button(c) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static Component find(Container parent, String name) {
        for (Component child : parent.getComponents()) {
            Component found = name.equals(child.getName()) ? child : child instanceof Container c ? find(c, name) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
