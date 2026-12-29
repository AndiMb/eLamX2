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

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

public class ELamXObjectThreadTest {

    private static DefaultMaterial material() {
        return new DefaultMaterial("m", "M", 1.0, 1.0, 0.3, 1.0, 1.0, false);
    }

    /** Ein Thread ändert einen Werkstoff, während der andere mitten in einer Benachrichtigung steht. */
    @Test
    public void changesInTwoThreadsDoNotMeet() throws Exception {
        CountDownLatch inside = new CountDownLatch(1);
        CountDownLatch changed = new CountDownLatch(1);
        DefaultMaterial first = material();
        boolean[] waited = new boolean[1];
        first.addPropertyChangeListener(evt -> {
            inside.countDown();
            try {
                waited[0] = changed.await(10, TimeUnit.SECONDS);
            } catch (InterruptedException ex) {
                fail();
            }
        });
        Thread other = new Thread(() -> first.setEpar(2.0));
        other.start();
        assertTrue(inside.await(10, TimeUnit.SECONDS));

        // Mit einem gemeinsamen Beobachter landete diese Änderung in der Runde des anderen Threads.
        boolean[] updated = new boolean[1];
        DefaultMaterial second = new DefaultMaterial("n", "N", 1.0, 1.0, 0.3, 1.0, 1.0, false) {
            @Override
            public void update() {
                updated[0] = true;
                super.update();
            }
        };
        second.setEpar(3.0);
        boolean immediately = updated[0];
        changed.countDown();
        other.join(10000);
        assertTrue(waited[0]);
        assertTrue(immediately);
    }
}
