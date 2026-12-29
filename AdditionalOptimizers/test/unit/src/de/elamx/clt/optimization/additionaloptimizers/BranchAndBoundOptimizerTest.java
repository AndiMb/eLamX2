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
package de.elamx.clt.optimization.additionaloptimizers;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.optimization.OptimizationInput;
import de.elamx.clt.optimization.additionaloptimizers.branchandbound.BranchAndBoundOptimizer;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import org.junit.After;
import org.junit.Test;

public class BranchAndBoundOptimizerTest {

    private static final double[] ANGLES = {0.0, 45.0, -45.0, 90.0};

    @After
    public void clearInterrupt() {
        Thread.interrupted();
    }

    /** Kleinste Lagenzahl und darin das beste Laminat, bei Gleichstand das erste. */
    @Test(timeout = 30000)
    public void findsBestLaminate() {
        BranchAndBoundOptimizer optimizer = new BranchAndBoundOptimizer(Rule.input(BranchAndBoundOptimizerTest::reserveFactor, ANGLES));
        Laminat laminat = optimizer.internalOptimize();

        double[] angles = new double[laminat.getNumberofLayers()];
        for (int i = 0; i < angles.length; i++) {
            angles[i] = laminat.getLayers().get(i).getAngle();
        }
        assertArrayEquals(new double[]{45.0, -45.0, 0.0, 0.0, 0.0}, angles, 0.0);
        assertEquals(6.0 / 5.5, optimizer.getResult().getMinReserveFactor(), 1.0E-12);
        assertTrue(optimizer.getResult().isFinished());
    }

    /** Die geprüften Laminate dürfen nicht im Speicher bleiben. */
    @Test(timeout = 30000)
    public void keepsOnlyFewLaminates() {
        List<WeakReference<Laminat>> checked = new ArrayList<>();
        int[] alive = new int[1];
        new BranchAndBoundOptimizer(Rule.input(laminat -> {
            checked.add(new WeakReference<>(laminat));
            // mitten in der letzten Stufe: 4 + 16 + 64 + 256 Laminate liegen davor
            if (checked.size() == 1300) {
                System.gc();
                alive[0] = (int) checked.stream().filter(ref -> ref.get() != null).count();
            }
            return reserveFactor(laminat);
        }, ANGLES)).internalOptimize();
        assertTrue(checked.size() > 1300);
        assertTrue("noch im Speicher: " + alive[0], alive[0] < 100);
    }

    /** Ist ein Laminat schon schlechter als das beste, braucht es keine weiteren Nebenbedingungen. */
    @Test(timeout = 30000)
    public void skipsConstraintsThatCannotMatter() {
        int[] expensive = new int[1];
        OptimizationInput input = Rule.input(BranchAndBoundOptimizerTest::reserveFactor, ANGLES);
        input.getCalculators().addAll(Rule.input(laminat -> {
            expensive[0]++;
            return 100.0;
        }, ANGLES).getCalculators());
        BranchAndBoundOptimizer optimizer = new BranchAndBoundOptimizer(input);
        assertEquals(5, optimizer.internalOptimize().getNumberofLayers());
        assertEquals(6.0 / 5.5, optimizer.getResult().getMinReserveFactor(), 1.0E-12);
        // 4 + 16 + 64 + 256 + 1024 Laminate, dazu der Vorlauf
        assertTrue("" + expensive[0], expensive[0] < 100);
    }

    /** Mit Schranke entfallen ganze Zweige, das Laminat bleibt dasselbe. */
    @Test(timeout = 30000)
    public void skipsBranchesBelowTheBound() {
        BranchAndBoundOptimizer complete = new BranchAndBoundOptimizer(Rule.input(BranchAndBoundOptimizerTest::reserveFactor, ANGLES));
        // Eine Lage bringt höchstens 1/5,5, dazu höchstens ein Paar außen
        BranchAndBoundOptimizer bounded = new BranchAndBoundOptimizer(Rule.boundedInput(BranchAndBoundOptimizerTest::reserveFactor, (begin, further) -> {
            double[] angles = begin.getLayers().stream().mapToDouble(Layer::getAngle).toArray();
            boolean pair = angles[0] == 45.0 && (angles.length == 1 || angles[1] == -45.0);
            return (angles.length + further + (pair ? 1.0 : 0.0)) / 5.5;
        }, ANGLES));
        Laminat expected = complete.internalOptimize();
        Laminat found = bounded.internalOptimize();
        assertArrayEquals(expected.getLayers().stream().mapToDouble(Layer::getAngle).toArray(), found.getLayers().stream().mapToDouble(Layer::getAngle).toArray(), 0.0);
        assertEquals(complete.getResult().getMinReserveFactor(), bounded.getResult().getMinReserveFactor(), 0.0);
        assertTrue("" + bounded.getResult().getNumberOfCheckedLaminates(), bounded.getResult().getNumberOfCheckedLaminates() < complete.getResult().getNumberOfCheckedLaminates() / 10);
    }

    @Test(timeout = 30000)
    public void notReachable() {
        assertThrows(IllegalStateException.class, () -> new BranchAndBoundOptimizer(Rule.input(laminat -> 0.476, ANGLES)).optimize(false));
    }

    @Test(timeout = 30000)
    public void interruptCancels() {
        for (int evaluation : new int[]{3, 500}) {
            assertThrows(CancellationException.class,
                    () -> new BranchAndBoundOptimizer(Rule.input(Rule.interruptedAt(evaluation, BranchAndBoundOptimizerTest::reserveFactor), ANGLES)).optimize(false));
            assertTrue(Thread.interrupted());
        }
    }

    /** Eine Lage bringt 1/5,5, ein Paar 45/-45 außen zusammen eine Lage mehr. */
    private static double reserveFactor(Laminat laminat) {
        List<? extends Layer> layers = laminat.getLayers();
        boolean pair = layers.size() > 1 && layers.get(0).getAngle() == 45.0 && layers.get(1).getAngle() == -45.0;
        return (layers.size() + (pair ? 1.0 : 0.0)) / 5.5;
    }
}
