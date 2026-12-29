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
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import de.elamx.laminate.eLamXLookup;
import de.elamx.micromechanics.Fiber;
import de.elamx.micromechanics.Matrix;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.io.IOException;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.JComboBox;
import javax.swing.JTable;
import org.jfree.chart.ChartPanel;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.openide.filesystems.FileUtil;
import org.openide.util.Exceptions;

public class MicroMechanicsWindowTest {

    private final Locale locale = Locale.getDefault();
    private Fiber soft;
    private Fiber stiff;
    private Matrix matrix;
    private MicroMechanicsTopComponent window;

    @Before
    public void setUp() throws Exception {
        // Ohne Projektdatei nimmt der Lookup nichts auf.
        if (eLamXLookup.getDefault().getFileObject() == null) {
            eLamXLookup.getDefault().setFileObject(FileUtil.createMemoryFileSystem().getRoot().createData("project", "txt"));
        }
        soft = new Fiber("a", "a", 70000.0, 70000.0, 0.2, 29000.0, 0.0, true);
        stiff = new Fiber("b", "b", 230000.0, 15000.0, 0.2, 50000.0, 0.0, true);
        matrix = new Matrix("m", "m", 3000.0, 0.35, 0.0, true);
        EventQueue.invokeAndWait(() -> {
            window = new MicroMechanicsTopComponent();
            window.componentOpened();
            JTable models = all(window, JTable.class).get(0);
            models.getModel().setValueAt(true, 0, 2);
        });
    }

    @After
    public void tearDown() {
        eLamXLookup.getDefault().remove(soft);
        eLamXLookup.getDefault().remove(stiff);
        eLamXLookup.getDefault().remove(matrix);
        Locale.setDefault(locale);
    }

    private static <T extends Component> List<T> all(Container parent, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component c : parent.getComponents()) {
            if (type.isInstance(c)) {
                found.add(type.cast(c));
            } else if (c instanceof Container) {
                found.addAll(all((Container) c, type));
            }
        }
        return found;
    }

    /** E parallel bei 100 % Fasern */
    private double shown() {
        return all(window, ChartPanel.class).get(0).getChart().getXYPlot().getDataset().getYValue(0, 100);
    }

    private JComboBox<?> fibers() {
        for (JComboBox<?> box : all(window, JComboBox.class)) {
            if (box.getSelectedItem() instanceof Fiber) {
                return box;
            }
        }
        throw new AssertionError();
    }

    @Test
    public void chartFollowsTheChosenFibre() throws Exception {
        EventQueue.invokeAndWait(() -> {
            assertEquals(70000.0, shown(), 1e-6);
            fibers().setSelectedItem(stiff);
            assertEquals(230000.0, shown(), 1e-6);
        });
    }

    @Test
    public void reopenedWindowFollowsChanges() throws Exception {
        EventQueue.invokeAndWait(() -> {
            fibers().setSelectedItem(stiff);
            window.componentClosed();
            window.componentOpened();
            assertSame(stiff, fibers().getSelectedItem());
            stiff.setEpar(200000.0);
            assertEquals(200000.0, shown(), 1e-6);
        });
    }

    @Test
    public void exportWritesFullPrecisionWithPoint() throws Exception {
        Locale.setDefault(Locale.GERMANY);
        XYSeries series = new XYSeries("Mischungsregel");
        series.add(1, 12345.678912345);
        StringWriter out = new StringWriter();
        MicroMechanicsTopComponent.writeRawData(out, new XYSeriesCollection(series));
        assertEquals(String.format("Phi [%%]\tMischungsregel%n1.0\t12345.678912345%n"), out.toString());
    }

    @Test
    public void exportWithoutCurvesGivesAMessage() {
        StringWriter out = new StringWriter();
        IOException ex = assertThrows(IOException.class, () -> MicroMechanicsTopComponent.writeRawData(out, new XYSeriesCollection()));
        assertNotEquals(null, Exceptions.findLocalizedMessage(ex));
        assertEquals("", out.toString());
    }
}
