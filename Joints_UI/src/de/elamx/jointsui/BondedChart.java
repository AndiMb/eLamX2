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
package de.elamx.jointsui;

import de.elamx.core.SnapshotService;
import de.elamx.joints.BondedJointResult;
import java.awt.BorderLayout;
import java.io.File;
import java.io.IOException;
import java.util.function.Consumer;
import javax.swing.JPanel;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.jfree.eLamXChartPanel;
import org.jfree.eLamXChartTheme;
import org.openide.util.Exceptions;
import org.openide.util.NbBundle;

/** Schub- und Schälspannung über der Überlappung. */
final class BondedChart extends JPanel implements Consumer<BondedJointResult>, SnapshotService {

    private final XYSeriesCollection dataset = new XYSeriesCollection();
    private final JFreeChart chart;

    BondedChart() {
        super(new BorderLayout());
        chart = ChartFactory.createXYLineChart("", text("position"), text("stress"), dataset, PlotOrientation.VERTICAL, true, true, false);
        eLamXChartTheme.getInstance().apply(chart);
        add(new eLamXChartPanel(chart), BorderLayout.CENTER);
    }

    private static String text(String key) {
        return NbBundle.getMessage(BondedChart.class, "BondedChart." + key);
    }

    @Override
    public void accept(BondedJointResult result) {
        dataset.removeAllSeries();
        if (result != null) {
            add("shear", result.positions(), result.shear());
            if (result.peel() != null) {
                add("peel", result.positions(), result.peel());
            }
        }
    }

    private void add(String key, double[] x, double[] y) {
        XYSeries series = new XYSeries(text(key));
        for (int i = 0; i < x.length; i++) {
            series.add(x[i], y[i], false);
        }
        dataset.addSeries(series);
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
