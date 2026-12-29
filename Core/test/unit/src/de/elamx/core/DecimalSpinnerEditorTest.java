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
package de.elamx.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import org.junit.Test;

public class DecimalSpinnerEditorTest {

    private final char decimal = new DecimalFormatSymbols(GlobalProperties.getDefault().getActualLocale()).getDecimalSeparator();
    private final char other = decimal == ',' ? '.' : ',';

    private static JSpinner spinner(SpinnerNumberModel model) {
        JSpinner spinner = new JSpinner(model);
        spinner.setEditor(new DecimalSpinnerEditor(spinner));
        return spinner;
    }

    private static void type(JSpinner spinner, String text) throws ParseException {
        ((JSpinner.NumberEditor) spinner.getEditor()).getTextField().setText(text);
        spinner.commitEdit();
    }

    @Test
    public void readsOnlyCompleteNumbers() throws Exception {
        JSpinner spinner = spinner(new SpinnerNumberModel(1.0, 0.1, 50.0, 0.1));
        type(spinner, "2" + decimal + "5");
        assertEquals(2.5, spinner.getValue());
        assertThrows(ParseException.class, () -> type(spinner, "1" + other + "5"));
        assertThrows(ParseException.class, () -> type(spinner, "12abc"));
        assertEquals(2.5, spinner.getValue());
    }

    @Test
    public void keepsLimitsAndIntegers() throws Exception {
        JSpinner spinner = spinner(new SpinnerNumberModel(10, 1, 20, 1));
        type(spinner, "12");
        assertEquals(12, spinner.getValue());
        assertThrows(ParseException.class, () -> type(spinner, "21"));
        assertThrows(ParseException.class, () -> type(spinner, "3" + decimal + "5"));
        assertEquals(12, spinner.getValue());
    }
}
