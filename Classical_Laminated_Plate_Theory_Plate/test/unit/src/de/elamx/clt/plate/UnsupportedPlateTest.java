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
package de.elamx.clt.plate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Mechanical.SurfaceLoad_const_full;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import org.junit.Test;

/** Eine allseits freie Platte hat keine Lösung. Sie darf nicht als „hält“ gelten. */
public class UnsupportedPlateTest {

    private static final int SS = 0;
    private static final int FF = 3;

    private final Laminat laminat = TestLaminates.laminat(
            new DefaultMaterial("cfk", "CFK", 140000.0, 9000.0, 0.3, 4600.0, TestLaminates.RHO, false), true, 0.125, 0.0, 90.0);

    @Test
    public void freePlateIsReported() {
        CLT_Laminate laminate = new CLT_Laminate(laminat);
        DeformationInput deformation = new DeformationInput(500.0, 300.0, new StandardDMatrixServiceImpl(), FF, FF, 4, 4);
        deformation.addLoad(new SurfaceLoad_const_full("p", 1.0));
        deformation.setMaxDisplacementInZ(1.0);

        assertThrows(ArithmeticException.class, () -> Buckling.calc(laminate, buckling(-1.0, FF)));
        assertThrows(ArithmeticException.class, () -> Vibration.calc(laminate, new VibrationInput(500.0, 300.0, new StandardDMatrixServiceImpl(), FF, FF, 4, 4)));
        assertThrows(ArithmeticException.class, () -> Deformation.calc(laminate, deformation));
        assertThrows(ArithmeticException.class, () -> new MinimalBucklingReserveFactorImpl(buckling(-1.0, FF)).getMinimalReserveFactor(laminat));
        assertThrows(ArithmeticException.class, () -> new MinimalDeformationReserveFactorImpl(deformation).getMinimalReserveFactor(laminat));
    }

    /** Ohne Druck gibt es kein Beulen: Der Reservefaktor bleibt unendlich. */
    @Test
    public void tensionDoesNotBuckle() {
        assertEquals(Double.POSITIVE_INFINITY, new MinimalBucklingReserveFactorImpl(buckling(1.0, SS)).getMinimalReserveFactor(laminat), 0.0);
        assertEquals(Double.POSITIVE_INFINITY, new MinimalBucklingReserveFactorImpl(buckling(0.0, SS)).getMinimalReserveFactor(laminat), 0.0);
    }

    private static BucklingInput buckling(double nx, int boundary) {
        return new BucklingInput(500.0, 300.0, nx, 0.0, 0.0, new StandardDMatrixServiceImpl(), boundary, boundary, 4, 4);
    }
}
