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
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import org.junit.Test;

public class HauffeOptimizerTest {

    /** Das Verfahren ist zufallsbasiert, die beste Lagenzahl ist hier aber eindeutig. */
    @Test(timeout = 120000)
    public void endsWithoutImprovement() {
        HauffeOptimizer optimizer = new HauffeOptimizer(Rule.input(HauffeOptimizerTest::reserveFactor, 0.0, 45.0, 90.0));
        Laminat laminat = optimizer.internalOptimize();

        assertEquals(6, laminat.getNumberofLayers());
        assertTrue(optimizer.getResult().getMinReserveFactor() >= 1.0);
        assertTrue(optimizer.getResult().isFinished());
        assertTrue("letzte Änderung " + optimizer.getResult().getGenerationOfLastChange(), optimizer.getResult().getGenerationOfLastChange() < 1000);
        assertTrue("Laminate " + optimizer.getResult().getNumberOfCheckedLaminates(), optimizer.getResult().getNumberOfCheckedLaminates() < 130000);
    }

    /** Abwechselnd 0° und 90° ist am besten. */
    private static double reserveFactor(Laminat laminat) {
        double sum = 0.0;
        int position = 0;
        for (Layer layer : laminat.getLayers()) {
            sum += layer.getAngle() == (position++ % 2 == 0 ? 0.0 : 90.0) ? 1.0 : 0.8;
        }
        return sum / 5.9;
    }
}
