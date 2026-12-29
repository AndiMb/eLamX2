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
package de.elamx.clt.pressurevessel.optimization;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.pressurevessel.PressureVesselInput;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.failure.Puck;
import java.util.stream.IntStream;
import org.junit.Test;

public class MinimalReserveFactorImplementationTest {

    /** Optimierer bewerten mehrere Laminate gleichzeitig mit derselben Nebenbedingung. */
    @Test
    public void laminatesCanBeCheckedAtTheSameTime() {
        PressureVesselInput input = new PressureVesselInput();
        input.setPressure(5.0);
        input.setRadius(300.0);
        input.setRadiusType(PressureVesselInput.RADIUSTYPE_INNER);
        MinimalReserveFactorImplementation calculator = new MinimalReserveFactorImplementation(input);

        double[] expected = new double[4];
        for (int i = 0; i < expected.length; i++) {
            expected[i] = calculator.getMinimalReserveFactor(createLaminate(i));
            assertTrue("" + expected[i], expected[i] > 0.0 && expected[i] < 100.0);
        }
        double[] found = IntStream.range(0, 20000).parallel()
                .mapToDouble(i -> calculator.getMinimalReserveFactor(createLaminate(i % 4))).toArray();
        for (int i = 0; i < found.length; i++) {
            assertEquals("Rechnung " + i, expected[i % 4], found[i], 0.0);
        }
    }

    private static Laminat createLaminate(int number) {
        DefaultMaterial material = new DefaultMaterial("cfk", "CFK", 141000.0, 9340.0, 0.35, 4500.0, 1.7e-9, false);
        material.setRParTen(2000.0);
        material.setRParCom(1500.0);
        material.setRNorTen(50.0);
        material.setRNorCom(200.0);
        material.setRShear(80.0);
        material.putAdditionalValue(Puck.PSPD, 0.3);
        material.putAdditionalValue(Puck.PSPZ, 0.35);
        material.putAdditionalValue(Puck.A0, 0.5);
        material.putAdditionalValue(Puck.LAMBDA_MIN, 0.5);
        Laminat laminat = new Laminat("", "", false);
        for (int i = 0; i <= number; i++) {
            laminat.addLayer(new DataLayer("", "", material, 55.0, 0.5));
            laminat.addLayer(new DataLayer("", "", material, -55.0 + 10.0 * number, 0.5));
        }
        return laminat;
    }
}
