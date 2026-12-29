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
package de.elamx.drapingui;

import de.elamx.core.SnapshotService;
import de.elamx.draping.Body;
import de.elamx.draping.Dimension;
import de.elamx.draping.Fabric;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Enumeration;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.TreeSet;
import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

/** Bedient das Fenster wie ein Nutzer. */
public class DrapingWindowTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private DrapingTopComponent window;

    @Before
    public void setUp() throws Exception {
        EventQueue.invokeAndWait(() -> {
            window = new DrapingTopComponent();
            window.setSize(1200, 800);
            layout(window);
        });
        await();
    }

    private static void layout(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) {
            if (child instanceof Container container) {
                layout(container);
            }
        }
    }

    /** Wartet, bis die Anzeige der Eingabe entspricht. */
    private void await() throws Exception {
        boolean[] busy = {true};
        for (int k = 0; k < 1000 && busy[0]; k++) {
            EventQueue.invokeAndWait(() -> busy[0] = window.isCalculating());
            if (busy[0]) {
                Thread.sleep(10);
            }
        }
        assertFalse("Rechnung endet nicht", busy[0]);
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

    private Container panel() {
        return (Container) DrapingWindowTest.<JTabbedPane>find(window, "tabs").getSelectedComponent();
    }

    private String cell(int row, int column) {
        return String.valueOf(DrapingWindowTest.<JTable>find(window, "figures").getValueAt(row, column));
    }

    private int rows() {
        return DrapingWindowTest.<JTable>find(window, "figures").getRowCount();
    }

    private void click(String name) {
        DrapingWindowTest.<AbstractButton>find(window, name).doClick(0);
    }

    private static void press(Component c, int x, int y, int clicks) {
        c.dispatchEvent(new MouseEvent(c, MouseEvent.MOUSE_PRESSED, 0L, MouseEvent.BUTTON1_DOWN_MASK, x, y, clicks, false, MouseEvent.BUTTON1));
    }

    @Test
    public void netFollowsTheSliders() throws Exception {
        String[] before = new String[1];
        EventQueue.invokeAndWait(() -> {
            assertEquals(1, rows());
            before[0] = cell(0, 1);
            // Viele Schritte wie beim Ziehen
            JSlider u = find(panel(), "startU.slider");
            for (int k = 0; k <= 80; k++) {
                u.setValue(k);
            }
            assertEquals(80.0, ((Number) DrapingWindowTest.<JSpinner>find(panel(), "startU").getValue()).doubleValue(), 0.0);
        });
        await();
        EventQueue.invokeAndWait(() -> {
            assertNotEquals(before[0], cell(0, 1));
            DrapingWindowTest.<JSpinner>find(panel(), "startU").setValue(0.0);
        });
        await();
        EventQueue.invokeAndWait(() -> assertEquals(before[0], cell(0, 1)));
    }

    /** Jeder Körper lässt sich wählen und an den Grenzen aller Abmessungen zeichnen. */
    @Test
    public void everyBodyIsShown() throws Exception {
        for (Body body : Body.values()) {
            for (Fabric fabric : Fabric.values()) {
                EventQueue.invokeAndWait(() -> {
                    DrapingWindowTest.<JComboBox<Object>>find(panel(), "body").setSelectedItem(body);
                    DrapingWindowTest.<JComboBox<Object>>find(panel(), "fabric").setSelectedItem(fabric);
                });
                await();
                for (Body.Parameter p : body.getParameters()) {
                    for (double value : new double[]{p.minimum(), p.maximum(), p.initial()}) {
                        EventQueue.invokeAndWait(() -> DrapingWindowTest.<JSpinner>find(panel(), p.dimension().name()).setValue(value));
                        await();
                    }
                }
                for (int q = 0; q < Quantity.values().length; q++) {
                    int index = q;
                    EventQueue.invokeAndWait(() -> {
                        DrapingWindowTest.<JComboBox<?>>find(window, "quantity").setSelectedIndex(index);
                        window.paint(new BufferedImage(1200, 800, BufferedImage.TYPE_INT_RGB).createGraphics());
                    });
                }
            }
        }
    }

    @Test
    public void variantsAreCompared() throws Exception {
        EventQueue.invokeAndWait(() -> click("compare"));
        await();
        EventQueue.invokeAndWait(() -> {
            assertEquals(2, rows());
            assertNotEquals(cell(0, 1), cell(1, 1));
            // B wird bearbeitet und gemerkt, dann geändert und zurückgeholt
            click("keep");
            assertEquals(3, rows());
            assertEquals(cell(1, 1), cell(2, 1));
            DrapingWindowTest.<JComboBox<Object>>find(panel(), "body").setSelectedItem(Body.PLANE);
        });
        await();
        EventQueue.invokeAndWait(() -> {
            assertNotEquals(cell(1, 1), cell(2, 1));
            JTable table = find(window, "figures");
            java.awt.Rectangle r = table.getCellRect(2, 0, true);
            table.dispatchEvent(new MouseEvent(table, MouseEvent.MOUSE_CLICKED, 0L, 0, r.x + 2, r.y + 2, 2, false, MouseEvent.BUTTON1));
        });
        await();
        EventQueue.invokeAndWait(() -> {
            assertEquals(cell(1, 1), cell(2, 1));
            assertEquals(Body.DOUBLE_DOME, DrapingWindowTest.<JComboBox<Object>>find(panel(), "body").getSelectedItem());
            click("all");
        });
        for (int k = 0; k < 500 && !hasRows(3 + Body.values().length); k++) {
            Thread.sleep(10);
        }
        EventQueue.invokeAndWait(() -> {
            assertEquals(3 + Body.values().length, rows());
            JTable table = find(window, "figures");
            table.selectAll();
            click("remove");
            assertEquals(2, rows());
            assertFalse(find(window, "remove").isEnabled());
            click("compare");
        });
        await();
        EventQueue.invokeAndWait(() -> assertEquals(1, rows()));
    }

    private boolean hasRows(int count) throws Exception {
        boolean[] result = new boolean[1];
        EventQueue.invokeAndWait(() -> result[0] = rows() == count);
        return result[0];
    }

    /** Ein Klick in den Zuschnitt liest die Winkel ab, ein Doppelklick verlegt den Startpunkt. */
    @Test
    public void patternIsClickable() throws Exception {
        EventQueue.invokeAndWait(() -> {
            PatternView pattern = find(window, "patternA");
            pattern.paint(new BufferedImage(pattern.getWidth(), pattern.getHeight(), BufferedImage.TYPE_INT_RGB).createGraphics());
            JLabel spot = find(window, "spotA");
            String before = spot.getText();
            int x = pattern.getWidth() / 2 + 30, y = pattern.getHeight() / 2 - 12;
            assertTrue(pattern.cellAt(x, y) >= 0);
            assertEquals(-1, pattern.cellAt(1, 1));
            press(pattern, x, y, 1);
            assertNotEquals(before, spot.getText());
            assertEquals(0.0, ((Number) DrapingWindowTest.<JSpinner>find(panel(), "startU").getValue()).doubleValue(), 0.0);
            press(pattern, x, y, 2);
            // Rechts oberhalb der Mitte
            assertTrue(((Number) DrapingWindowTest.<JSpinner>find(panel(), "startU").getValue()).doubleValue() > 5.0);
            assertTrue(((Number) DrapingWindowTest.<JSpinner>find(panel(), "startV").getValue()).doubleValue() > 2.0);
        });
        await();
    }

    @Test
    public void snapshotShowsAllViews() throws Exception {
        File file = new File(folder.getRoot(), "drape.png");
        EventQueue.invokeAndWait(() -> window.getLookup().lookup(SnapshotService.class).saveSnapshot(file));
        assertTrue(ImageIO.read(file).getWidth() > 600);
    }

    /** Beide Sprachen kennen dieselben Schlüssel, alle Aufzählungen haben Namen. */
    @Test
    public void textsAreComplete() {
        ResourceBundle.Control control = ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);
        ResourceBundle english = ResourceBundle.getBundle("de.elamx.drapingui.Bundle", Locale.ROOT, control);
        ResourceBundle german = ResourceBundle.getBundle("de.elamx.drapingui.Bundle", Locale.GERMAN, control);
        assertEquals(keys(english), keys(german));
        for (Body body : Body.values()) {
            assertTrue(english.containsKey("Body." + body));
        }
        for (Dimension dimension : Dimension.values()) {
            assertTrue(english.containsKey("Dimension." + dimension) && english.containsKey("Dimension." + dimension + ".tip"));
        }
    }

    private static TreeSet<String> keys(ResourceBundle bundle) {
        TreeSet<String> keys = new TreeSet<>();
        for (Enumeration<String> e = bundle.getKeys(); e.hasMoreElements();) {
            keys.add(e.nextElement());
        }
        return keys;
    }
}
