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
package de.elamx.clt.plate.view3d;

import static org.junit.Assert.assertEquals;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Deformation;
import de.elamx.clt.plate.DeformationInput;
import de.elamx.clt.plate.Mechanical.SurfaceLoad_const_full;
import de.elamx.clt.plate.TestLaminates;
import de.elamx.clt.plate.dmatrix.DMatrixService;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import org.junit.Test;

public class DeformationPlateTest {

    private static final double A = 200.0;

    /**
     * Gelenkig gelagerte quadratische Platte unter Flächenlast, nach Timoshenko:
     * w = 0,00406*p*a^4/D und M = 0,0479*p*a^2 in der Mitte. Die Last p drückt in +z,
     * die Platte biegt sich dorthin. Oben, auf der lastabgewandten Seite, herrscht Zug.
     */
    @Test
    public void tensionOnTheSideOppositeToTheLoad() {
        double e = 70000.0, t = 2.0, p = 0.01;
        double d = e * t * t * t / 12.0 / (1.0 - 0.09);
        DeformationPlate plate = plate(TestLaminates.isotropic(e, 0.3, t, 0.0), new StandardDMatrixServiceImpl(), p);

        double w = 0.00406 * p * Math.pow(A, 4) / d;
        assertEquals(w, center(plate, DeformationPlate.DISPLACEMENT_Z), 0.005 * w);

        double stress = 6.0 * 0.0479 * p * A * A / t / t;
        for (int type : new int[]{DeformationPlate.LOCAL_STRESS_X, DeformationPlate.LOCAL_STRESS_Y}) {
            plate.setPosition(DeformationPlate.UPPER);
            assertEquals(stress, center(plate, type), 0.01 * stress);
            plate.setPosition(DeformationPlate.LOWER);
            assertEquals(-stress, center(plate, type), 0.01 * stress);
        }
        plate.setPosition(DeformationPlate.UPPER);
        assertEquals(stress * (1.0 - 0.3) / e, center(plate, DeformationPlate.LOCAL_STRAIN_X), 0.01 * stress / e);

        // Drillung: Nahe der Ecke (0, 0) ist w,xy > 0 und damit kappa_xy < 0.
        assertEquals(-1.0, Math.signum(plate.getValues(DeformationPlate.LOCAL_STRAIN_XY)[0][0]), 0.0);
    }

    private static DeformationPlate plate(CLT_Laminate laminate, DMatrixService service, double p) {
        DeformationInput input = new DeformationInput(A, A, service, 0, 0, 10, 10);
        input.addLoad(new SurfaceLoad_const_full("p", p));
        return new DeformationPlate(input, Deformation.calc(laminate, input));
    }

    private static double center(DeformationPlate plate, int type) {
        double[][] values = plate.getValues(type);
        assertEquals("Knoten in der Mitte", 1, values.length % 2);
        return values[values.length / 2][values[0].length / 2];
    }
}
