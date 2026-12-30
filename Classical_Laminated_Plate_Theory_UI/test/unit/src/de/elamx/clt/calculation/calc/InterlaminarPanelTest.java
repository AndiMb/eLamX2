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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Input;
import de.elamx.clt.CLT_Laminate;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Interlaminar;
import de.elamx.laminate.Laminat;
import java.awt.Component;
import java.awt.EventQueue;
import javax.swing.JToggleButton;
import org.junit.Test;

public class InterlaminarPanelTest {

    /** Zugeklappt zeigt das Fenster sonst nur die größeren Reservefaktoren der Lagentabelle. */
    @Test
    public void collapsedSectionStillShowsTheReserveFactor() throws Exception {
        DefaultMaterial material = new DefaultMaterial("m", "M", 141000.0, 9340.0, 0.35, 4500.0, 0.0, false);
        material.putAdditionalValue(Interlaminar.R13, 100.0);
        material.putAdditionalValue(Interlaminar.R23, 100.0);
        Laminat laminat = new Laminat("l", "Laminat", false);
        laminat.addLayer(new DataLayer("1", "", material, 0.0, 1.0, null));
        CLT_Input input = new CLT_Input();
        EventQueue.invokeAndWait(() -> {
            InterlaminarPanel panel = new InterlaminarPanel(input);
            CLT_Laminate laminate = new CLT_Laminate(laminat);
            panel.calculate(laminate);
            JToggleButton header = header(panel);
            String title = header.getText();

            // Parabel mit dem Höchstwert 1,5 Q / t = 120 MPa
            input.setQ_x(80.0);
            panel.calculate(laminate);
            assertFalse(header.isSelected());
            assertTrue(header.getText(), header.getText().startsWith(title) && header.getText().replace(',', '.').contains("0.83"));
            header.doClick();
            assertEquals(title, header.getText());
            header.doClick();
            input.setQ_x(0.0);
            panel.calculate(laminate);
            assertEquals(title, header.getText());
        });
    }

    private static JToggleButton header(InterlaminarPanel panel) {
        for (Component c : panel.getComponents()) {
            if (c instanceof JToggleButton button) {
                return button;
            }
        }
        throw new AssertionError();
    }
}
