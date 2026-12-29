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
import de.elamx.draping.DrapedNet;
import de.elamx.draping.DrapingCalculator;
import de.elamx.draping.DrapingInput;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import org.openide.util.Exceptions;
import org.openide.util.RequestProcessor;
import org.openide.util.lookup.Lookups;
import org.openide.windows.TopComponent;

/**
 * Fenster der Drapiersimulation: eine oder zwei Varianten nebeneinander mit
 * gemeinsamer Farbskala, darunter die Kennzahlen, rechts die Eingabe.
 * <p>
 * Gerechnet wird im Hintergrund, immer nur der neueste Stand: Was während einer
 * Rechnung verstellt wird, löst danach genau eine weitere aus. Eine Rechnung
 * dauert Millisekunden, ein Abbruch ist deshalb nicht nötig.
 */
@TopComponent.Description(
        preferredID = "DrapingTopComponent",
        iconBase = "de/elamx/drapingui/resources/draping.png",
        persistenceType = TopComponent.PERSISTENCE_NEVER
)
public final class DrapingTopComponent extends TopComponent {

    private static final RequestProcessor PROCESSOR = new RequestProcessor("Drapierung", 1);
    private static final int LOCKING_ANGLE = 40;

    private final Variant[] variants = {new Variant(Body.HEMISPHERE), new Variant(Body.DOUBLE_DOME)};
    private final VariantPanel[] panels = new VariantPanel[2];
    private final VariantView[] views = new VariantView[2];
    private final JPanel viewPanel = new JPanel(new GridLayout(1, 0, 4, 0));
    private final JPanel picture = new JPanel(new BorderLayout());
    private final JTabbedPane tabs = new JTabbedPane();
    private final JCheckBox compare = new JCheckBox(Texts.get("DrapingTopComponent.compare"));
    private final JComboBox<Quantity> quantity = new JComboBox<>(Quantity.values());
    private final ScaleBar scaleBar = new ScaleBar();
    private final FiguresTableModel figures = new FiguresTableModel();
    private final JTable table = createTable(figures);
    private final JButton removeButton = new JButton(Texts.get("DrapingTopComponent.remove"));
    private int lockingAngle = LOCKING_ANGLE;
    /** Gewählte Stelle in Koordinaten des Körpers, für beide Varianten dieselbe */
    private double[] spot = {0.5, 0.5};

    /** Diese Varianten sind neu zu rechnen */
    private final boolean[] outdated = {true, true};
    private boolean calculating;
    /** Kennzahlen der angezeigten Netze */
    private final KeyFigures[] current = new KeyFigures[2];

    public DrapingTopComponent() {
        setLayout(new BorderLayout());
        setName(Texts.get("CTL_DrapingTopComponent"));
        setToolTipText(Texts.get("HINT_DrapingTopComponent"));
        for (int k = 0; k < 2; k++) {
            int index = k;
            panels[k] = new VariantPanel(variants[k], () -> change(index));
            views[k] = new VariantView(k == 0 ? "A" : "B", cell -> setSpot(index, cell), cell -> setStart(index, cell));
        }

        viewPanel.add(views[0]);
        picture.add(viewPanel, BorderLayout.CENTER);
        picture.add(scaleBar, BorderLayout.SOUTH);
        JSplitPane center = new JSplitPane(JSplitPane.VERTICAL_SPLIT, picture, createFiguresPanel());
        center.setResizeWeight(1.0);
        center.setBorder(BorderFactory.createEmptyBorder());
        add(center, BorderLayout.CENTER);
        add(createControls(), BorderLayout.LINE_END);

        associateLookup(Lookups.singleton((SnapshotService) this::saveSnapshot));
        calculate();
    }

    // ---- Aufbau -----------------------------------------------------------

    private JScrollPane createControls() {
        compare.setName("compare");
        compare.setToolTipText(Texts.get("DrapingTopComponent.compare.tip"));
        compare.addActionListener(e -> showComparison());
        quantity.setName("quantity");
        quantity.setToolTipText(Texts.get("DrapingTopComponent.quantity.tip"));
        quantity.addActionListener(e -> draw());

        JPanel display = new JPanel(new GridBagLayout());
        display.setBorder(BorderFactory.createTitledBorder(Texts.get("DrapingTopComponent.display")));
        GridBagConstraints wide = new GridBagConstraints(0, 0, 3, 1, 1.0, 0.0, GridBagConstraints.LINE_START,
                GridBagConstraints.HORIZONTAL, new Insets(2, 4, 2, 4), 0, 0);
        display.add(quantity, wide);
        new SliderRow("lockingAngle", Texts.get("DrapingTopComponent.lockingAngle"), Texts.get("DrapingTopComponent.lockingAngle.tip"), 10.0, 80.0, 1.0, lockingAngle, v -> {
            lockingAngle = (int) Math.round(v);
            draw();
        }).addTo(display, 1);

        tabs.setName("tabs");
        tabs.addTab(Texts.get("DrapingTopComponent.variant", "A"), panels[0]);
        JPanel controls = new JPanel(new BorderLayout());
        JPanel upper = new JPanel(new BorderLayout());
        upper.setBorder(BorderFactory.createEmptyBorder(4, 6, 2, 6));
        upper.add(compare, BorderLayout.CENTER);
        controls.add(upper, BorderLayout.NORTH);
        JPanel stack = new JPanel(new BorderLayout());
        stack.add(tabs, BorderLayout.NORTH);
        JPanel rest = new JPanel(new BorderLayout());
        rest.add(display, BorderLayout.NORTH);
        stack.add(rest, BorderLayout.CENTER);
        controls.add(stack, BorderLayout.CENTER);
        JScrollPane scroll = new JScrollPane(controls, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        // Die Breite gilt auch, wenn eine Bildlaufleiste dazukommt
        scroll.setPreferredSize(new Dimension(controls.getPreferredSize().width + 24, 400));
        return scroll;
    }

    private JPanel createFiguresPanel() {
        JButton keep = new JButton(Texts.get("DrapingTopComponent.keep"));
        keep.setName("keep");
        keep.setToolTipText(Texts.get("DrapingTopComponent.keep.tip"));
        keep.addActionListener(e -> {
            KeyFigures figure = current[tabs.getSelectedIndex()];
            if (figure != null) {
                figures.keep(List.of(figure));
            }
        });
        JButton all = new JButton(Texts.get("DrapingTopComponent.all"));
        all.setName("all");
        all.setToolTipText(Texts.get("DrapingTopComponent.all.tip"));
        all.addActionListener(e -> keepAllBodies());
        removeButton.setName("remove");
        removeButton.setToolTipText(Texts.get("DrapingTopComponent.remove.tip"));
        removeButton.setEnabled(false);
        removeButton.addActionListener(e -> figures.remove(table.getSelectedRows()));
        table.setName("figures");
        table.getSelectionModel().addListSelectionListener(e -> updateRemoveButton());
        figures.addTableModelListener(e -> updateRemoveButton());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                if (e.getClickCount() == 2 && row >= 0 && figures.isKept(row)) {
                    restore(figures.get(row));
                }
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING, 4, 4));
        buttons.add(keep);
        buttons.add(all);
        buttons.add(removeButton);
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);
        panel.setPreferredSize(new Dimension(400, 160));
        panel.setMinimumSize(new Dimension(100, 90));
        return panel;
    }

    private static JTable createTable(FiguresTableModel model) {
        JTable table = new JTable(model) {
            @Override
            protected JTableHeader createDefaultTableHeader() {
                return new JTableHeader(columnModel) {
                    @Override
                    public String getToolTipText(MouseEvent e) {
                        int column = columnModel.getColumnIndexAtX(e.getX());
                        return column < 0 ? null : FiguresTableModel.getToolTip(convertColumnIndexToModel(column));
                    }
                };
            }
        };
        DefaultTableCellRenderer right = new DefaultTableCellRenderer();
        right.setHorizontalAlignment(SwingConstants.RIGHT);
        for (int c = 0; c < model.getColumnCount(); c++) {
            table.getColumnModel().getColumn(c).setPreferredWidth(c == 0 ? 190 : 90);
            if (c > 0) {
                table.getColumnModel().getColumn(c).setCellRenderer(right);
            }
        }
        return table;
    }

    // ---- Bedienung --------------------------------------------------------

    private int getShownCount() {
        return compare.isSelected() ? 2 : 1;
    }

    private void showComparison() {
        if (compare.isSelected()) {
            viewPanel.add(views[1]);
            tabs.addTab(Texts.get("DrapingTopComponent.variant", "B"), panels[1]);
            tabs.setSelectedIndex(1);
        } else {
            viewPanel.remove(views[1]);
            tabs.removeTabAt(1);
        }
        viewPanel.revalidate();
        viewPanel.repaint();
        change(1);
    }

    /** Eine Masche des Zuschnitts wurde gewählt. */
    private void setSpot(int index, int cell) {
        spot = views[index].getCoordinates(cell);
        draw();
    }

    private void setStart(int index, int cell) {
        double[] c = views[index].getCoordinates(cell);
        // Wie die Schieber auf ganze Prozent
        variants[index].startU = Math.rint(100.0 * c[0]) / 100.0;
        variants[index].startV = Math.rint(100.0 * c[1]) / 100.0;
        panels[index].update();
        change(index);
    }

    /** Holt eine gemerkte Einstellung in die gerade bearbeitete Variante zurück. */
    private void restore(KeyFigures kept) {
        int k = tabs.getSelectedIndex();
        variants[k].set(kept.variant());
        panels[k].update();
        change(k);
    }

    private void updateRemoveButton() {
        boolean kept = false;
        for (int row : table.getSelectedRows()) {
            kept |= row < figures.getRowCount() && figures.isKept(row);
        }
        removeButton.setEnabled(kept);
    }

    /** Alle Körper mit ihren Anfangsmaßen, Halbzeug und Lage wie in der bearbeiteten Variante */
    private void keepAllBodies() {
        Variant template = new Variant(variants[tabs.getSelectedIndex()]);
        List<Variant> list = new ArrayList<>();
        for (Body body : Body.values()) {
            Variant v = new Variant(body);
            v.startU = template.startU;
            v.startV = template.startV;
            v.warpAngle = template.warpAngle;
            v.weaveAngle = template.weaveAngle;
            v.fabric = template.fabric;
            v.startLine = template.startLine;
            list.add(v);
        }
        List<DrapingInput> inputs = list.stream().map(Variant::createInput).toList();
        run(() -> {
            List<KeyFigures> result = new ArrayList<>();
            for (int i = 0; i < inputs.size(); i++) {
                result.add(KeyFigures.of(list.get(i), DrapingCalculator.drape(inputs.get(i))));
            }
            return result;
        }, figures::keep, () -> { });
    }

    // ---- Rechnung ---------------------------------------------------------

    private void change(int index) {
        outdated[index] = true;
        calculate();
    }

    private record Result(int index, Body body, DrapedNet net, NetShape shape, KeyFigures figures) {
    }

    private void calculate() {
        if (calculating) {
            return;
        }
        List<Supplier<Result>> tasks = new ArrayList<>();
        for (int k = 0; k < getShownCount(); k++) {
            if (outdated[k]) {
                outdated[k] = false;
                int index = k;
                Variant copy = new Variant(variants[k]);
                tasks.add(() -> {
                    DrapedNet net = DrapingCalculator.drape(copy.createInput());
                    return new Result(index, copy.getBody(), net, new NetShape(net, VariantView.getScale(copy.getBody())), KeyFigures.of(copy, net));
                });
            }
        }
        if (tasks.isEmpty()) {
            draw();
            return;
        }
        calculating = true;
        run(() -> tasks.stream().map(Supplier::get).toList(), results -> {
            calculating = false;
            for (Result r : results) {
                views[r.index].setNet(r.body, r.net, r.shape);
                current[r.index] = r.figures;
            }
            draw();
            for (int k = 0; k < getShownCount(); k++) {
                if (outdated[k]) {
                    calculate();
                    break;
                }
            }
        }, () -> calculating = false);
    }

    /** Rechnet im Hintergrund und übergibt das Ergebnis auf dem EDT. */
    private static <T> void run(Supplier<T> work, Consumer<T> onResult, Runnable onFailure) {
        PROCESSOR.post(() -> {
            try {
                T result = work.get();
                EventQueue.invokeLater(() -> onResult.accept(result));
            } catch (RuntimeException ex) {
                EventQueue.invokeLater(onFailure);
                Exceptions.printStackTrace(ex);
            }
        });
    }

    /** @return {@code true}, solange die Anzeige hinter der Eingabe zurückliegt */
    boolean isCalculating() {
        return calculating;
    }

    /** Zeichnet alles mit gemeinsamer Farbskala. */
    private void draw() {
        List<KeyFigures> rows = new ArrayList<>();
        Quantity q = quantity.getItemAt(quantity.getSelectedIndex());
        double maximum = 0.0;
        for (int k = 0; k < getShownCount(); k++) {
            if (views[k].getNet() == null) {
                // Die erste Rechnung läuft noch
                return;
            }
            rows.add(current[k]);
            maximum = Math.max(maximum, q == Quantity.SHEAR ? current[k].maximumShear() : current[k].maximumDeviation());
        }
        double limit = q == Quantity.SHEAR ? lockingAngle : Quantity.getLimit(maximum);
        for (int k = 0; k < getShownCount(); k++) {
            views[k].draw(q, limit, spot);
        }
        scaleBar.setScale(q, limit, maximum);
        figures.setShown(rows, lockingAngle);
        for (int c = 0; c < table.getColumnCount(); c++) {
            table.getColumnModel().getColumn(c).setHeaderValue(figures.getColumnName(table.convertColumnIndexToModel(c)));
        }
        table.getTableHeader().repaint();
    }

    // ---- Bild -------------------------------------------------------------

    /** Alle Ansichten mit Farbskala in doppelter Auflösung */
    private void saveSnapshot(File file) {
        double scale = 2.0;
        BufferedImage image = new BufferedImage((int) (scale * Math.max(1, picture.getWidth())), (int) (scale * Math.max(1, picture.getHeight())), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.scale(scale, scale);
        picture.printAll(g);
        g.dispose();
        try {
            ImageIO.write(image, "png", file);
        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }
    }
}
