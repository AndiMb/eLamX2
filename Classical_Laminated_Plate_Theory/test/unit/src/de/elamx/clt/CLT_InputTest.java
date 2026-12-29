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
package de.elamx.clt;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;

import java.beans.PropertyChangeListener;
import org.junit.Test;

public class CLT_InputTest {

    private int events;

    @Test
    public void listenerCanBeRemovedWhileMuted() {
        CLT_Input input = new CLT_Input();
        PropertyChangeListener listener = evt -> events++;
        input.addPropertyChangeListener(listener);
        input.setNotify(false);
        input.getLoad().setN_x(1.0);
        assertEquals("stummgeschaltet", 0, events);
        input.removePropertyChangeListener(listener);
        input.setNotify(true);
        input.getLoad().setN_x(2.0);
        assertEquals(0, events);
    }

    @Test
    public void copyHasAllValues() {
        CLT_Input input = new CLT_Input();
        Loads loads = input.getLoad();
        loads.setN_x(1.0);
        loads.setN_y(2.0);
        loads.setN_xy(3.0);
        loads.setM_x(4.0);
        loads.setM_y(5.0);
        loads.setM_xy(6.0);
        loads.setDeltaT(7.0);
        loads.setDeltaH(8.0);
        Strains strains = input.getStrains();
        strains.setEpsilon_x(0.1);
        strains.setEpsilon_y(0.2);
        strains.setGamma_xy(0.3);
        strains.setKappa_x(0.4);
        strains.setKappa_y(0.5);
        strains.setKappa_xy(0.6);
        input.setUseStrains(new boolean[]{true, false, true, false, false, true});
        assertEquals(false, input.isKeepHygrothermalConstant());
        input.setKeepHygrothermalConstant(true);

        CLT_Input copy = input.copy();
        assertArrayEquals(loads.getForceMomentAsVector(), copy.getLoad().getForceMomentAsVector(), 0.0);
        assertEquals(7.0, copy.getLoad().getDeltaT(), 0.0);
        assertEquals(8.0, copy.getLoad().getDeltaH(), 0.0);
        assertArrayEquals(strains.getEpsilonKappaAsVector(), copy.getStrains().getEpsilonKappaAsVector(), 0.0);
        assertArrayEquals(input.isUseStrains(), copy.isUseStrains());
        assertEquals(true, copy.isKeepHygrothermalConstant());
        assertNotSame(input.isUseStrains(), copy.isUseStrains());
    }
}
