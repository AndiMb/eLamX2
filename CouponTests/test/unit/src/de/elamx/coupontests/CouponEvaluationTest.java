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
package de.elamx.coupontests;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.core.GlobalProperties;
import de.elamx.core.RawQuantity;
import java.text.DecimalFormatSymbols;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;

/** Vergleichswerte aus einer unabhängigen Rechnung (SciPy); die Messwerte sind der veröffentlichte Vergleichsfall zu STAT17. */
public class CouponEvaluationTest {

    private static final double[] DATA = {137.4438, 139.5395, 150.8900, 141.4474, 141.8203, 151.8821, 143.9245, 132.9732, 136.6419,
        138.1723, 148.7668, 143.2830, 143.5429, 141.7023, 137.4732, 152.3380, 144.1589, 128.5218};

    @Test
    public void normalDistributionIsExactInTheTails() {
        assertEquals(0.5, NormalDistribution.cumulative(0.0), 0.0);
        assertEquals(0.9, NormalDistribution.cumulative(ToleranceFactor.B_QUANTILE), 1.0E-15);
        assertEquals(0.99, NormalDistribution.cumulative(ToleranceFactor.A_QUANTILE), 1.0E-15);
        assertEquals(1.0, NormalDistribution.cumulative(-3.0) / 0.0013498980316300957, 1.0E-12);
        assertEquals(1.0, NormalDistribution.cumulative(-10.0) / 7.61985302416047E-24, 1.0E-12);
        assertEquals(1.0, NormalDistribution.cumulative(-2.999999999) / NormalDistribution.cumulative(-3.000000001), 1.0E-8);
        assertEquals(0.0, NormalDistribution.cumulative(-60.0), 0.0);
        assertEquals(1.0, NormalDistribution.cumulative(60.0), 0.0);
    }

    @Test
    public void toleranceFactors() {
        int[] n = {3, 5, 6, 10, 18, 30, 55, 100};
        double[] b = {6.155281, 3.406633, 3.006257, 2.35464, 1.973795, 1.777329, 1.625842, 1.526749};
        double[] a = {10.55273, 5.741085, 5.061989, 3.981118, 3.370332, 3.063901, 2.832604, 2.683958};
        for (int i = 0; i < n.length; i++) {
            assertEquals(b[i], ToleranceFactor.get(n[i], ToleranceFactor.B_QUANTILE), 1.0E-6);
            assertEquals(a[i], ToleranceFactor.get(n[i], ToleranceFactor.A_QUANTILE), 6.0E-6);
        }
        // Sehr viele Proben: Es bleibt das Quantil der Normalverteilung, von oben
        double large = ToleranceFactor.get(100000, ToleranceFactor.B_QUANTILE);
        assertTrue(large > ToleranceFactor.B_QUANTILE);
        assertEquals(ToleranceFactor.B_QUANTILE, large, 0.01);
        assertThrows(IllegalArgumentException.class, () -> ToleranceFactor.get(2, ToleranceFactor.B_QUANTILE));
    }

    @Test
    public void referenceData() {
        CouponResult result = CouponEvaluation.evaluate(DATA, "MPa", false);
        assertEquals(141.917883333, result.mean(), 1.0E-8);
        assertEquals(6.39787817, result.deviation(), 1.0E-8);
        assertEquals(0.0450815501, result.cv(), 1.0E-9);
        assertEquals(result.cv(), result.usedCv(), 0.0);
        assertEquals(129.289783143, result.bBasis(), 1.0E-7);
        assertEquals(120.354909894, result.aBasis(), 1.0E-7);
        assertEquals(0.464813180, result.significance(), 1.0E-8);
        assertEquals(0.284972578, value(result, "coupon.ad"), 1.0E-8);
        // STAT17 gibt 129,287 und 120,336 an
        assertEquals(129.287, result.bBasis(), 0.02);
        assertEquals(120.336, result.aBasis(), 0.02);
        assertEquals(1, result.raw().notes().size());
    }

    @Test
    public void modifiedCv() {
        CouponResult result = CouponEvaluation.evaluate(DATA, "MPa", true);
        assertEquals(0.0625407751, result.usedCv(), 1.0E-9);
        assertEquals(124.399160677, result.bBasis(), 1.0E-7);
        assertEquals(112.003981351, result.aBasis(), 1.0E-7);
        // Streuung und Test beschreiben weiter die gemessenen Werte
        assertEquals(6.39787817, result.deviation(), 1.0E-8);
        assertEquals(0.464813180, result.significance(), 1.0E-8);
        for (double cv = 0.0; cv < 0.2; cv += 0.001) {
            assertTrue(CouponEvaluation.getModifiedCv(cv) >= cv);
            assertTrue(CouponEvaluation.getModifiedCv(cv) >= 0.06);
        }
    }

    @Test
    public void orderAndUnitDoNotMatter() {
        double[] reversed = new double[DATA.length];
        for (int i = 0; i < DATA.length; i++) {
            reversed[i] = DATA[DATA.length - 1 - i] * 1.0E-3;
        }
        CouponResult expected = CouponEvaluation.evaluate(DATA, "MPa", false);
        CouponResult result = CouponEvaluation.evaluate(reversed, "GPa", false);
        assertEquals(expected.aBasis() * 1.0E-3, result.aBasis(), 1.0E-12);
        assertEquals(expected.significance(), result.significance(), 1.0E-10);
    }

    @Test
    public void equalValuesHaveNoBasisValues() {
        double[] equal = {0.1, 0.1, 0.1, 0.1, 0.1, 0.1};
        CouponResult result = CouponEvaluation.evaluate(equal, "MPa", false);
        assertEquals(0.0, result.deviation(), 0.0);
        assertTrue(Double.isNaN(result.bBasis()) && Double.isNaN(result.aBasis()) && Double.isNaN(result.significance()));
        CouponResult modified = CouponEvaluation.evaluate(equal, "MPa", true);
        assertEquals(0.1 * (1.0 - 0.06 * modified.kB()), modified.bBasis(), 1.0E-12);
    }

    @Test
    public void fewAndStrangeValuesAreMentioned() {
        CouponResult three = CouponEvaluation.evaluate(new double[]{100.0, 110.0, 120.0}, "MPa", false);
        // Für drei Werte ist der Test nicht erklärt; der A-Wert 110 − 10,55·10 ist noch positiv
        assertTrue(Double.isNaN(three.significance()));
        assertEquals(4.4727, three.aBasis(), 1.0E-4);
        assertEquals(3, three.raw().notes().size());
        CouponResult spread = CouponEvaluation.evaluate(new double[]{50.0, 110.0, 170.0}, "MPa", false);
        assertTrue(spread.bBasis() < 0.0);
        assertEquals(4, spread.raw().notes().size());
        double[] outlier = DATA.clone();
        outlier[3] = 300.0;
        assertTrue(CouponEvaluation.evaluate(outlier, "MPa", false).significance() < 0.05);
        double[] many = new double[100];
        Arrays.fill(many, 100.0);
        many[0] = 101.0;
        assertEquals(0.0, CouponEvaluation.evaluate(many, "MPa", false).significance(), 1.0E-6);
        assertThrows(IllegalArgumentException.class, () -> CouponEvaluation.evaluate(new double[]{1.0, 2.0}, "MPa", false));
        assertThrows(IllegalArgumentException.class, () -> CouponEvaluation.evaluate(new double[]{1.0, 2.0, -3.0}, "MPa", false));
        assertThrows(IllegalArgumentException.class, () -> CouponEvaluation.evaluate(new double[]{1.0, 2.0, Double.NaN}, "MPa", false));
    }

    @Test
    public void readsPastedLists() {
        double[] expected = {137.4, 139.5, 1.0E3};
        for (String text : List.of("137.4 139.5 1000", "137,4\t139,5\n1e3", "137,4; 139,5; 1000;", "137.4, 139.5, 1000", " 137,4\r\n139,5\r\n1E+3 ")) {
            assertArrayEquals(text, expected, CouponValues.parse(text), 0.0);
        }
        assertEquals(0, CouponValues.parse("  \n").length);
        for (String text : List.of("1.234,5", "137.4,139.5", "1,2,3", "abc", "0", "-5", "NaN", "1e999", "137.4 MPa", "0x10")) {
            assertThrows(text, IllegalArgumentException.class, () -> CouponValues.parse(text));
        }
        assertArrayEquals(DATA, CouponValues.parse(CouponValues.fromFile(CouponValues.toFile(DATA))), 0.0);
    }

    /** „1.000“ kann bei deutschem Format 1 oder 1000 sein, „1,000“ bei englischem. */
    @Test
    public void ambiguousValuesAreRejected() {
        GlobalProperties properties = GlobalProperties.getDefault();
        boolean before = properties.isUseENUS();
        try {
            for (boolean english : new boolean[]{false, true}) {
                properties.useUSLocale(english);
                char decimal = new DecimalFormatSymbols(properties.getActualLocale()).getDecimalSeparator();
                char other = decimal == ',' ? '.' : ',';
                for (String text : List.of("1#000", "4#800 5#100 4#950", "950 1#050 1100", "137#412;139#503")) {
                    IllegalArgumentException ex = assertThrows(text, IllegalArgumentException.class, () -> CouponValues.parse(text.replace('#', other)));
                    assertFalse(ex.getMessage(), ex.getMessage().contains("{"));
                    for (char sign : new char[]{'.', ','}) {
                        assertThrows(text, IllegalArgumentException.class, () -> CouponValues.parseLoaded(text.replace('#', sign)));
                    }
                    // Das eingestellte Dezimalzeichen ist eindeutig
                    CouponValues.parse(text.replace('#', decimal));
                }
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> CouponValues.parse("4" + other + "800"));
                assertTrue(ex.getMessage(), ex.getMessage().contains("4800") && ex.getMessage().contains("4" + decimal + "800"));
                // Andere Werte der Reihe zeigen, dass es ein Dezimalzeichen ist
                assertArrayEquals(new double[]{137.412, 139.5}, CouponValues.parse("137#412 139#5".replace('#', other)), 0.0);
                assertArrayEquals(new double[]{0.125, 1.25}, CouponValues.parse("0#125 1#250".replace('#', other)), 0.0);
                assertArrayEquals(new double[]{1234.567, 1.0}, CouponValues.parse("1234#567 1#000".replace('#', other)), 0.0);
                double[] thousandths = {137.412, 139.503, 1.234, 1.234E-9, 1.0E10};
                assertEquals("137.412 139.503 1.234 1.234E-9 1.0E10", CouponValues.toFile(thousandths));
                assertArrayEquals(thousandths, CouponValues.parse(CouponValues.fromFile(CouponValues.toFile(thousandths))), 0.0);
                assertArrayEquals(thousandths, CouponValues.parseLoaded(CouponValues.fromFile(CouponValues.toFile(thousandths))), 0.0);
                assertArrayEquals(new double[]{137.412, 139.5}, CouponValues.parseLoaded("137#412 139#5".replace('#', other)), 0.0);
                assertEquals("1,234 x", CouponValues.fromFile("1,234 x"));
            }
        } finally {
            properties.useUSLocale(before);
        }
    }

    @Test
    public void units() {
        assertEquals(StrengthUnit.KSI, StrengthUnit.find("ksi"));
        assertEquals(689.4757293, StrengthUnit.KSI.toMPa(100.0), 1.0E-6);
        assertEquals(StrengthUnit.KSI.toMPa(1.0), StrengthUnit.PSI.toMPa(1000.0), 1.0E-12);
        assertNull(StrengthUnit.find("N"));
    }

    private static double value(CouponResult result, String id) {
        for (RawQuantity quantity : result.raw().quantities()) {
            if (quantity.id().equals(id)) {
                return quantity.values()[0][0];
            }
        }
        throw new AssertionError(id);
    }
}
