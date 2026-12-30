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
package de.elamx.clt.pressurevessel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

public class PressureVesselInputTest {

    @Test
    public void copyHasAllProperties() {
        PressureVesselInput input = new PressureVesselInput();
        input.setPressure(2.0);
        input.setRadius(300.0);
        input.setRadiusType(PressureVesselInput.RADIUSTYPE_OUTER);
        PressureVesselInput copy = input.copy();
        assertEquals(2.0, copy.getPressure(), 0.0);
        assertEquals(300.0, copy.getRadius(), 0.0);
        assertEquals(PressureVesselInput.RADIUSTYPE_OUTER, copy.getRadiusType());
    }

    /** Ist die Wand dicker als der Radius, dreht sich sonst das Vorzeichen der Last um. */
    @Test
    public void tooSmallRadiusIsReported() {
        PressureVesselInput input = new PressureVesselInput();
        input.setRadius(10.0);
        input.setRadiusType(PressureVesselInput.RADIUSTYPE_OUTER);
        input.checkInput(9.9);
        assertThrows(ArithmeticException.class, () -> input.checkInput(10.1));
        input.setRadiusType(PressureVesselInput.RADIUSTYPE_MEAN);
        input.checkInput(19.9);
        assertThrows(ArithmeticException.class, () -> input.checkInput(20.1));
        input.setRadiusType(PressureVesselInput.RADIUSTYPE_INNER);
        input.checkInput(100.0);
        input.setRadius(-1.0);
        assertThrows(ArithmeticException.class, () -> input.checkInput(1.0));
    }
}
