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
package de.elamx.clt.springinui;

import de.elamx.clt.calculation.ModuleWindow;
import de.elamx.clt.springin.CornerUnfolding;
import de.elamx.clt.springin.SpringInInput;
import de.elamx.clt.springin.SpringInResult;
import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.NotesLabel;
import java.awt.Dimension;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFormattedTextField;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.jfree.eLamXChartPanel;
import org.jfree.eLamXChartTheme;
import org.openide.util.NbBundle;

/** Aufreißen des Radius durch ein öffnendes Moment. Ohne Moment steht hier nur das Eingabefeld. */
final class CornerPanel extends FormPanel implements PropertyChangeListener {

    private final SpringInModuleData data;
    private final JLabel stress = createValueLabel();
    private final JLabel position = createValueLabel();
    private final JLabel reserve = createValueLabel();
    private final NotesLabel notes = new NotesLabel(235);
    private final XYSeriesCollection dataset = new XYSeriesCollection();
    private final JLabel[] labels = {new JLabel(text("stress")), new JLabel(text("position")), new JLabel(text("reserve"))};
    private final eLamXChartPanel chartPanel;

    CornerPanel(SpringInModuleData data) {
        this.data = data;
        setBorder(BorderFactory.createTitledBorder(text("title")));
        SpringInInput input = data.getSpringInInput();
        JFormattedTextField moment = new JFormattedTextField(GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_FORCE));
        moment.setName("openingMoment");
        moment.setColumns(6);
        moment.setHorizontalAlignment(JTextField.RIGHT);
        moment.setToolTipText(text("moment.tip"));
        moment.setValue(input.getOpeningMoment());
        moment.addPropertyChangeListener("value", evt -> input.setOpeningMoment(((Number) evt.getNewValue()).doubleValue()));
        JLabel momentLabel = new JLabel(text("moment"));
        momentLabel.setToolTipText(text("moment.tip"));
        addRow(momentLabel, moment);
        addWideRow(labels[0], stress);
        addWideRow(labels[1], position);
        addWideRow(labels[2], reserve);
        reserve.setName("cornerReserve");
        addWide(notes);

        JFreeChart chart = ChartFactory.createXYLineChart("", text("radius"), text("sigma"), dataset, PlotOrientation.VERTICAL, false, true, false);
        eLamXChartTheme.getInstance().apply(chart);
        chart.getXYPlot().getDomainAxis().setAutoRange(true);
        ((org.jfree.chart.axis.NumberAxis) chart.getXYPlot().getDomainAxis()).setAutoRangeIncludesZero(false);
        chartPanel = new eLamXChartPanel(chart);
        chartPanel.setPreferredSize(new Dimension(235, 190));
        addWide(chartPanel);
        arrange();
        data.addPropertyChangeListener(ModuleWindow.PROP_RESULT, this);
        update();
    }

    private static String text(String key, Object... arguments) {
        return NbBundle.getMessage(CornerPanel.class, "CornerPanel." + key, arguments);
    }

    private static String format(String format, double value) {
        return Double.isNaN(value) ? "–" : GlobalProperties.getDefault().getFormat(format).format(value);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        update();
    }

    private void update() {
        SpringInResult result = data.getResult();
        CornerUnfolding.Result corner = null;
        List<String> messages = List.of();
        if (result != null && result.getInput().getOpeningMoment() != 0.0) {
            try {
                corner = CornerUnfolding.calc(result.getLaminate(), result.getInput());
                messages = corner.raw().notes();
            } catch (ArithmeticException ex) {
                messages = List.of(ex.getLocalizedMessage());
            }
        }
        boolean tension = corner != null && corner.maximum() > 0.0;
        for (JLabel label : List.of(labels[0], labels[1], labels[2], stress, position, reserve)) {
            label.setVisible(tension);
        }
        chartPanel.setVisible(corner != null);
        notes.show(messages);
        dataset.removeAllSeries();
        if (tension) {
            stress.setText(format(GlobalProperties.FORMAT_STRESS, corner.maximum()));
            position.setText(text("positionValue", format(GlobalProperties.FORMAT_THICKNESS, corner.radius()), corner.layer()));
            reserve.setText(format(GlobalProperties.FORMAT_RESERVE_FACTOR, corner.reserveFactor()));
        }
        if (corner != null) {
            XYSeries series = new XYSeries(text("sigma"), false);
            for (int i = 0; i < corner.radii().length; i++) {
                series.add(corner.radii()[i], corner.stresses()[i], false);
            }
            dataset.addSeries(series);
        }
        revalidate();
        // Der Rollbereich gibt eine größere Breite nicht von selbst an das Fenster weiter
        if (SwingUtilities.getAncestorOfClass(JScrollPane.class, this) instanceof JScrollPane scrollPane && scrollPane.getParent() instanceof JComponent parent) {
            parent.revalidate();
        }
        repaint();
    }

    void cleanup() {
        data.removePropertyChangeListener(ModuleWindow.PROP_RESULT, this);
    }
}
