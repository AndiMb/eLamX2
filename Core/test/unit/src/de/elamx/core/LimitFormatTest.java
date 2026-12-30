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
package de.elamx.core;

import static org.junit.Assert.assertEquals;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import org.junit.After;
import org.junit.Test;

/** Ein nicht erfüllter Nachweis darf nie mit einer Zahl erscheinen, die erfüllt aussieht, und umgekehrt. */
public class LimitFormatTest {

    private final ELamXDecimalFormat reserve = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_RESERVE_FACTOR);

    private static String format(String pattern, double value) {
        return LimitFormat.format(new DecimalFormat(pattern, new DecimalFormatSymbols(Locale.US)), value, 1.0);
    }

    @After
    public void restore() {
        reserve.setRoundingMode(RoundingMode.HALF_EVEN);
    }

    @Test
    public void showsTheSideOfTheLimit() {
        assertEquals("0.9996", format("0.0##", 0.9996));
        assertEquals("0.99996", format("0.0##", 0.99996));
        assertEquals("1.0004", format("0.0##", 1.0004));
        assertEquals("1.00004", format("0.00##", 1.00004));
        assertEquals("0.96", format("0", 0.96));
        assertEquals("1.4", format("0", 1.4));
        assertEquals("0.9999999999999999", format("0.0##", Math.nextDown(1.0)));
        assertEquals("1.0000000000000002", format("0.0##", Math.nextUp(1.0)));
    }

    /** Auch bei Mustern mit Exponent, Tausendertrennzeichen, Prozent und festen Stellen. */
    @Test
    public void followsThePatternOfTheUser() {
        assertEquals("9.9996E-1", format("0.0##E0", 0.99996));
        assertEquals("0.9996", format("#,##0.00#", 0.9996));
        assertEquals("99.99996%", format("0.0##%", 0.9999996));
        assertEquals("1.00004", format("0.000", 1.00004));
        assertEquals("RF 0.9996", format("'RF' 0.0", 0.9996));
    }

    @Test
    public void leavesOtherValuesAlone() {
        for (double value : new double[]{1.0, 0.9994, 1.0006, 0.0, -1.0, 12.3456, 1234.5678, 1.0E-7, Double.NaN, Double.POSITIVE_INFINITY}) {
            for (String pattern : new String[]{"0.0##", "0.00##", "#,##0.0##", "0.0##E0"}) {
                assertEquals(new DecimalFormat(pattern, new DecimalFormatSymbols(Locale.US)).format(value), format(pattern, value));
            }
        }
    }

    @Test
    public void otherLimits() {
        DecimalFormat format = new DecimalFormat("0.000", new DecimalFormatSymbols(Locale.US));
        assertEquals("0.0499", LimitFormat.format(format, 0.0499, 0.05));
        assertEquals("0.0501", LimitFormat.format(format, 0.0501, 0.05));
        assertEquals("0.050", LimitFormat.format(format, 0.05, 0.05));
    }

    private static String shown(String key, double value) {
        return GlobalProperties.getDefault().format(key, value).replace(',', '.');
    }

    @Test
    public void onlyComparedQuantitiesHaveALimit() {
        assertEquals("0.9996", shown(GlobalProperties.FORMAT_RESERVE_FACTOR, 0.9996));
        assertEquals("0.99996", shown(GlobalProperties.FORMAT_EIGENVALUE, 0.99996));
        assertEquals("1.0", shown(GlobalProperties.FORMAT_THICKNESS, 0.9996));
    }

    /** Die Option „Abrunden“ gilt weiter, aber nicht für die Auslastung: Dort läge sie auf der unsicheren Seite. */
    @Test
    public void roundingDown() {
        reserve.setRoundingMode(RoundingMode.DOWN);
        assertEquals("1.234", shown(GlobalProperties.FORMAT_RESERVE_FACTOR, 1.2349));
        assertEquals("0.999", shown(GlobalProperties.FORMAT_RESERVE_FACTOR, 0.9996));
        assertEquals("1.0004", shown(GlobalProperties.FORMAT_RESERVE_FACTOR, 1.0004));
        assertEquals("1.235", GlobalProperties.getDefault().formatUtilization(1.2349).replace(',', '.'));
        assertEquals("0.9996", GlobalProperties.getDefault().formatUtilization(0.9996).replace(',', '.'));
        assertEquals("1.0004", GlobalProperties.getDefault().formatUtilization(1.0004).replace(',', '.'));
        assertEquals(RoundingMode.DOWN, reserve.getRoundingMode());
        assertEquals(3, reserve.getMaximumFractionDigits());
    }

    /** Fünf Nachkommastellen und Spaltenbreite bleiben, nur eine 1 wird nicht aus einem kleineren Wert. */
    @Test
    public void textOfTheBatchRun() {
        assertEquals(" 9.99999E-01", text(0.9999996));
        assertEquals(" 9.99999E-01", text(Math.nextDown(1.0)));
        for (double value : new double[]{1.0, 1.0000001, 0.9999994, 0.99999, 0.5, -3.0, 0.0, 1.0E10, Double.POSITIVE_INFINITY, Double.NaN}) {
            assertEquals(String.format(Locale.ENGLISH, "%12.5E", value), text(value));
        }
    }

    private static String text(double value) {
        return String.format(Locale.ENGLISH, "%12.5E", LimitFormat.forText(value));
    }
}
