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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.optimization.OptimizationInput;
import de.elamx.clt.optimization.Optimizer;
import de.elamx.clt.optimization.sda.SequentialDecisionApproach;
import de.elamx.laminate.Laminat;
import java.util.concurrent.CancellationException;
import java.util.function.ToDoubleFunction;
import org.junit.After;
import org.junit.Test;

/** Alle Optimierer müssen enden: nach einem Abbruch und bei unerfüllbaren Nebenbedingungen. */
public class OptimizerEndTest {

    private static final Optimizer[] OPTIMIZERS = {new SequentialDecisionApproach(), new HauffeOptimizer()};

    @After
    public void clearInterrupt() {
        Thread.interrupted();
    }

    /** Vorgegebene Dehnung: Der Reservefaktor hängt nicht von der Lagenzahl ab. */
    @Test(timeout = 30000)
    public void constantReserveFactor() {
        assertNotReachable(laminat -> 0.476);
    }

    /** Der Reservefaktor wächst immer langsamer und erreicht 1 nie. */
    @Test(timeout = 30000)
    public void slowlyIncreasingReserveFactor() {
        assertNotReachable(laminat -> 0.9 - 1.0 / laminat.getNumberofLayers());
    }

    @Test(timeout = 30000)
    public void undefinedReserveFactor() {
        assertNotReachable(laminat -> Double.NaN);
    }

    /** Erst viele Lagen helfen: Das darf nicht als unerfüllbar gelten. */
    @Test(timeout = 30000)
    public void manyLayers() {
        Laminat laminat = new SequentialDecisionApproach(Rule.input(l -> Math.pow(l.getNumberofLayers() / 200.0, 3.0), 0.0, 90.0)).internalOptimize();
        assertEquals(200, laminat.getNumberofLayers());
    }

    @Test(timeout = 30000)
    public void interruptCancels() {
        for (Optimizer optimizer : OPTIMIZERS) {
            assertCancelled(optimizer, 5, laminat -> 0.001 * laminat.getNumberofLayers());
        }
        // in den Generationen
        assertCancelled(OPTIMIZERS[1], 300, laminat -> 0.2 * laminat.getNumberofLayers());
    }

    private static void assertCancelled(Optimizer optimizer, int evaluation, ToDoubleFunction<Laminat> rule) {
        OptimizationInput input = Rule.input(Rule.interruptedAt(evaluation, rule), 0.0, 45.0, -45.0, 90.0);
        assertThrows(CancellationException.class, () -> optimizer.getInstance(input).optimize(false));
        assertTrue(Thread.interrupted());
    }

    private static void assertNotReachable(ToDoubleFunction<Laminat> rule) {
        for (Optimizer optimizer : OPTIMIZERS) {
            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> optimizer.getInstance(Rule.input(rule, 0.0, 90.0)).optimize(false));
            assertTrue(ex.getLocalizedMessage(), ex.getLocalizedMessage().matches(".*\\d+.*\\d.*"));
        }
    }

    /** Die Meldung sagt „nur 0,9996“ und nicht „nur 1“. */
    @Test(timeout = 30000)
    public void messageShowsWhatIsMissing() {
        for (Optimizer optimizer : OPTIMIZERS) {
            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> optimizer.getInstance(Rule.input(laminat -> 0.9996, 0.0, 90.0)).optimize(false));
            assertTrue(ex.getLocalizedMessage(), ex.getLocalizedMessage().replace(',', '.').contains(" 0.9996."));
        }
    }
}
