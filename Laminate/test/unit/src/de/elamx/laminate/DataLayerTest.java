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
package de.elamx.laminate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.beans.PropertyChangeListener;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class DataLayerTest {

    /** Zählt die angemeldeten Listener. */
    private static final class CountingMaterial extends DefaultMaterial {

        // Aufruf auch aus der Aufräum-Warteschlange von WeakListeners
        private volatile int listeners;

        CountingMaterial() {
            super("m", "CFK", 140000.0, 9000.0, 0.3, 4600.0, 1.6e-9, false);
        }

        @Override
        public synchronized void addPropertyChangeListener(PropertyChangeListener listener) {
            super.addPropertyChangeListener(listener);
            listeners++;
        }

        @Override
        public synchronized void removePropertyChangeListener(PropertyChangeListener listener) {
            super.removePropertyChangeListener(listener);
            listeners--;
        }
    }

    private final CountingMaterial material = new CountingMaterial();

    @Test
    public void materialDoesNotKeepLayers() throws Exception {
        WeakReference<DataLayer> reference = new WeakReference<>(new DataLayer("a", "Lage", material, 0.0, 0.125));
        assertEquals(1, material.listeners);

        List<byte[]> memory = new ArrayList<>();
        for (int i = 0; i < 100 && (reference.get() != null || material.listeners > 0); i++) {
            System.gc();
            memory.add(new byte[1024]);
            Thread.sleep(20);
        }
        assertTrue("Lage noch im Speicher", reference.get() == null);
        assertEquals(0, material.listeners);
    }

    @Test
    public void layerListensToItsMaterialOnly() {
        CountingMaterial other = new CountingMaterial();
        DataLayer layer = new DataLayer("a", "Lage", material, 0.0, 0.125);
        int[] events = new int[1];
        layer.addPropertyChangeListener(evt -> events[0]++);

        material.setEpar(1.0);
        assertEquals(1, events[0]);
        layer.setMaterial(other);
        assertEquals(2, events[0]);
        material.setEpar(2.0);
        assertEquals("altes Material", 2, events[0]);
        other.setEpar(2.0);
        assertEquals("neues Material", 3, events[0]);
        assertEquals(0, material.listeners);
        assertEquals(1, other.listeners);
    }

    @Test
    public void copyWithoutListenersIsNotRegistered() {
        new DataLayer("a", "Lage", material, 0.0, 0.125).getCopyWithoutListeners(45.0);
        assertEquals(1, material.listeners);
    }
}
