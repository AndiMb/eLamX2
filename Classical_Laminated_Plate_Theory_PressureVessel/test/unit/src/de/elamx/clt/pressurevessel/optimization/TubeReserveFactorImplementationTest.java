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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.pressurevessel.PressureVesselInput;
import de.elamx.clt.pressurevessel.TubeQuantity;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.failure.Puck;
import java.util.Locale;
import java.util.stream.IntStream;
import org.junit.Test;

public class TubeReserveFactorImplementationTest {

    /** Die Bedingung für Drucktanks hält ein Rohr unter Außendruck für ausreichend, das beult. Sie muss das sagen. */
    @Test
    public void externalPressureOnAThinTube() {
        MinimalReserveFactorImplementation vessel = new MinimalReserveFactorImplementation(createVessel(-0.2));
        TubeReserveFactorImplementation tube = new TubeReserveFactorImplementation(createInput(-0.2));
        assertTrue(vessel.getMinimalReserveFactor(createLaminate(1)) > 1.0);
        assertTrue(tube.getMinimalReserveFactor(createLaminate(1)) < 1.0);
        assertTrue(tube.getMinimalReserveFactor(createLaminate(6)) > 1.0);
        assertTrue(vessel.getHtmlString(), vessel.getHtmlString().contains("<b>"));
        assertFalse(new MinimalReserveFactorImplementation(createVessel(0.2)).getHtmlString().contains("<b>"));
        assertTrue(tube.getHtmlString(), tube.getHtmlString().contains("L = "));
    }

    @Test
    public void withoutLengthThereIsNoResult() {
        PressureVesselInput input = createInput(-0.2);
        input.getTube().set(TubeQuantity.LENGTH, TubeQuantity.LENGTH.getDefault());
        TubeReserveFactorImplementation tube = new TubeReserveFactorImplementation(input);
        assertThrows(ArithmeticException.class, () -> tube.getMinimalReserveFactor(createLaminate(1)));
    }

    @Test
    public void copyIsIndependent() {
        PressureVesselInput input = createInput(-0.2);
        TubeReserveFactorImplementation copy = (TubeReserveFactorImplementation) new TubeReserveFactorImplementation(input).getCopy();
        input.getTube().set(TubeQuantity.LENGTH, 50.0);
        assertEquals(500.0, copy.getInput().getTube().get(TubeQuantity.LENGTH), 0.0);
    }

    @Test
    public void laminatesCanBeCheckedAtTheSameTime() {
        TubeReserveFactorImplementation tube = new TubeReserveFactorImplementation(createInput(-0.2));
        double[] expected = IntStream.range(0, 4).mapToDouble(i -> tube.getMinimalReserveFactor(createLaminate(i + 1))).toArray();
        double[] found = IntStream.range(0, 80).parallel().mapToDouble(i -> tube.getMinimalReserveFactor(createLaminate(i % 4 + 1))).toArray();
        for (int i = 0; i < found.length; i++) {
            assertEquals(expected[i % 4], found[i], 0.0);
        }
    }

    private static PressureVesselInput createVessel(double pressure) {
        PressureVesselInput input = new PressureVesselInput();
        input.setRadius(100.0);
        input.setPressure(pressure);
        return input;
    }

    private static PressureVesselInput createInput(double pressure) {
        PressureVesselInput input = createVessel(pressure);
        input.getTube().set(TubeQuantity.LENGTH, 500.0);
        return input;
    }

    private static Laminat createLaminate(int repetitions) {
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
        Laminat laminat = new Laminat("", String.format(Locale.ROOT, "%d", repetitions), false);
        for (int i = 0; i < repetitions; i++) {
            for (double angle : new double[]{90.0, 45.0, -45.0, 0.0}) {
                laminat.addLayer(new DataLayer("", "", material, angle, 0.125));
            }
        }
        return laminat;
    }
}
