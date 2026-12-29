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
package de.elamx.laminatfailurebody;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import static org.junit.Assert.assertArrayEquals;
import org.junit.Test;

public class PlyFailureCriterionTest {

    private static final int FIRST = PlyFailureCriterion.FIRST_PLY_FAILURE;
    private static final int FINAL = PlyFailureCriterion.FINAL_FAILURE;

    /** Die Rechnung endete nicht: allgemeines Materialversagen und Lagen, die erneut auf Zwischenfaserbruch versagen. */
    @Test(timeout = 20000)
    public void finalFailureEnds() {
        for (String name : new String[]{"vonMises", "Tresca"}) {
            // Versagen der ersten Lage ist hier das Ende
            assertArrayEquals(name, axisIntersections(name, FIRST, 0.0, 90.0, 90.0, 0.0), axisIntersections(name, FINAL, 0.0, 90.0, 90.0, 0.0), 1e-9);
        }
        axisIntersections("ZTL", FINAL, 0.0, 90.0, 0.0, 90.0, 0.0);
    }

    /** Vergleichswerte aus eLamX 3.0.2 */
    @Test
    public void knownLaminatesKeepTheirValues() {
        double[] angles = {0.0, 45.0, -45.0, 90.0, 90.0, 0.0};
        assertArrayEquals(new double[]{263.53020432255187, -368.5333527658948, 110.45250971662732, -256.43973872094614, 90.01899085954378, -93.65902241986619},
                axisIntersections("Puck", FIRST, angles), 1e-8);
        assertArrayEquals(new double[]{535.0543682034183, -368.5333527658948, 361.9410311792759, -268.8470310783927, 90.01899085954378, -93.65902241986619},
                axisIntersections("Puck", FINAL, angles), 1e-8);
        assertArrayEquals(new double[]{541.5631897975966, -370.4459842930396, 361.94103117927597, -268.8470310783927, 92.09665396939619, -92.09665396939619},
                axisIntersections("MaxStress", FINAL, angles), 1e-8);
    }

    private static double[] axisIntersections(String criterion, int type, double... angles) {
        return calculate(criterion, type, angles).getAxisIntersections();
    }

    private static PlyFailureCriterion.FailureSurfaceResult calculate(String criterion, int type, double... angles) {
        return new PlyFailureCriterion(laminate(criterion, angles), colors(angles.length), type, 40).getCriterion();
    }

    private static Laminat laminate(String criterion, double... angles) {
        DefaultMaterial m = Criteria.material(criterion);
        Laminat lam = new Laminat("1", "Test", false);
        for (double angle : angles) {
            lam.addLayer(new DataLayer("1", "1", m, angle, 0.125, Criteria.get(criterion)));
        }
        return lam;
    }

    private static ArrayList<Color> colors(int layers) {
        return new ArrayList<>(Collections.nCopies(layers, Color.RED));
    }
}
