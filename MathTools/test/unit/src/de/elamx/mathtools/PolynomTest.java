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
package de.elamx.mathtools;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PolynomTest {

    /** (x² + 2x + 5)(x² - x + 4) mal 1e-5, wie bei Nachgiebigkeiten */
    @Test
    public void rootsDoNotDependOnScale() {
        double[] coefficients = {20.0, 3.0, 7.0, 1.0, 1.0};
        for (double factor : new double[]{1.0, 1.0E-5, 1.0E-12, 1.0E9}) {
            double[] scaled = new double[coefficients.length];
            for (int i = 0; i < scaled.length; i++) {
                scaled[i] = factor * coefficients[i];
            }
            Polynom polynom = new Polynom(scaled);
            polynom.calcRoots();
            assertRoot(polynom, -1.0, 2.0, 1.0E-12);
            assertRoot(polynom, 0.5, Math.sqrt(3.75), 1.0E-12);
        }
    }

    @Test
    public void doubleRoot() {
        Polynom polynom = new Polynom(new double[]{1.0E-5, 0.0, 2.0E-5, 0.0, 1.0E-5});
        polynom.calcRoots();
        for (int i = 0; i < 4; i++) {
            assertEquals(1.0, polynom.getRoots()[i].getBetrag(), 1.0E-6);
            assertEquals(i % 2 == 0 ? 1.0 : -1.0, polynom.getRoots()[i].getIm(), 1.0E-6);
        }
    }

    @Test
    public void coefficientsAreNotChanged() {
        double[] coefficients = {20.0, 3.0, 7.0, 1.0, 1.0};
        new Polynom(coefficients).calcRoots();
        assertEquals(20.0, coefficients[0], 0.0);
    }

    private static void assertRoot(Polynom polynom, double re, double im, double tolerance) {
        double distance = Double.MAX_VALUE;
        for (int i = 0; i < 4; i += 2) {
            distance = Math.min(distance, polynom.getRoots()[i].subtract(new Complex(re, im)).getBetrag());
            assertEquals(-polynom.getRoots()[i].getIm(), polynom.getRoots()[i + 1].getIm(), 0.0);
        }
        assertTrue("Abstand " + distance, distance < tolerance);
    }
}
