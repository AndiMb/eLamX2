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
package de.elamx.clt.plateui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.DeformationInput;
import de.elamx.clt.plate.Input;
import de.elamx.clt.plate.Mechanical.PointLoad;
import de.elamx.clt.plate.Stiffener.Properties.DefaultStiffenerProperties;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plate.VibrationInput;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.util.List;
import java.util.UUID;
import org.junit.Before;
import org.junit.Test;

/** Die Meldungen landen im Displayer von {@link PlateWindowsTest}. */
public class PlateInputCheckTest {

    private final DeformationInput input = new DeformationInput();
    private CLT_Laminate laminate;

    @Before
    public void setUp() {
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "Mat", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Laminat", false);
        laminat.addLayers(List.of(new DataLayer(UUID.randomUUID().toString(), "Lage", material, 0.0, 0.5)));
        laminate = new CLT_Laminate(laminat);
        input.setLength(500.0);
        input.setWidth(300.0);
        input.setM(10);
        input.setN(10);
    }

    private int warnings() {
        PlateWindowsTest.MESSAGES.clear();
        assertTrue(PlateInputCheck.check(input, laminate));
        return PlateWindowsTest.MESSAGES.size();
    }

    @Test
    public void termsAlongTheLongerSideCount() {
        assertEquals(0, warnings());
        input.setLength(1500.0); // fünfmal so lang wie breit
        input.setM(4);
        assertEquals(1, warnings());
        input.setM(5);
        input.setN(1);
        assertEquals(0, warnings());
        input.setLength(60.0); // fünfmal so breit wie lang
        input.setM(1);
        input.setN(5);
        assertEquals(0, warnings());
        input.setM(10);
        input.setN(4);
        assertEquals(1, warnings());
    }

    /** Beweglich sind auch Platten mit nur einem gelenkigen Rand. Schwingen können sie trotzdem. */
    @Test
    public void movablePlates() {
        assertEquals(Ansatz.LEGENDRE, input.getAnsatz());
        for (int[] bc : new int[][]{{3, 3}, {3, 5}, {5, 3}}) {
            VibrationInput vibration = new VibrationInput();
            for (Input plate : new Input[]{input, vibration}) {
                plate.setBcx(bc[0]);
                plate.setBcy(bc[1]);
            }
            PlateWindowsTest.MESSAGES.clear();
            assertFalse(PlateInputCheck.check(input, laminate));
            assertEquals(1, PlateWindowsTest.MESSAGES.size());
            assertTrue(PlateInputCheck.check(vibration, laminate));
        }
        VibrationInput beam = new VibrationInput();
        beam.setAnsatz(Ansatz.BEAM);
        beam.setBcx(3);
        beam.setBcy(3);
        assertFalse(PlateInputCheck.check(beam, laminate));
    }

    private DefaultStiffenerProperties stiffener(int direction, double position) {
        DefaultStiffenerProperties stiffener = new DefaultStiffenerProperties("Steife", direction, position,
                70000.0, 100.0, 27000.0, 100.0, 5.0, 20.0, 2.7E-9);
        input.addStiffenerProperty(stiffener);
        return stiffener;
    }

    /** Die Lage zählt von der Plattenmitte, bei Steifen in x-Richtung also bis zur halben Breite. */
    @Test
    public void stiffenersOutsideThePlate() {
        DefaultStiffenerProperties x = stiffener(StiffenerProperties.X_DIRECTION, 150.0);
        DefaultStiffenerProperties y = stiffener(StiffenerProperties.Y_DIRECTION, -250.0);
        assertEquals(0, warnings());
        x.setPosition(-151.0);
        assertEquals(1, warnings());
        y.setPosition(251.0);
        assertEquals(1, warnings()); // eine Meldung für alle
        x.setPosition(0.0);
        assertEquals(1, warnings());
    }

    @Test
    public void pointLoadsOutsideThePlate() {
        PointLoad load = new PointLoad("Last", 250.0, -150.0, 1.0);
        input.addLoad(load);
        assertEquals(0, warnings());
        load.setX(251.0);
        assertEquals(1, warnings());
        load.setX(0.0);
        load.setY(-151.0);
        assertEquals(1, warnings());
    }
}
