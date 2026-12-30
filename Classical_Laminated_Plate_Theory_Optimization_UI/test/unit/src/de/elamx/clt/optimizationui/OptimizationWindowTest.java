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
package de.elamx.clt.optimizationui;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.optimization.OptimizationInput;
import de.elamx.clt.optimization.Optimizer;
import de.elamx.clt.optimization.sda.SequentialDecisionApproach;
import de.elamx.core.GlobalProperties;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.laminate.failure.Puck;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dialog;
import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.Range;
import org.jfree.data.general.DatasetUtils;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.WizardValidationException;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.util.NbBundle;

public class OptimizationWindowTest {

    /** Meldet ein Laminat mit einer Lage und wartet dann auf {@link #release}. */
    private static class WaitingOptimizer extends Optimizer {

        final CountDownLatch reported;
        final CountDownLatch release;
        final CountDownLatch ended;
        final RuntimeException failure;

        WaitingOptimizer(OptimizationInput input, CountDownLatch reported, CountDownLatch release, CountDownLatch ended, RuntimeException failure) {
            super("Test", input);
            this.reported = reported;
            this.release = release;
            this.ended = ended;
            this.failure = failure;
        }

        @Override
        public Laminat internalOptimize() {
            Laminat laminat = new Laminat("best", "best", false);
            laminat.addLayer(new DataLayer("", "", input.getMaterial(), 30.0, input.getThickness(), input.getCriterion()));
            result.setNewResults(laminat, 5, 5, 1.5);
            reported.countDown();
            try {
                // Wie ein Optimierer, der den Abbruch nicht bemerkt.
                while (true) {
                    try {
                        release.await(30, TimeUnit.SECONDS);
                        break;
                    } catch (InterruptedException ex) {
                        // weiter
                    }
                }
                if (failure != null) {
                    throw failure;
                }
                return laminat;
            } finally {
                ended.countDown();
            }
        }

        @Override
        public Optimizer getInstance(OptimizationInput input) {
            return new WaitingOptimizer(input, reported, release, ended, failure);
        }

        @Override
        public boolean onlySymmetricLaminates() {
            return false;
        }
    }

    /** Merkt sich die Meldungen, statt sie zu zeigen; angemeldet in META-INF/services. */
    public static class RecordingDialogs extends DialogDisplayer {

        static final List<Object> MESSAGES = new CopyOnWriteArrayList<>();

        @Override
        public Object notify(NotifyDescriptor descriptor) {
            MESSAGES.add(descriptor.getMessage());
            return NotifyDescriptor.OK_OPTION;
        }

        @Override
        public void notifyLater(NotifyDescriptor descriptor) {
            notify(descriptor);
        }

        @Override
        public Dialog createDialog(DialogDescriptor descriptor) {
            throw new UnsupportedOperationException();
        }
    }

    private final DefaultMaterial material = new DefaultMaterial("m", "M", 132700.0, 9300.0, 0.28, 4600.0, 0.0, false);
    private final CountDownLatch reported = new CountDownLatch(1);
    private final CountDownLatch release = new CountDownLatch(1);
    private final CountDownLatch ended = new CountDownLatch(1);
    private OptimizationModuleData data;
    private OptimizationTopComponent window;

    @Before
    public void setUp() throws Exception {
        FileObject file = FileUtil.createMemoryFileSystem().getRoot().createData("puck");
        file.setAttribute("displayName", "Puck");
        file.setAttribute("description", "");
        for (String color : new String[]{"color.r", "color.g", "color.b"}) {
            file.setAttribute(color, "0.5");
        }
        // Ohne Projektdatei nimmt der Lookup nichts auf.
        if (eLamXLookup.getDefault().getFileObject() == null) {
            eLamXLookup.getDefault().setFileObject(FileUtil.createMemoryFileSystem().getRoot().createData("project", "txt"));
        }
        RecordingDialogs.MESSAGES.clear();
        data = new OptimizationModuleData(new OptimizationInput(new double[]{0.0, 90.0}, 0.125, material, new Puck(file), new ArrayList<>(), false), true);
    }

    @After
    public void tearDown() {
        release.countDown();
        for (Laminat l : laminates()) {
            eLamXLookup.getDefault().remove(l);
        }
        eLamXLookup.getDefault().remove(data);
        assertEquals(0, laminates().size());
    }

    private static Collection<? extends Laminat> laminates() {
        return new ArrayList<>(eLamXLookup.getDefault().lookupAll(Laminat.class));
    }

    private void start(RuntimeException failure) throws Exception {
        data.setOptimizer(new WaitingOptimizer(null, reported, release, ended, failure));
        EventQueue.invokeAndWait(() -> {
            window = new OptimizationTopComponent(data);
            button("optimizationButton").doClick();
            assertFalse(button("optimizationButton").isEnabled());
        });
        assertTrue(reported.await(30, TimeUnit.SECONDS));
    }

    private JButton button(String key) {
        return button(window, NbBundle.getMessage(OptimizationTopComponent.class, "OptimizationTopComponent." + key + ".text"));
    }

    private static JButton button(Container parent, String text) {
        for (Component c : parent.getComponents()) {
            JButton found = c instanceof JButton && text.equals(((JButton) c).getText()) ? (JButton) c
                    : c instanceof Container ? button((Container) c, text) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /** Lässt den Optimierer auslaufen und alles ankommen, was er noch meldet. */
    private void finish() throws Exception {
        release.countDown();
        assertTrue(ended.await(30, TimeUnit.SECONDS));
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        boolean[] enabled = new boolean[1];
        while (!enabled[0] && System.nanoTime() < end) {
            EventQueue.invokeAndWait(() -> enabled[0] = button("optimizationButton").isEnabled());
        }
        assertTrue(enabled[0]);
        EventQueue.invokeAndWait(() -> {
        });
    }

    @Test
    public void resultGetsTheMaterialOfTheProject() throws Exception {
        start(null);
        finish();
        assertEquals(1, laminates().size());
        DataLayer layer = laminates().iterator().next().getOriginalLayers().get(0);
        assertSame(material, layer.getMaterial());
        assertEquals(30.0, layer.getAngle(), 0.0);
    }

    private static MinimalReserveFactorCalculator constraint(double perLayer) {
        return new MinimalReserveFactorCalculator() {
            @Override
            public double getMinimalReserveFactor(Laminat laminat) {
                return perLayer * laminat.getNumberofLayers();
            }

            @Override
            public boolean isSymmetricLaminateNeeded() {
                return false;
            }

            @Override
            public MinimalReserveFactorCalculator getCopy() {
                return this;
            }

            @Override
            public String getHtmlString() {
                return "";
            }
        };
    }

    /** Der Startwert der Suche ist kein Ergebnis, das Diagramm lässt sich mit ihm nicht zeichnen. */
    @Test
    public void startValueIsNoProgress() {
        data.getOptimizationInput().getCalculators().add(constraint(0.6));
        data.setOptimizer(new SequentialDecisionApproach());
        List<Double> reserveFactors = new ArrayList<>();
        new OptimizationRun(data, progress -> reserveFactors.add(progress.minReserveFactor)).call();
        assertEquals(1.2, reserveFactors.get(reserveFactors.size() - 1), 1e-12);
        for (double reserveFactor : reserveFactors) {
            assertTrue("" + reserveFactor, reserveFactor >= 0.0);
        }
    }

    @Test
    public void closingAddsNoLaminate() throws Exception {
        start(null);
        EventQueue.invokeAndWait(() -> window.componentClosed());
        finish();
        assertEquals(0, laminates().size());
    }

    @Test
    public void cancelFreesTheWindowAtOnce() throws Exception {
        start(null);
        EventQueue.invokeAndWait(() -> {
            button("cancelButton").doClick();
            assertTrue(button("optimizationButton").isEnabled());
            assertTrue(button("editButton").isEnabled());
        });
        finish();
        assertEquals(0, laminates().size());
    }

    @Test
    public void changedMaterialDiscardsTheRun() throws Exception {
        start(null);
        EventQueue.invokeAndWait(() -> {
            material.setEpar(1.0);
            assertTrue(button("optimizationButton").isEnabled());
        });
        finish();
        assertEquals(0, laminates().size());
    }

    @Test
    public void failureFreesTheWindow() throws Exception {
        start(new ArithmeticException("Vorgabe nicht erreichbar"));
        finish();
        assertEquals(List.of("Vorgabe nicht erreichbar"), RecordingDialogs.MESSAGES);
        assertEquals(0, laminates().size());
    }

    @Test
    public void runUsesTheInputsAtTheStart() {
        double[][] seen = new double[1][];
        data.setOptimizer(new Optimizer("Test", null) {
            @Override
            public Laminat internalOptimize() {
                return null;
            }

            @Override
            public Optimizer getInstance(OptimizationInput input) {
                return new WaitingOptimizer(input, reported, release, ended, null) {
                    @Override
                    public Laminat internalOptimize() {
                        seen[0] = new double[]{input.getMaterial().getEpar(), input.getThickness()};
                        return null;
                    }
                };
            }

            @Override
            public boolean onlySymmetricLaminates() {
                return false;
            }
        });
        OptimizationRun run = new OptimizationRun(data, progress -> {
        });
        material.setEpar(1.0);
        data.getOptimizationInput().setThickness(9.0);
        assertNull(run.call());
        assertArrayEquals(new double[]{132700.0, 0.125}, seen[0], 0.0);
    }

    @Test
    public void copyKeepsNameAndAngleType() {
        data.setName("Variante");
        data.setAngleType(OptimizationVisualPanel1.INC_USER);
        OptimizationModuleData copy = data.getCopy(false);
        assertEquals("Variante", copy.getName());
        assertEquals(OptimizationVisualPanel1.INC_USER, copy.getAngleType());
        assertNotEquals(data.getUUID(), copy.getUUID());
    }

    private static JFormattedTextField thicknessField(Container parent) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JFormattedTextField) {
                return (JFormattedTextField) c;
            }
        }
        return null;
    }

    @Test
    public void wizardRefusesUnreadableThickness() throws Exception {
        EventQueue.invokeAndWait(() -> {
            OptimizationWizardPanel1 panel = new OptimizationWizardPanel1();
            JFormattedTextField field = thicknessField(panel.getComponent());
            String expected = NbBundle.getMessage(OptimizationVisualPanel1.class, "OptimizationVisualPanel1.error.thickness");
            for (String text : new String[]{"", "abc", "0", "-1"}) {
                field.setText(text);
                assertEquals(expected, assertThrows(WizardValidationException.class, panel::validate).getLocalizedMessage());
            }
            field.setText("2");
            assertEquals(2.0, panel.getComponent().getThickness(), 0.0);
        });
    }

    /** „1.250“ wurde bei deutschem Format still zu 1,0 mm, wenn das Feld beim Weitergehen den Fokus behielt (Alt+W). */
    @Test
    public void thicknessIsAWholeNumber() throws Exception {
        char decimal = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_THICKNESS).getDecimalFormatSymbols().getDecimalSeparator();
        String other = decimal == ',' ? "." : ",";
        EventQueue.invokeAndWait(() -> {
            OptimizationWizardPanel1 step = new OptimizationWizardPanel1();
            JFormattedTextField field = field(step.getComponent());
            for (String text : new String[]{"1" + other + "250", "4" + other + "800", "1" + other + "000" + decimal + "5", "0" + other + "125", "1 mm", "abc"}) {
                field.setText(text);
                assertNull(text, step.getComponent().getThickness());
                assertThrows(text, WizardValidationException.class, step::validate);
            }
            field.setText("0" + decimal + "25");
            assertEquals(0.25, step.getComponent().getThickness(), 0.0);
        });
    }

    /** Ohne Last ist der Reservefaktor unendlich; das Feld zeigte eine Zahl mit 309 Stellen. */
    @Test
    public void noLoadGivesAnInfiniteReserveFactor() throws Exception {
        data.getOptimizationInput().getCalculators().add(constraint(Double.POSITIVE_INFINITY));
        data.setOptimizer(new SequentialDecisionApproach());
        EventQueue.invokeAndWait(() -> {
            window = new OptimizationTopComponent(data);
            button("optimizationButton").doClick();
        });
        release.countDown();
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        while (laminates().isEmpty() && System.nanoTime() < end) {
            Thread.sleep(20);
        }
        EventQueue.invokeAndWait(() -> {
            assertTrue(hasLabel(window, "\u221e"));
            assertTrue(isDrawable(window));
        });
    }

    /** @return ob alle Werte der Diagramme in eine Achse passen */
    private static boolean isDrawable(Container parent) {
        for (Component c : parent.getComponents()) {
            if (c instanceof ChartPanel panel) {
                XYPlot plot = panel.getChart().getXYPlot();
                for (int i = 0; i < plot.getDatasetCount(); i++) {
                    Range range = DatasetUtils.findRangeBounds(plot.getDataset(i));
                    if (range != null && range.getUpperBound() > 1.0E100) {
                        return false;
                    }
                }
            } else if (c instanceof Container container && !isDrawable(container)) {
                return false;
            }
        }
        return true;
    }

    private static boolean hasLabel(Container parent, String text) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JLabel label && text.equals(label.getText()) || c instanceof Container container && hasLabel(container, text)) {
                return true;
            }
        }
        return false;
    }

    private static JFormattedTextField field(Container parent) {
        for (Component c : parent.getComponents()) {
            JFormattedTextField found = c instanceof JFormattedTextField field ? field : c instanceof Container container ? field(container) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
