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

import static de.elamx.clt.cutout.Sample.aluminium;
import static de.elamx.clt.cutout.Sample.calc;
import static de.elamx.clt.cutout.Sample.cfrp;
import static de.elamx.clt.cutout.Sample.circle;
import static de.elamx.clt.cutout.Sample.max;
import static de.elamx.clt.cutout.Sample.min;
import static org.junit.Assert.assertEquals;

import de.elamx.clt.CLT_Laminate;
import org.junit.Test;

public class SymmetricCutoutTest {

    /** Kirsch: 3 quer und -1 längs zur Last */
    @Test
    public void kirsch() {
        for (CLT_Laminate laminate : new CLT_Laminate[]{aluminium(), cfrp(0, 45, -45, 90, 90, -45, 45, 0)}) {
            double[] n = calc(laminate, circle(), 1, 0, 0, 0, 0, 0).getNAlpha();
            assertEquals(3.0, max(n), 1.0E-6);
            assertEquals(-1.0, min(n), 1.0E-6);
        }
    }

    /** Lekhnitskii: 1 + sqrt(2(sqrt(Ex/Ey) - nue_xy) + Ex/Gxy) und -sqrt(Ey/Ex) */
    @Test
    public void lekhnitskii() {
        for (CLT_Laminate laminate : new CLT_Laminate[]{cfrp(0, 0), cfrp(0, 90, 90, 0), cfrp(-75, 75, 75, -75), cfrp(45, -45, -45, 45)}) {
            double[][] a = laminate.getAMatrix();
            double nuexy = a[0][1] / a[1][1];
            double det = a[0][0] * a[1][1] - a[0][1] * a[0][1];
            double ex = det / a[1][1];
            double ey = det / a[0][0];
            double[] n = calc(laminate, circle(), 1, 0, 0, 0, 0, 0).getNAlpha();
            assertEquals(1.0 + Math.sqrt(2.0 * (Math.sqrt(ex / ey) - nuexy) + ex / a[2][2]), n[180], 1.0E-6);
            assertEquals(-Math.sqrt(ey / ex), n[0], 1.0E-6);
        }
    }

    /** Isotrope Platte: (5 + 3nue)/(3 + nue) unter Mx, 4(1 + nue)/(3 + nue) unter Mxy */
    @Test
    public void bendingOfIsotropicPlate() {
        double[] m = calc(aluminium(), circle(), 0, 0, 0, 1, 0, 0).getMAlpha();
        assertEquals(5.9 / 3.3, max(m), 1.0E-6);
        assertEquals(0.7 / 3.3, min(m), 1.0E-6);
        assertEquals(5.2 / 3.3, max(calc(aluminium(), circle(), 0, 0, 0, 0, 0, 1).getMAlpha()), 1.0E-6);
    }
}
