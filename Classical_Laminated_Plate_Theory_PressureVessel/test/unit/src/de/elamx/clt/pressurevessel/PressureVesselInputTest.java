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

import java.beans.PropertyChangeListener;
import org.junit.Test;

public class PressureVesselInputTest {

    /** Der Optimierer schaltet die Ereignisse kurz ab. Ein Fenster muss sich auch dann abmelden können. */
    @Test
    public void listenerCanBeRemovedWithoutEvents() {
        int[] events = new int[1];
        PropertyChangeListener listener = evt -> events[0]++;
        PressureVesselInput input = new PressureVesselInput();
        input.addPropertyChangeListener(listener);
        input.setNotify(false);
        input.removePropertyChangeListener(listener);
        input.setNotify(true);
        input.setPressure(2.0);
        assertEquals(0, events[0]);
    }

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
}
