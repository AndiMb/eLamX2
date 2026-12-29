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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Input;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.laminate.Laminat;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.UUID;
import org.junit.Test;

public class ResultWriterTest {

    private final Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Test", false);
    private final CLT_Input input = new CLT_Input();

    {
        // meldet sich selbst im Lookup des Laminats an
        new CLT_Laminate(laminat);
    }

    private void write(Writer out) throws IOException {
        ResultWriter.writeResults(out, laminat, input.getLoad(), input.getStrains(), new CLT_LayerResult[0]);
    }

    @Test
    public void writesHeadAndLoads() throws Exception {
        StringWriter out = new StringWriter();
        write(out);
        assertTrue(out.toString().startsWith("eLamX 2 - Module Calculation"));
        assertTrue(out.toString().contains("Hygrothermal loads :"));
    }

    @Test
    public void namesConstantTemperatureOnlyWhenOn() throws Exception {
        StringWriter[] out = {new StringWriter(), new StringWriter(), new StringWriter()};
        write(out[0]);
        ResultWriter.writeResults(out[1], laminat, input.getLoad(), input.getStrains(), new CLT_LayerResult[0], false);
        ResultWriter.writeResults(out[2], laminat, input.getLoad(), input.getStrains(), new CLT_LayerResult[0], true);
        assertEquals(out[0].toString(), out[1].toString());
        assertTrue(out[2].toString().contains("RF applies to the mechanical loads only"));
    }

    @Test
    public void reportsAFailedWrite() {
        assertThrows(IOException.class, () -> write(new Writer() {
            @Override
            public void write(char[] buffer, int offset, int length) throws IOException {
                throw new IOException("Datenträger voll");
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        }));
    }
}
