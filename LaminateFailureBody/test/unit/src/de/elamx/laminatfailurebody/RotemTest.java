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
package de.elamx.laminatfailurebody;

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.failure.ReserveFactor;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class RotemTest {

    private final DefaultMaterial m = Criteria.cfrp();

    @Test
    public void fibreCompressionUsesTheCompressiveStrength() {
        ReserveFactor rf = Criteria.evaluate("Rotem", m, -m.getRParCom(), 0.0, 0.0);
        assertEquals(1.0, rf.getMinimalReserveFactor(), 1e-12);
        assertEquals(ReserveFactor.FIBER_FAILURE, rf.getFailureType());
    }

    @Test
    public void noFibreFailureWithoutFibreStress() {
        for (double[] s : new double[][]{{0.0, m.getRNorTen(), 0.0}, {0.0, -m.getRNorCom(), 0.0}, {0.0, 0.0, m.getRShear()}}) {
            ReserveFactor rf = Criteria.evaluate("Rotem", m, s);
            assertEquals(1.0, rf.getMinimalReserveFactor(), 1e-12);
            assertEquals(ReserveFactor.MATRIX_FAILURE, rf.getFailureType());
        }
    }
}
