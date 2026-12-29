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

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class FreeEdgeMomentTest {

    /** Am freien Rand darf kein Biegemoment um die Lochkante bleiben, auch bei D16 != D26. */
    @Test
    public void noBendingMomentAtFreeEdge() {
        for (double angle : new double[]{0, 15, 30, 45, 60, 75, 90, -30}) {
            CutoutResult result = Sample.calc(Sample.cfrp(angle, -angle, -angle, angle), Sample.circle(), 0, 0, 0, 1.0, 0.5, -0.3);
            for (int i = 0; i < 721; i++) {
                double c = Math.cos(Math.toRadians(0.5 * i));
                double s = Math.sin(Math.toRadians(0.5 * i));
                assertEquals("Winkel " + angle, 0.0,
                        result.getMxx()[i] * c * c + result.getMyy()[i] * s * s + 2.0 * result.getMxy()[i] * s * c, 1.0E-9);
            }
        }
    }
}
