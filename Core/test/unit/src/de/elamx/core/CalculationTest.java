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
package de.elamx.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.awt.Dialog;
import java.awt.EventQueue;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.util.lookup.ServiceProvider;

public class CalculationTest {

    private static final List<Object> MESSAGES = new CopyOnWriteArrayList<>();

    @ServiceProvider(service = DialogDisplayer.class)
    public static class Displayer extends DialogDisplayer {

        @Override
        public Object notify(NotifyDescriptor descriptor) {
            MESSAGES.add(descriptor.getMessage());
            return NotifyDescriptor.OK_OPTION;
        }

        @Override
        public void notifyLater(NotifyDescriptor descriptor) {
            notify(descriptor);
        }

        @Override
        public Dialog createDialog(DialogDescriptor descriptor) {
            throw new UnsupportedOperationException();
        }
    }

    private final List<String> events = new CopyOnWriteArrayList<>();
    private final CountDownLatch finished = new CountDownLatch(1);
    private Calculation calculation;

    private void start(Callable<String> work) throws Exception {
        EventQueue.invokeAndWait(() -> calculation = Calculation.start("Test", work, events::add, () -> {
            events.add(EventQueue.isDispatchThread() ? "frei" : "falscher Thread");
            finished.countDown();
        }));
    }

    private void await(String... expected) throws Exception {
        assertTrue(finished.await(10, TimeUnit.SECONDS));
        EventQueue.invokeAndWait(() -> {
        });
        assertEquals(List.of(expected), events);
    }

    @Test
    public void deliversTheResult() throws Exception {
        start(() -> "Ergebnis");
        await("frei", "Ergebnis");
    }

    @Test
    public void cancelInterruptsAndReleasesOnce() throws Exception {
        CountDownLatch running = new CountDownLatch(1);
        CountDownLatch interrupted = new CountDownLatch(1);
        start(() -> {
            running.countDown();
            while (!Thread.currentThread().isInterrupted()) {
                Thread.onSpinWait();
            }
            interrupted.countDown();
            throw new CancellationException();
        });
        assertTrue(running.await(10, TimeUnit.SECONDS));
        EventQueue.invokeAndWait(() -> {
            calculation.cancel();
            calculation.cancel();
        });
        assertTrue(interrupted.await(10, TimeUnit.SECONDS));
        await("frei");
    }

    @Test
    public void showsTheReasonWhenThereIsNoSolution() throws Exception {
        MESSAGES.clear();
        start(() -> {
            throw new ArithmeticException("nicht gelagert");
        });
        await("frei");
        assertEquals(List.of("nicht gelagert"), MESSAGES);
    }

    @Test
    public void releasesAfterCancellationInsideTheCalculation() throws Exception {
        start(() -> {
            throw new CancellationException();
        });
        await("frei");
    }
}
