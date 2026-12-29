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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Stiffener.Properties.DefaultStiffenerProperties;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import org.junit.Test;

public class StiffenerMassTest {

    private static final double E = 70000.0;
    private static final double RHO = 2.7e-9;

    private final CLT_Laminate laminate = TestLaminates.isotropic(E, 0.3, 1.0, RHO);

    /** Bei isotroper Platte ist die Steife in x-Richtung dasselbe wie eine in y-Richtung bei vertauschten Seiten. */
    @Test
    public void directionsAreEquivalent() {
        for (double position : new double[]{0.0, 60.0, -100.0}) {
            double[] x = frequencies(500.0, 300.0, StiffenerProperties.X_DIRECTION, position, 200.0);
            double[] y = frequencies(300.0, 500.0, StiffenerProperties.Y_DIRECTION, position, 200.0);
            for (int i = 0; i < x.length; i++) {
                assertEquals("Position " + position + ", Eigenform " + (i + 1), y[i], x[i], 1e-8 * y[i]);
            }
        }
    }

    /** Am gelagerten Rand bewegt sich die Steife nicht, ihre Masse hat dort keine Wirkung. */
    @Test
    public void massOnSupportedEdgeHasNoEffect() {
        for (double edge : new double[]{-150.0, 150.0}) {
            assertArrayEquals(frequencies(500.0, 300.0, StiffenerProperties.X_DIRECTION, edge, 0.0),
                    frequencies(500.0, 300.0, StiffenerProperties.X_DIRECTION, edge, 200.0), 1e-6);
        }
    }

    private double[] frequencies(double length, double width, int direction, double position, double area) {
        VibrationInput input = new VibrationInput(length, width, new StandardDMatrixServiceImpl(), 0, 0, 6, 6);
        input.addStiffenerProperty(new DefaultStiffenerProperties("Steife", direction, position, E, 0.0, 0.0, 0.0, 0.0, area, RHO));
        return Vibration.calc(laminate, input).getFrequencies();
    }
}
