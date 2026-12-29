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
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import javax.swing.JCheckBox;
import javax.swing.JFormattedTextField;
import org.junit.Test;
import org.openide.util.NbBundle;

public class CalculationPanelTest {

    private final CLT_Input input = new CLT_Input();
    private final CalculationPanel panel = new CalculationPanel(input, null);

    private void onEdt(Runnable steps) throws Exception {
        EventQueue.invokeAndWait(() -> {
            panel.init();
            steps.run();
        });
    }

    private static JFormattedTextField field(Container parent, String name) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JFormattedTextField && name.equals(c.getName())) {
                return (JFormattedTextField) c;
            }
            JFormattedTextField found = c instanceof Container ? field((Container) c, name) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    @Test
    public void unchangedNumberDoesNotSwallowTheNextInput() throws Exception {
        onEdt(() -> {
            // 0 als Long statt 0.0: das Feld meldet eine Änderung, das Modell nicht.
            field(panel, "f0").setValue(0L);
            field(panel, "f1").setValue(100.0);
        });
        assertEquals(100.0, input.getLoad().getN_y(), 0.0);
    }

    @Test
    public void inputAfterAnExternalChangeIsTaken() throws Exception {
        onEdt(() -> {
            input.getLoad().setDeltaH(0.5);
            input.getLoad().setDeltaT(20.0);
            field(panel, "f0").setValue(7.0);
        });
        assertEquals(0.5, ((Number) field(panel, "hyg").getValue()).doubleValue(), 0.0);
        assertEquals(20.0, ((Number) field(panel, "temp").getValue()).doubleValue(), 0.0);
        assertEquals(7.0, input.getLoad().getN_x(), 0.0);
    }

    @Test
    public void switchAndModelFollowEachOther() throws Exception {
        onEdt(() -> {
            JCheckBox box = box(panel);
            assertFalse(box.isSelected());
            box.doClick();
            assertTrue(input.isKeepHygrothermalConstant());
            input.setKeepHygrothermalConstant(false);
            assertFalse(box.isSelected());
        });
    }

    private static JCheckBox box(Container panel) {
        String text = NbBundle.getMessage(CalculationPanel.class, "CLT_CalculationPanel.keepHygrothermalConstant.text");
        for (Component c : panel.getComponents()) {
            if (c instanceof JCheckBox && text.equals(((JCheckBox) c).getText())) {
                return (JCheckBox) c;
            }
        }
        throw new AssertionError(text);
    }
}
