/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Input;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.calculation.CalculationModuleData;
import de.elamx.clt.calculation.batchrun.CalculationOutputWriterServiceImpl;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.ReserveFactor;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringWriter;
import java.util.UUID;
import org.junit.Test;

/** Ein Reservefaktor knapp unter 1 sieht nirgends erfüllt aus. */
public class ReserveFactorTextTest {

    private final Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Test", false);
    private final CLT_Laminate clt;

    {
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "M", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        laminat.addLayer(new DataLayer(UUID.randomUUID().toString(), "Lage", material, 0.0, 0.5));
        // meldet sich selbst im Lookup des Laminats an
        clt = new CLT_Laminate(laminat);
    }

    private CLT_LayerResult[] results(double upper, double lower) {
        StressStrainState state = new StressStrainState(new double[3], new double[3]);
        StressStrainState[] states = {state, state};
        return new CLT_LayerResult[]{new CLT_LayerResult(laminat.getLayers().get(0), clt.getCLTLayers()[0], states, states,
                new ReserveFactor("", lower), new ReserveFactor("", upper), false)};
    }

    @Test
    public void tableAndOverview() {
        ResultTableModel model = new ResultTableModel();
        model.setLayerResults(results(0.9996, 1.0004));
        assertEquals("0.9996", model.getValueAt(0, 9).toString().replace(',', '.'));
        assertEquals("1.0004", model.getValueAt(1, 9).toString().replace(',', '.'));
        assertEquals("0.99996", LoadCaseOverview.format(0.99996).replace(',', '.'));
    }

    @Test
    public void textFiles() throws Exception {
        CLT_Input input = new CLT_Input();
        StringWriter saved = new StringWriter();
        ResultWriter.writeResults(saved, laminat, input.getLoad(), input.getStrains(), results(0.9999999, 1.0000001));
        ByteArrayOutputStream batch = new ByteArrayOutputStream();
        new CalculationOutputWriterServiceImpl().writeResults(new PrintStream(batch), new CalculationModuleData(laminat, input), input.getLoad(),
                input.getStrains(), results(0.9999999, 1.0000001));
        for (String text : new String[]{saved.toString(), batch.toString()}) {
            assertTrue(text, text.lines().anyMatch(line -> line.contains(" upper ") && line.endsWith("  9.99999E-01")));
            assertTrue(text, text.lines().anyMatch(line -> line.contains(" lower ") && line.endsWith("  1.00000E+00")));
        }
    }
}
