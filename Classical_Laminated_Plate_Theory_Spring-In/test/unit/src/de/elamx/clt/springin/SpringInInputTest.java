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
package de.elamx.clt.springin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class SpringInInputTest {

    /** Ohne Ereignis fragt das Programm beim Schließen nicht nach dem Speichern. */
    @Test
    public void baseTemperatureIsReported() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        SpringInInput input = new SpringInInput();
        input.addPropertyChangeListener(events::add);
        input.setBaseTemp(20.0);

        assertEquals(1, events.size());
        assertEquals(SpringInInput.PROP_BASETEMP, events.get(0).getPropertyName());
        assertEquals(25.0, events.get(0).getOldValue());
        assertEquals(20.0, events.get(0).getNewValue());
    }

    /** Auch das Modell: Seine Parameter sind in der Oberfläche änderbar. */
    @Test
    public void copyHasAllProperties() {
        SpringInInput input = new SpringInInput(new SimpleRadfordSpringInModel("Modell"), 85.0, 11.0, 4.0E-5, 21.0, 175.0, true, false);
        SpringInInput copy = input.copy();
        assertNotSame(input.getModel(), copy.getModel());
        assertEquals(SimpleRadfordSpringInModel.class, copy.getModel().getClass());
        assertEquals("Modell", copy.getModel().getName());
        assertEquals(85.0, copy.getAngle(), 0.0);
        assertEquals(11.0, copy.getRadius(), 0.0);
        assertEquals(4.0E-5, copy.getAlphat_thick(), 0.0);
        assertEquals(21.0, copy.getBaseTemp(), 0.0);
        assertEquals(175.0, copy.getHardeningTemp(), 0.0);
        assertEquals(true, copy.isUseAutoCalcAlphat_thick());
        assertEquals(false, copy.isZeroDegAsCircumDir());
    }
}
