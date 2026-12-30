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
package de.elamx.coupontestsui;

import de.elamx.core.SnapshotService;
import de.elamx.coupontests.CouponResult;
import de.elamx.coupontests.CouponValues;
import de.elamx.coupontests.StrengthBasis;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.io.File;
import java.io.IOException;
import javax.swing.JPanel;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.jfree.eLamXChartPanel;
import org.jfree.eLamXChartTheme;
import org.openide.util.Exceptions;
import org.openide.util.NbBundle;

/** Alle Messwerte mit Mittelwert, B- und A-Wert als Linien. */
final class CouponChart extends JPanel implements SnapshotService {

    private static final Color[] COLORS = {new Color(0x1F4E9C), new Color(0x404040), new Color(0xC55A00), new Color(0xB00020)};

    private final XYSeriesCollection dataset = new XYSeriesCollection();
    private final JFreeChart chart;

    CouponChart() {
        super(new BorderLayout());
        chart = ChartFactory.createXYLineChart("", text("specimen"), "", dataset, PlotOrientation.VERTICAL, true, true, false);
        eLamXChartTheme.getInstance().apply(chart);
        XYLineAndShapeRenderer renderer = (XYLineAndShapeRenderer) chart.getXYPlot().getRenderer();
        for (int i = 0; i < COLORS.length; i++) {
            renderer.setSeriesPaint(i, COLORS[i]);
            renderer.setSeriesLinesVisible(i, i > 0);
            renderer.setSeriesShapesVisible(i, i == 0);
            renderer.setSeriesStroke(i, i == 1 ? new BasicStroke(2.0F)
                    : new BasicStroke(2.0F, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1.0F, i == 2 ? new float[]{10.0F, 5.0F} : new float[]{3.0F, 4.0F}, 0.0F));
        }
        chart.getXYPlot().getDomainAxis().setStandardTickUnits(NumberAxis.createIntegerTickUnits());
        ((NumberAxis) chart.getXYPlot().getRangeAxis()).setAutoRangeIncludesZero(false);
        add(new eLamXChartPanel(chart), BorderLayout.CENTER);
    }

    private static String text(String key) {
        return NbBundle.getMessage(CouponChart.class, "CouponChart." + key);
    }

    void show(CouponTestData data) {
        dataset.removeAllSeries();
        chart.getXYPlot().getRangeAxis().setLabel(NbBundle.getMessage(CouponChart.class, "CouponChart.strength", data.getUnit()));
        CouponResult result = data.getResult();
        if (result == null) {
            return;
        }
        XYSeries points = new XYSeries(text("values"));
        double[] values = CouponValues.parse(data.getText());
        for (int i = 0; i < values.length; i++) {
            points.add(i + 1.0, values[i], false);
        }
        dataset.addSeries(points);
        for (StrengthBasis basis : StrengthBasis.values()) {
            XYSeries line = new XYSeries(TakeOver.getName(basis));
            double value = result.get(basis);
            if (!Double.isNaN(value)) {
                line.add(0.5, value, false);
                line.add(values.length + 0.5, value, false);
            }
            dataset.addSeries(line);
        }
    }

    @Override
    public void saveSnapshot(File file) {
        try {
            ChartUtils.saveChartAsPNG(file, chart, getWidth(), getHeight());
        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }
    }
}
