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
package de.elamx.clt;

import static org.junit.Assert.assertArrayEquals;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class NormalizedFlexuralModuliTest {

    /** [0/90/0] mit einfacher Dicke, [0/90/90/0] mit dünnen Mittellagen und [0_2/90/90/0_2] sind dieselbe Platte. */
    @Test
    public void sameStackingGivesSameModuli() {
        double[][] expected = moduli(new double[]{0, 0, 90, 90, 0, 0}, 1, 1, 1, 1, 1, 1);
        assertMatrix(expected, moduli(new double[]{0, 90, 0}, 2, 2, 2));
        assertMatrix(expected, moduli(new double[]{0, 90, 90, 0}, 2, 1, 1, 2));
    }

    /** gerade Lagenzahl und gleiche Dicken: Werte wie in 3.0.2 nach Tsai/Hahn (5.49) */
    @Test
    public void evenNumberOfLayers() {
        double[][] outer = moduli(new double[]{30, 30}, 1, 1);
        double[][] inner = moduli(new double[]{-60, -60}, 1, 1);
        double[][] expected = new double[3][3];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                expected[i][j] = 7.0 / 8.0 * outer[i][j] + 1.0 / 8.0 * inner[i][j];
            }
        }
        assertMatrix(expected, moduli(new double[]{30, -60, -60, 30}, 1, 1, 1, 1));
    }

    private static double[][] moduli(double[] angles, double... thicknesses) {
        DefaultMaterial material = new DefaultMaterial("cfk", "CFK", 140000.0, 9000.0, 0.3, 4600.0, 1.6e-9, false);
        Laminat laminat = new Laminat("laminat", "Laminat", false);
        List<DataLayer> layers = new ArrayList<>();
        for (int i = 0; i < angles.length; i++) {
            layers.add(new DataLayer("layer" + i, "Lage", material, angles[i], 0.125 * thicknesses[i]));
        }
        laminat.addLayers(layers);
        return new CLT_Laminate(laminat).getNormalizedOffAxisFlexuralModuli();
    }

    private static void assertMatrix(double[][] expected, double[][] actual) {
        for (int i = 0; i < 3; i++) {
            assertArrayEquals(expected[i], actual[i], 1.0E-6);
        }
    }
}
