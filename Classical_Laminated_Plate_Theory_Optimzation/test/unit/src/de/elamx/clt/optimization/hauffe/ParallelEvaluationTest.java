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
package de.elamx.clt.optimization.hauffe;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.optimization.OptimizationResult;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import java.util.Arrays;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ToDoubleFunction;
import org.junit.After;
import org.junit.Test;

/** Der genetische Optimierer bewertet die Kinder einer Generation in Hilfsthreads. */
public class ParallelEvaluationTest {

    private static final double[] ANGLES = {0.0, 45.0, -45.0, 90.0};

    @After
    public void clearInterrupt() {
        Thread.interrupted();
    }

    /** Bei gleichem Zufall verläuft die Suche gleich, egal wie viele Threads rechnen. */
    @Test(timeout = 60000)
    public void sameSearchWithOneAndManyThreads() {
        for (int seed = 0; seed < 3; seed++) {
            OptimizationResult single = optimize(1, seed);
            OptimizationResult parallel = optimize(8, seed);
            assertArrayEquals(getAngles(single.getBestLaminate()), getAngles(parallel.getBestLaminate()), 0.0);
            assertEquals(single.getMinReserveFactor(), parallel.getMinReserveFactor(), 0.0);
            assertEquals(single.getGenerationOfLastChange(), parallel.getGenerationOfLastChange());
            assertEquals(single.getNumberOfCheckedLaminates(), parallel.getNumberOfCheckedLaminates());
            assertEquals(single.getNumberOfContraintEvaluations(), parallel.getNumberOfContraintEvaluations());
        }
    }

    private static OptimizationResult optimize(int threads, int seed) {
        GEP.random = new Random(seed);
        HauffeOptimizer optimizer = createOptimizer(threads, ParallelEvaluationTest::reserveFactor);
        optimizer.internalOptimize();
        return optimizer.getResult();
    }

    /** Gleiche Laminate werden nur einmal berechnet; nur die Berechnungen zählen als Auswertung. */
    @Test(timeout = 60000)
    public void equalLaminatesAreCalculatedOnce() throws Exception {
        Thread caller = Thread.currentThread();
        Map<String, Integer> calculated = new ConcurrentHashMap<>();
        HauffeOptimizer optimizer = createOptimizer(8, laminat -> {
            if (Thread.currentThread() != caller) {
                calculated.merge(Arrays.toString(getAngles(laminat)), 1, Integer::sum);
            }
            return reserveFactor(laminat);
        });
        optimizer.internalOptimize();
        for (Map.Entry<String, Integer> entry : calculated.entrySet()) {
            assertEquals(entry.getKey(), 1, (int) entry.getValue());
        }
        int evaluations = optimizer.getResult().getNumberOfContraintEvaluations();
        assertTrue(calculated.size() + " " + evaluations, evaluations >= calculated.size() && evaluations < calculated.size() + 30);
        assertTrue("" + optimizer.getResult().getNumberOfCheckedLaminates(), optimizer.getResult().getNumberOfCheckedLaminates() >= 60000);
        assertNoThreads();
    }

    @Test
    public void cacheIsLimited() {
        Map<Integer, String> cache = HauffeOptimizer.createCache(3);
        for (int i = 0; i < 3; i++) {
            cache.put(i, "" + i);
        }
        assertNotNull(cache.get(0));
        cache.put(3, "3");
        assertEquals(3, cache.size());
        assertNotNull(cache.get(0));
        assertNull(cache.get(1));
    }

    /** Die übersetzte Meldung steht in der Ausnahme, sie muss unverändert ankommen. */
    @Test(timeout = 30000)
    public void exceptionOfHelperThreadReachesCaller() throws Exception {
        Thread caller = Thread.currentThread();
        for (Throwable expected : new Throwable[]{new ArithmeticException("Meldung"), new StackOverflowError("Fehler")}) {
            AtomicInteger calls = new AtomicInteger();
            HauffeOptimizer optimizer = createOptimizer(8, laminat -> {
                if (Thread.currentThread() != caller && calls.incrementAndGet() >= 100) {
                    if (expected instanceof Error) {
                        throw (Error) expected;
                    }
                    throw (RuntimeException) expected;
                }
                return reserveFactor(laminat);
            });
            assertSame(expected, assertThrows(Throwable.class, () -> optimizer.optimize(false)));
            assertFalse(optimizer.getResult().isFinished());
            assertNoThreads();
        }
    }

    /** Der Abbruch erreicht auch Rechnungen, die gerade laufen. */
    @Test(timeout = 30000)
    public void cancellationStopsHelperThreads() throws Exception {
        Thread caller = Thread.currentThread();
        CountDownLatch running = new CountDownLatch(8);
        AtomicInteger calls = new AtomicInteger();
        AtomicInteger stopped = new AtomicInteger();
        HauffeOptimizer optimizer = createOptimizer(8, laminat -> {
            // ab hier werden die Eltern bewertet, vorher nur wenige Laminate zugleich
            if (Thread.currentThread() != caller && calls.incrementAndGet() > 40) {
                running.countDown();
                try {
                    Thread.sleep(60000);
                } catch (InterruptedException ex) {
                    stopped.incrementAndGet();
                    throw new CancellationException();
                }
            }
            return reserveFactor(laminat);
        });
        Thread user = new Thread(() -> {
            try {
                running.await();
                caller.interrupt();
            } catch (InterruptedException ex) {
                // Test ist zu Ende
            }
        });
        user.start();
        assertThrows(CancellationException.class, () -> optimizer.optimize(false));
        assertTrue(Thread.interrupted());
        assertEquals(8, stopped.get());
        assertNoThreads();
        user.join();
    }

    private static HauffeOptimizer createOptimizer(int threads, ToDoubleFunction<Laminat> rule) {
        return new HauffeOptimizer(Rule.input(rule, ANGLES)) {
            {
                numberOfThreads = threads;
            }
        };
    }

    private static void assertNoThreads() throws InterruptedException {
        for (Thread thread : Thread.getAllStackTraces().keySet()) {
            if (thread.getName().startsWith("eLamX optimization")) {
                thread.join(10000);                         // er kann gerade noch dabei sein, sich zu beenden
                assertFalse(thread.getName(), thread.isAlive());
            }
        }
    }

    /** Außen liegende Lagen zählen mehr, Nachbarn sollen verschieden sein, Superlagen sind am besten. */
    private static double reserveFactor(Laminat laminat) {
        double sum = 0.0;
        double weight = 1.0;
        double last = Double.NaN;
        for (Layer layer : laminat.getLayers()) {
            double angle = layer.getAngle();
            boolean superlayer = layer.getName().equals("Superlayer");
            sum += weight * (superlayer ? 1.5 : (1.0 + Math.abs(angle) / 200.0) * (angle == last ? 0.7 : 1.0));
            weight *= 0.95;
            last = angle;
        }
        return sum / 6.0;
    }

    private static double[] getAngles(Laminat laminat) {
        return laminat.getLayers().stream().mapToDouble(Layer::getAngle).toArray();
    }
}
