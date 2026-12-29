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
package de.elamx.clt.cutout;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import de.elamx.clt.CLT_Laminate;
import org.junit.Test;

public class CutoutResolutionTest {

    private final CLT_Laminate laminate = Sample.cfrp(0, 30, -30, 90);

    /** Am Lochrand verschwindet die Kraft senkrecht zur Kante; bei 0° ist das n_x, bei 90° n_y. */
    @Test
    public void potentialsBelongToTheirAngle() {
        CutoutResult result = Sample.calc(laminate, Sample.circle(), 1, 0.3, 0.2, 0, 0, 0);
        assertEquals(0.0, result.getNxx()[360], 1.0E-9);
        assertEquals(0.0, result.getNyy()[540], 1.0E-9);
        assertEquals(result.getNyy()[0], result.getNyy()[720], 1.0E-9);
    }

    /** Eine Rechnung mit anderer Genauigkeit ändert weder die Voreinstellung noch andere Rechnungen. */
    @Test
    public void numberOfValuesIsNotShared() throws InterruptedException {
        double[] expected = calc(721);
        assertEquals(181, calc(181).length);
        assertEquals(721, Cutout.getNumWerte());
        assertEquals(721, new CutoutInput().getValues());

        Thread other = new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                calc(73);
            }
        });
        other.start();
        try {
            for (int i = 0; i < 20; i++) {
                assertArrayEquals(expected, calc(721), 0.0);
            }
        } finally {
            other.interrupt();
            other.join();
        }
    }

    private double[] calc(int values) {
        return Cutout.calc(laminate, new CutoutInput(Sample.circle(), 1, 0, 0, 0, 0, 0, values)).getNxx();
    }
}
