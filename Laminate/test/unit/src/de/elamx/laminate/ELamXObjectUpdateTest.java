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
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.After;
import org.junit.Test;

public class ELamXObjectUpdateTest {

    private final DefaultMaterial material = new DefaultMaterial("m", "CFK", 140000.0, 9000.0, 0.3, 4600.0, 1.6e-9, false);
    private int updates;

    @After
    public void noObserverLeft() {
        ELamXObjectUpdateObserver observer = ELamXObjectUpdateObserver.getActual();
        ELamXObjectUpdateObserver.setActual(null);
        assertNull(observer);
    }

    /** Optimierungen bauen Laminate im Hintergrund auf, während der Nutzer eingibt. */
    @Test
    public void laminatesInSeveralThreads() throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(4);
        try {
            List<Future<Integer>> results = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                results.add(threads.submit(() -> {
                    int[] count = new int[1];
                    for (int run = 0; run < 500; run++) {
                        Laminat laminat = new Laminat("l", "Laminat", false);
                        laminat.getLookup().add((DependingObject) () -> count[0]++);
                        count[0] = 0;
                        laminat.addLayer(new DataLayer("a", "Lage", material, 0.0, 0.125));
                        laminat.setSymmetric(true);
                        if (count[0] != 2) {
                            return count[0];
                        }
                    }
                    return 2;
                }));
            }
            for (Future<Integer> result : results) {
                assertEquals("Aktualisierungen je Laminat", 2, result.get().intValue());
            }
        } finally {
            threads.shutdownNow();
        }
    }

    @Test
    public void exceptionInListenerDoesNotStopLaterUpdates() {
        Laminat laminat = new Laminat("l", "Laminat", false);
        laminat.getLookup().add((DependingObject) () -> updates++);
        updates = 0;

        PropertyChangeListener faulty = evt -> {
            throw new IllegalStateException();
        };
        laminat.addPropertyChangeListener(faulty);
        assertThrows(IllegalStateException.class, () -> laminat.setOffset(1.0));
        assertEquals(1, updates);

        laminat.removePropertyChangeListener(faulty);
        laminat.setOffset(2.0);
        assertEquals(2, updates);
    }

    @Test
    public void exceptionInUpdateDoesNotStopLaterUpdates() {
        Laminat laminat = new Laminat("l", "Laminat", false);
        laminat.addLayer(new DataLayer("a", "Lage", material, 0.0, 0.125));
        DependingObject faulty = () -> {
            throw new IllegalStateException();
        };
        material.getLookup().add(faulty);
        laminat.getLookup().add((DependingObject) () -> updates++);

        assertThrows(IllegalStateException.class, () -> material.setEpar(1.0));
        material.getLookup().remove(faulty);
        updates = 0;
        laminat.setOffset(2.0);
        assertEquals(1, updates);
    }

    /** Ein Listener darf dasselbe Objekt noch einmal ändern. */
    @Test
    public void nestedChangeOfTheSameObject() {
        Laminat laminat = new Laminat("l", "Laminat", false);
        laminat.addPropertyChangeListener(evt -> {
            if (evt.getPropertyName().equals(Laminat.PROP_SYMMETRIC)) {
                laminat.setOffset(1.0);
            }
        });
        laminat.setSymmetric(true);
        assertEquals(1.0, laminat.getOffset(), 0.0);
    }
}
