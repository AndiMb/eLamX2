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
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Mechanical.PointLoad;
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

    /**
     * Zug und freie Ränder: Einige Formen leisten gegen die Last keine Arbeit. Ihr Eigenwert ist
     * unendlich, durch Rundung kam er früher als sehr große, aber endliche Beullast heraus.
     */
    @Test
    public void roundingIsNoBucklingLoad() {
        CLT_Laminate laminate = TestLaminates.carbon(true, 0.825, 6.4, -9.5, 45.0, 135.0, 45.0, 29.1);
        for (int terms = 3; terms < 9; terms++) {
            BucklingInput input = new BucklingInput(6537.2, 17586.2, 0.0, 0.506, 0.0, new StandardDMatrixServiceImpl(), 4, FF, terms, terms);
            for (double eigenvalue : Buckling.calc(laminate, input).getEigenvalues_()) {
                assertTrue(terms + " Terme: " + eigenvalue, eigenvalue < 0.0);
            }
        }
    }

    /** Unzulässige Eingaben melden, statt mit NaN oder einer negativen Steifigkeit zu rechnen. */
    @Test
    public void inadmissibleInputIsReported() {
        CLT_Laminate swapped = new CLT_Laminate(TestLaminates.laminat(
                new DefaultMaterial("m", "vertauscht", 9000.0, 140000.0, 0.3, 4600.0, TestLaminates.RHO, false), true, 0.125, 0.0, 90.0));
        CLT_Laminate empty = new CLT_Laminate(new Laminat("leer", "leer", false));
        assertThrows(ArithmeticException.class, () -> Buckling.calc(swapped, buckling(-1.0, SS)));
        assertThrows(ArithmeticException.class, () -> Buckling.calc(empty, buckling(-1.0, SS)));
        CLT_Laminate laminate = new CLT_Laminate(laminat);
        for (double length : new double[]{0.0, -500.0, Double.NaN}) {
            assertThrows(ArithmeticException.class, () -> Vibration.calc(laminate, new VibrationInput(length, 300.0, new StandardDMatrixServiceImpl(), SS, SS, 4, 4)));
            assertThrows(ArithmeticException.class, () -> Deformation.calc(laminate, new DeformationInput(300.0, length, new StandardDMatrixServiceImpl(), SS, SS, 4, 4)));
        }
        // Aus einer Projektdatei kann jeder Wert kommen
        for (int boundary : new int[]{-1, 6}) {
            assertThrows(ArithmeticException.class, () -> Buckling.calc(laminate, buckling(-1.0, boundary)));
        }
        DeformationInput input = new DeformationInput(500.0, 300.0, new StandardDMatrixServiceImpl(), SS, SS, 4, 4);
        input.addLoad(new PointLoad("Kraft", 0.0, 0.0, Double.NaN));
        assertThrows(ArithmeticException.class, () -> Deformation.calc(laminate, input));
    }

    private static BucklingInput buckling(double nx, int boundary) {
        return new BucklingInput(500.0, 300.0, nx, 0.0, 0.0, new StandardDMatrixServiceImpl(), boundary, boundary, 4, 4);
    }
}
