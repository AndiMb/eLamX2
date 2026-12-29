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
package de.elamx.clt.plate.AdditionalStiffeners;

import static org.junit.Assert.assertEquals;

import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class StiffenerEventTest {

    /** Ohne Ereignis fragt das Programm beim Schließen nicht nach dem Speichern. */
    @Test
    public void densityIsReported() {
        List<PropertyChangeEvent> events = new ArrayList<>();
        I_StiffenerProperties i = new I_StiffenerProperties();
        T_StiffenerProperties t = new T_StiffenerProperties();
        i.addPropertyChangeListener(events::add);
        t.addPropertyChangeListener(events::add);
        i.setRho(1.6e-9);
        t.setRho(2.7e-9);

        assertEquals(2, events.size());
        assertEquals(I_StiffenerProperties.PROP_Rho, events.get(0).getPropertyName());
        assertEquals(0.0, events.get(0).getOldValue());
        assertEquals(1.6e-9, events.get(0).getNewValue());
        assertEquals(2.7e-9, events.get(1).getNewValue());
    }
}
