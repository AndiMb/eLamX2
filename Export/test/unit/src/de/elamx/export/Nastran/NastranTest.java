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
package de.elamx.export.Nastran;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class NastranTest {

    @Test
    public void numbersKeepTheirExponent() {
        double[] values = {4.5123456789012345E9, 1.2345678901234E7, 98765.43210987654, 141000.0, 0.35, 0.123456789012345678, 1.7E-9, 1.23456789012345E-9, 0.0};
        for (int digits : new int[]{8, 16}) {
            for (double value : values) {
                for (double signed : new double[]{value, -value}) {
                    String text = FixedFloat.getString(signed, digits);
                    assertEquals(text, digits, text.length());
                    assertEquals(text, signed, Double.parseDouble(text), Math.abs(value) * (digits == 8 ? 0.06 : 1.0E-9));
                }
            }
        }
    }
}
