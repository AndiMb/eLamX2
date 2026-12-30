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
package de.elamx.clt.calculation.calc;

import de.elamx.clt.CLT_Input;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.InterlaminarShear;
import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.NotesLabel;
import de.elamx.utilities.ResultTable;
import de.elamx.utilities.ResultTable.Cell;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;
import javax.swing.BorderFactory;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.jfree.eLamXChartPanel;
import org.jfree.eLamXChartTheme;
import org.openide.util.NbBundle;
import org.openide.util.WeakListeners;

/**
 * Abschnitt des Berechnungsfensters für Querkräfte, interlaminaren Schub und Schubsteifigkeit. Er ist zugeklappt, solange keine
 * Querkräfte eingegeben sind.
 */
final class InterlaminarPanel extends JPanel implements PropertyChangeListener {

    /** Stützstellen je Lage für die Darstellung der Parabel */
    private static final int POINTS = 12;

    private final CLT_Input input;
    private final JToggleButton header = new JToggleButton(text("title"));
    private final JPanel content = new JPanel(new BorderLayout(10, 5));
    private final JFormattedTextField qxField;
    private final JFormattedTextField qyField;
    private final JLabel reserve = FormPanel.createValueLabel();
    private final JLabel[] stiffness = {FormPanel.createValueLabel(), FormPanel.createValueLabel(), FormPanel.createValueLabel()};
    private final JLabel correction = FormPanel.createValueLabel();
    private final NotesLabel notes = new NotesLabel(700);
    private final ResultTable table = new ResultTable(9, text("layer"), text("angle"), text("tau13"), text("tau23"), text("reserve"), text("z"));
    private final XYSeriesCollection dataset = new XYSeriesCollection();
    private CLT_Laminate laminate;

    InterlaminarPanel(CLT_Input input) {
        super(new BorderLayout());
        this.input = input;
        setBorder(BorderFactory.createEmptyBorder(0, 4, 4, 4));
        qxField = createField("q_x", input.getQ_x(), input::setQ_x);
        qyField = createField("q_y", input.getQ_y(), input::setQ_y);
        input.addPropertyChangeListener(WeakListeners.propertyChange(this, input));

        header.setName("interlaminar");
        header.setHorizontalAlignment(SwingConstants.LEADING);
        header.setIcon(UIManager.getIcon("Tree.collapsedIcon"));
        header.setSelectedIcon(UIManager.getIcon("Tree.expandedIcon"));
        header.setContentAreaFilled(false);
        header.setBorderPainted(false);
        header.addActionListener(e -> showContent());
        add(header, BorderLayout.PAGE_START);

        FormPanel form = new FormPanel();
        form.addRow(new JLabel(text("qx")), qxField);
        form.addRow(new JLabel(text("qy")), qyField);
        form.addWideRow(new JLabel(text("critical")), reserve);
        String[] entries = {"h11", "h22", "h12"};
        for (int i = 0; i < entries.length; i++) {
            form.addWideRow(new JLabel(text(entries[i])), stiffness[i]);
        }
        JLabel correctionLabel = new JLabel(text("correction"));
        correctionLabel.setToolTipText(text("correction.tip"));
        form.addWideRow(correctionLabel, correction);
        form.arrange();
        form.setPreferredSize(new Dimension(290, form.getPreferredSize().height));
        content.add(form, BorderLayout.LINE_START);

        table.setName("interlaminarTable");
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.setPreferredSize(new Dimension(400, 230));
        content.add(scrollPane, BorderLayout.CENTER);

        JFreeChart chart = ChartFactory.createXYLineChart("", text("stress"), text("z"), dataset, PlotOrientation.VERTICAL, true, true, false);
        eLamXChartTheme.getInstance().apply(chart);
        eLamXChartPanel chartPanel = new eLamXChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(330, 260));
        content.add(chartPanel, BorderLayout.LINE_END);
        content.add(notes, BorderLayout.PAGE_END);

        header.setSelected(input.hasTransverseForces());
        showContent();
    }

    private static String text(String key, Object... arguments) {
        return NbBundle.getMessage(InterlaminarPanel.class, "InterlaminarPanel." + key, arguments);
    }

    private static JFormattedTextField createField(String name, double value, DoubleConsumer setter) {
        JFormattedTextField field = new JFormattedTextField(GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_FORCE));
        field.setName(name);
        field.setColumns(8);
        field.setHorizontalAlignment(JTextField.RIGHT);
        field.setValue(value);
        field.addPropertyChangeListener("value", evt -> setter.accept(((Number) evt.getNewValue()).doubleValue()));
        return field;
    }

    private void showContent() {
        if (header.isSelected()) {
            add(content, BorderLayout.CENTER);
        } else {
            remove(content);
        }
        update();
        revalidate();
        repaint();
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (CLT_Input.PROP_Q_X.equals(evt.getPropertyName())) {
            qxField.setValue(input.getQ_x());
        } else if (CLT_Input.PROP_Q_Y.equals(evt.getPropertyName())) {
            qyField.setValue(input.getQ_y());
        }
    }

    /** Rechnet mit dem aktuellen Stand des Laminats und der Querkräfte. */
    void calculate(CLT_Laminate laminate) {
        this.laminate = laminate;
        update();
    }

    private void update() {
        if (laminate == null) {
            return;
        }
        if (!header.isSelected() && !input.hasTransverseForces()) {
            header.setText(text("title"));
            return;
        }
        InterlaminarShear.Result result = null;
        List<String> messages = List.of();
        if (laminate.getCLTLayers().length > 0) {
            String error = laminate.getInputError();
            try {
                if (error == null) {
                    result = InterlaminarShear.calc(laminate, input.getQ_x(), input.getQ_y());
                    messages = result.raw().notes();
                }
            } catch (ArithmeticException ex) {
                error = ex.getLocalizedMessage();
            }
            if (error != null) {
                messages = List.of(error);
            }
        }
        show(result);
        notes.show(messages);
    }

    private static String format(String format, double value) {
        return Double.isNaN(value) ? "–" : GlobalProperties.getDefault().format(format, value);
    }

    private void show(InterlaminarShear.Result result) {
        double[][] h = result == null ? null : result.stiffness();
        reserve.setText(result == null ? "–" : format(GlobalProperties.FORMAT_RESERVE_FACTOR, result.getMinimalReserveFactor()));
        // Zugeklappt stünden sonst nur die Reservefaktoren ohne Querkraft im Fenster
        header.setText(header.isSelected() ? text("title") : text("title.collapsed", reserve.getText()));
        for (int i = 0; i < stiffness.length; i++) {
            stiffness[i].setText(h == null ? "–" : format(GlobalProperties.FORMAT_STIFFNESS, i == 2 ? h[0][1] : h[i][i]));
        }
        correction.setText(h == null ? "–" : format(GlobalProperties.FORMAT_POISSONRATIO, result.correction()[0]) + " / "
                + format(GlobalProperties.FORMAT_POISSONRATIO, result.correction()[1]));
        List<List<Cell>> rows = new ArrayList<>();
        XYSeries xz = new XYSeries(text("tauxz"), false);
        XYSeries yz = new XYSeries(text("tauyz"), false);
        if (result != null) {
            for (InterlaminarShear.Ply ply : result.plies()) {
                boolean critical = ply == result.critical();
                boolean known = Double.isFinite(ply.reserveFactor());
                rows.add(List.of(Cell.of(Integer.toString(ply.layer().getLayer().getNumber())),
                        Cell.of(format(GlobalProperties.FORMAT_ANGLE, ply.layer().getLayer().getAngle())),
                        Cell.of(format(GlobalProperties.FORMAT_STRESS, ply.getExtremeStress(InterlaminarShear.S13))),
                        Cell.of(format(GlobalProperties.FORMAT_STRESS, ply.getExtremeStress(InterlaminarShear.S23))),
                        new Cell(known ? format(GlobalProperties.FORMAT_RESERVE_FACTOR, ply.reserveFactor()) : "–", critical, ply.reserveFactor() < 1.0),
                        Cell.of(known ? format(GlobalProperties.FORMAT_THICKNESS, ply.getZ(ply.criticalPosition())) : "–")));
                for (int i = 0; i <= POINTS; i++) {
                    double s = 1.0 - 2.0 * i / POINTS;
                    xz.add(ply.getStress(InterlaminarShear.XZ, s), ply.getZ(s), false);
                    yz.add(ply.getStress(InterlaminarShear.YZ, s), ply.getZ(s), false);
                }
            }
        }
        table.show(rows);
        dataset.removeAllSeries();
        dataset.addSeries(xz);
        dataset.addSeries(yz);
    }
}
