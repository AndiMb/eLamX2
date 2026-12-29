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
package de.elamx.clt.view3d;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Input;
import de.elamx.core.RawDataExportService;
import java.awt.EventQueue;
import java.io.IOException;
import java.io.StringWriter;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

public class CLT3DViewTopComponentTest {

    private static String export(CLT3DViewTopComponent window) throws Exception {
        String[] text = new String[1];
        EventQueue.invokeAndWait(() -> {
            StringWriter out = new StringWriter();
            try {
                window.getLookup().lookup(RawDataExportService.class).export(out);
            } catch (IOException ex) {
                throw new AssertionError(ex);
            }
            text[0] = out.toString();
        });
        return text[0];
    }

    /** Wartet, bis die Ansicht etwas zeigt. */
    private static String shown(CLT_Input input, double... strains) throws Exception {
        CLT3DViewTopComponent[] window = new CLT3DViewTopComponent[1];
        EventQueue.invokeAndWait(() -> {
            window[0] = new CLT3DViewTopComponent(input);
            for (double strain : strains) {
                input.getStrains().setEpsilon_x(strain);
            }
        });
        CountDownLatch shown = new CountDownLatch(1);
        Runnable[] check = new Runnable[1];
        check[0] = () -> {
            if (window[0].isIdle()) {
                shown.countDown();
            } else {
                EventQueue.invokeLater(check[0]);
            }
        };
        EventQueue.invokeLater(check[0]);
        assertTrue(shown.await(30, TimeUnit.SECONDS));
        String text = export(window[0]);
        EventQueue.invokeAndWait(window[0]::componentClosed);
        return text;
    }

    @Test
    public void showsTheLastOfSeveralQuickChanges() throws Exception {
        CLT_Input expected = new CLT_Input();
        expected.getStrains().setEpsilon_x(0.02);
        String image = shown(expected);
        assertNotEquals(image, shown(new CLT_Input()));
        assertEquals(image, shown(new CLT_Input(), 0.3, 0.1, 0.05, 0.02));
    }
}
