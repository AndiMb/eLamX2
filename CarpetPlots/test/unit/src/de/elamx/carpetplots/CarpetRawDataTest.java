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
package de.elamx.carpetplots;

import static org.junit.Assert.assertEquals;

import java.io.StringWriter;
import java.util.Locale;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.junit.After;
import org.junit.Test;
import org.openide.util.NbBundle;

public class CarpetRawDataTest {

    private final Locale before = Locale.getDefault();

    @After
    public void restoreLocale() {
        Locale.setDefault(before);
    }

    @Test
    public void writesFullPrecisionWithPoint() throws Exception {
        Locale.setDefault(Locale.GERMANY);
        XYSeriesCollection dataset = new XYSeriesCollection();
        for (String key : new String[]{"0,0", "10,0", "bound"}) {
            XYSeries series = new XYSeries(key);
            series.add(0.5, 12345.678912345);
            dataset.addSeries(series);
        }
        StringWriter out = new StringWriter();
        MaterialCarpetPlotTopComponent.writeRawData(out, dataset);
        String caption = NbBundle.getMessage(MaterialCarpetPlotTopComponent.class, "CarpetPlot.yaxis.caption");
        String block = "0° -> %s %%%n+/-45° [%%]\t" + caption + "%n0.5\t12345.678912345%n%n";
        assertEquals(String.format(block, "0.0") + String.format(block, "10.0"), out.toString());
    }
}
