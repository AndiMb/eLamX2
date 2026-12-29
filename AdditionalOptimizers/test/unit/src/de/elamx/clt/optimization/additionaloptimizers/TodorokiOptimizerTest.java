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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import de.elamx.clt.optimization.additionaloptimizers.todoroki.TodorokiOptimizer;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import java.util.concurrent.CancellationException;
import java.util.function.ToDoubleFunction;
import org.junit.After;
import org.junit.Test;

public class TodorokiOptimizerTest {

    /** Jede 0°-Lage und jede Superlage trägt 0,25. */
    private static final ToDoubleFunction<Laminat> ZERO_LAYERS = laminat -> {
        double sum = 0.0;
        for (Layer layer : laminat.getLayers()) {
            sum += layer.getAngle() == 0.0 ? 0.25 : 0.1;
        }
        return sum;
    };

    @After
    public void clearInterrupt() {
        Thread.interrupted();
    }

    @Test(timeout = 30000)
    public void findsLaminate() {
        Laminat laminat = new TodorokiOptimizer(Rule.input(ZERO_LAYERS, 0.0, 90.0)).internalOptimize();
        assertEquals(4, laminat.getNumberofLayers());
        for (Layer layer : laminat.getLayers()) {
            assertEquals(0.0, layer.getAngle(), 0.0);
        }
    }

    @Test(timeout = 30000)
    public void notReachable() {
        assertThrows(IllegalStateException.class, () -> new TodorokiOptimizer(Rule.input(laminat -> 0.476, 0.0, 90.0)).optimize(false));
    }

    /** Der Sequential Decision Approach und die Superlagen finden eine Lösung, die Suche danach nicht. */
    @Test(timeout = 30000)
    public void searchWithoutSolution() {
        int[] calls = new int[1];
        assertThrows(IllegalStateException.class, () -> new TodorokiOptimizer(Rule.input(laminat -> ++calls[0] <= 4 ? 1.0 : 0.5, 0.0, 90.0)).optimize(false));
    }

    @Test(timeout = 30000)
    public void interruptCancels() {
        for (int evaluation : new int[]{1, 14, 16, 18}) {
            assertThrows(CancellationException.class,
                    () -> new TodorokiOptimizer(Rule.input(Rule.interruptedAt(evaluation, ZERO_LAYERS), 0.0, 90.0)).optimize(false));
            Thread.interrupted();
        }
    }
}
