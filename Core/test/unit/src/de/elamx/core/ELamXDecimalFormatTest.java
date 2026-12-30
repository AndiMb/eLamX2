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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.text.ParsePosition;
import java.util.Locale;
import javax.swing.JFormattedTextField;
import javax.swing.text.NumberFormatter;
import org.junit.Test;

public class ELamXDecimalFormatTest {

    private final ELamXDecimalFormat german = new ELamXDecimalFormat("0.0##", new DecimalFormatSymbols(Locale.GERMANY));
    private final ELamXDecimalFormat english = new ELamXDecimalFormat("0.0##", new DecimalFormatSymbols(Locale.US));

    @Test
    public void readsWholeNumbersOnly() throws ParseException {
        assertEquals(0.35, german.parse("0,35").doubleValue(), 0.0);
        assertEquals(0.35, german.parse(" 0,35 ").doubleValue(), 0.0);
        assertEquals(-1.7E-9, german.parse("-1,7e-9").doubleValue(), 0.0);
        assertEquals(1.5E5, english.parse("+1.5E+5").doubleValue(), 0.0);
        assertEquals(12, german.parse("12").intValue());
        for (String text : new String[]{"0.35", "1.5", "12abc", "abc", "", "1,5,5", "+-3", "-"}) {
            assertThrows(text, ParseException.class, () -> german.parse(text));
        }
        assertThrows(ParseException.class, () -> english.parse("0,35"));
    }

    @Test
    public void textFieldsKeepTheirValue() throws ParseException {
        JFormattedTextField field = new JFormattedTextField(new NumberFormatter(german));
        field.setValue(7.0);
        field.setText("1.5");
        assertThrows(ParseException.class, field::commitEdit);
        assertEquals(7.0, field.getValue());
        field.setText("1,5");
        field.commitEdit();
        assertEquals(1.5, ((Number) field.getValue()).doubleValue(), 0.0);
    }

    /** Mit einem Format mit Tausendertrennzeichen in den Optionen wurde aus „0.125“ sonst 125 und aus „1.5“ 15. */
    @Test
    public void groupsMustBeComplete() throws ParseException {
        ELamXDecimalFormat grouped = new ELamXDecimalFormat("#,##0.0##", new DecimalFormatSymbols(Locale.GERMANY));
        for (String text : new String[]{"0.125", "1.5", "4.80", "1234.567", "1.0000", "-0.125", "1..000", ".125", "1.5E3"}) {
            assertThrows(text, ParseException.class, () -> grouped.parse(text));
            assertNull(text, grouped.parse(text, new ParsePosition(0)));
        }
        for (double value : new double[]{0.125, -7.5, 1000.0, 1234.567, -140000.0, 1.0E9}) {
            assertEquals(value, grouped.parse(grouped.format(value)).doubleValue(), 0.0);
        }
        assertEquals(140000.0, grouped.parse("140000").doubleValue(), 0.0);
        assertEquals(1.0, grouped.parse("1,000").doubleValue(), 0.0);
    }
}
