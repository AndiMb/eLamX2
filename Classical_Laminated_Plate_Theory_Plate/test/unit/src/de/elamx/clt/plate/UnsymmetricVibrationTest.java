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

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.dmatrix.DMatrixService;
import de.elamx.clt.plate.dmatrix.DtildeDMatrixServiceImpl;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import org.junit.Test;

public class UnsymmetricVibrationTest {

    /**
     * Kreuzverbund, allseits gelenkig: omega^2 = (D11*x^2 + 2*(D12+2*D66)*x*y + D22*y^2) / (I0 + I2*(x+y))
     * mit x = (pi/a)^2 und y = (pi/b)^2.
     */
    @Test
    public void firstFrequencyOfUnsymmetricLaminate() {
        double a = 500.0, b = 300.0;
        CLT_Laminate laminate = TestLaminates.carbon(false, 0.5, 0.0, 90.0);
        double t = 1.0;
        for (DMatrixService service : new DMatrixService[]{new StandardDMatrixServiceImpl(), new DtildeDMatrixServiceImpl()}) {
            double[][] d = service.getDMatrix(laminate);
            double x = Math.pow(Math.PI / a, 2), y = Math.pow(Math.PI / b, 2);
            double stiffness = d[0][0] * x * x + 2.0 * (d[0][1] + 2.0 * d[2][2]) * x * y + d[1][1] * y * y;
            double mass = TestLaminates.RHO * t * (1.0 + t * t / 12.0 * (x + y));
            double expected = Math.sqrt(stiffness / mass) / 2.0 / Math.PI;
            VibrationResult result = Vibration.calc(laminate, new VibrationInput(a, b, service, 0, 0, 5, 5));
            assertEquals(service.getShortName(), expected, result.getFrequencies()[0], 1e-9 * expected);
        }
    }
}
