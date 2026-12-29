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
package de.elamx.laminate.addFailureCriteria;

import static org.junit.Assert.assertEquals;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Layer;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.ReserveFactor;
import org.junit.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

/** Von Hand nachgerechnete Reservefaktoren, siehe Issue 4. */
public class MaxStrainTest {

    private static final double EPS_X = 0.01;
    private static final double EPS_Y = 0.004;
    private static final double GAMMA_XY = 0.02;

    private static ReserveFactor evaluate(boolean global, double angle, double... strain) throws Exception {
        FileObject obj = FileUtil.createMemoryFileSystem().getRoot().createData("MaxStrain", "instance");
        for (String color : new String[]{"color.r", "color.g", "color.b"}) {
            obj.setAttribute(color, "0.5");
        }
        DefaultMaterial m = new DefaultMaterial("m", "m", 140000.0, 10000.0, 0.3, 5000.0, 1.6e-9, false);
        m.putAdditionalValue(MaxStrain.EPS_X, EPS_X);
        m.putAdditionalValue(MaxStrain.EPS_Y, EPS_Y);
        m.putAdditionalValue(MaxStrain.GAMMA_XY, GAMMA_XY);
        m.putAdditionalValue(MaxStrain.GLOBAL_LOCAL, global ? 1.0 : 0.0);
        MaxStrain criterion = new MaxStrain(obj);
        Layer layer = new DataLayer("l", "l", m, angle, 0.125, criterion);
        return criterion.getReserveFactor(m, layer, new StressStrainState(new double[3], strain));
    }

    private static double rf(double... strain) throws Exception {
        return evaluate(false, 30.0, strain).getMinimalReserveFactor();
    }

    @Test
    public void limitDividedByStrain() throws Exception {
        for (double sign : new double[]{1.0, -1.0}) {
            assertEquals(10.0, rf(sign * 0.001, 0.0, 0.0), 1e-12);
            assertEquals(4.0, rf(0.0, sign * 0.001, 0.0), 1e-12);
            // technische Schubdehnung, nicht die halbe
            assertEquals(20.0, rf(0.0, 0.0, sign * 0.001), 1e-12);
        }
    }

    @Test
    public void smallestValueDecides() throws Exception {
        ReserveFactor rf = evaluate(false, 0.0, 0.002, 0.0005, 0.002);
        assertEquals(5.0, rf.getMinimalReserveFactor(), 1e-12);
        assertEquals(ReserveFactor.FIBER_FAILURE, rf.getFailureType());
        rf = evaluate(false, 0.0, 0.001, 0.002, 0.002);
        assertEquals(2.0, rf.getMinimalReserveFactor(), 1e-12);
        assertEquals(ReserveFactor.MATRIX_FAILURE, rf.getFailureType());
    }

    /** Dehnung 0,001 in x-Richtung des Laminats, in einer 45°-Lage ist das halb Längs-, halb Querdehnung und Schub. */
    @Test
    public void globalStrains() throws Exception {
        double[] local = {0.0005, 0.0005, -0.001};
        assertEquals(10.0, evaluate(true, 45.0, local).getMinimalReserveFactor(), 1e-9);
        assertEquals(8.0, evaluate(false, 45.0, local).getMinimalReserveFactor(), 1e-9);
    }
}
