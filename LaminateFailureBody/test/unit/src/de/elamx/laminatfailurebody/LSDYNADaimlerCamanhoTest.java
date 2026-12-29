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

import de.elamx.laminate.Material;
import de.elamx.laminate.failure.ReserveFactor;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class LSDYNADaimlerCamanhoTest {

    private static final String NAME = "LSDYNADaimlerCamanho";
    private final Material m = Criteria.cfrp();

    /** Querzug staucht die Faser stärker, als die Faserspannung sie dehnt. */
    @Test
    public void shortenedFibreDoesNotFailInTension() {
        ReserveFactor rf = Criteria.evaluate(NAME, m, 0.8, 75.0, -33.0);
        assertEquals(ReserveFactor.MATRIX_FAILURE, rf.getFailureType());
        double k = rf.getMinimalReserveFactor();
        assertEquals(0.7683, k, 1e-4);
        assertEquals(1.0, Criteria.rf(NAME, m, k * 0.8, k * 75.0, k * -33.0), 1e-9);
    }

    /** Druck quer zur Faser erhöht den Schubwiderstand, unabhängig vom Vorzeichen des Schubs. */
    @Test
    public void frictionReducesShearOfBothSigns() {
        assertEquals(1.692, Criteria.rf(NAME, m, 0.0, -60.0, 80.0), 1e-3);
        assertEquals(1.692, Criteria.rf(NAME, m, 0.0, -60.0, -80.0), 1e-3);
    }
}
