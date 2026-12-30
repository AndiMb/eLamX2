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
import static org.junit.Assert.assertTrue;

import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.Stiffener.Properties.DefaultStiffenerProperties;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plate.dmatrix.DMatrixService;
import de.elamx.clt.plate.dmatrix.DtildeDMatrixServiceImpl;
import de.elamx.clt.plate.dmatrix.SpecialOrthotropicDMatrixServiceImpl;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.util.Arrays;
import java.util.Random;
import org.junit.Test;

public class BucklingBoundTest {

    private static final double[][] ANGLES = {{0.0, 45.0, -45.0, 90.0}, {0.0, 90.0}, {30.0, -60.0, 15.0}, {20.0}};
    private static final double[][] LOADS = {{-1.0, 0.0, 0.0}, {-1.0, -0.5, 0.3}, {0.0, 0.0, 1.0}, {1.0, -1.0, 0.0}};

    /** Kein Laminat eines Zweigs beult später, als die Schranke sagt. */
    @Test
    public void noLaminateIsBetterThanItsBound() {
        DMatrixService[] services = {new StandardDMatrixServiceImpl(), new SpecialOrthotropicDMatrixServiceImpl(), new DtildeDMatrixServiceImpl()};
        int[] boundaries = {0, 1, 2, 4};
        Random random = new Random(1);
        int finite = 0;
        for (int run = 0; run < 4000; run++) {
            double[] angles = ANGLES[random.nextInt(ANGLES.length)];
            double[] load = LOADS[random.nextInt(LOADS.length)];
            BucklingInput input = new BucklingInput(500.0, 200.0 + random.nextInt(600), load[0], load[1], load[2], services[random.nextInt(3)],
                    boundaries[random.nextInt(4)], boundaries[random.nextInt(4)], 4, 4);
            if (run >= 3000) {
                input.setAnsatz(Ansatz.LEGENDRE);
                input.setM(4 + random.nextInt(12));
                input.setN(4 + random.nextInt(12));
            }
            if (random.nextInt(4) == 0) {
                input.addStiffenerProperty(new DefaultStiffenerProperties("x", StiffenerProperties.X_DIRECTION, 20.0, 70000.0, 200.0, 27000.0, 50.0, 40.0, 5.0, 2.7e-9));
            }
            double[] path = random.doubles(2 + random.nextInt(5)).map(x -> angles[(int) (x * angles.length)]).toArray();
            int fixed = 1 + random.nextInt(path.length - 1);
            boolean symmetric = random.nextBoolean();
            double offset = random.nextInt(4) == 0 ? 0.3 : 0.0;

            MinimalBucklingReserveFactorImpl calculator = new MinimalBucklingReserveFactorImpl(input);
            double bound = calculator.getReserveFactorBound(laminat(symmetric, offset, Arrays.copyOf(path, fixed)), path.length - fixed, angles);
            double exact = calculator.getMinimalReserveFactor(laminat(symmetric, offset, path));
            if (!Double.isInfinite(bound)) {
                finite++;
                assertTrue(run + ": " + exact + " > " + bound, exact <= bound * (1.0 + 1.0E-7));
            }
        }
        assertTrue("" + finite, finite > 3300);
    }

    /** Bei nur einem Winkel bleibt nichts abzuschätzen. */
    @Test
    public void boundIsExactForOneAngle() {
        BucklingInput input = new BucklingInput(500.0, 300.0, -1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), 0, 0, 5, 5);
        MinimalBucklingReserveFactorImpl calculator = new MinimalBucklingReserveFactorImpl(input);
        double exact = calculator.getMinimalReserveFactor(laminat(true, 0.0, 90.0, 90.0, 90.0));
        assertEquals(exact, calculator.getReserveFactorBound(laminat(true, 0.0, 90.0), 2, new double[]{90.0}), 1.0E-7 * exact);
    }

    /** Lose Platten verschieben sich ohne Energie, dort gibt es keine Schranke. */
    @Test
    public void noBoundWithoutSupport() {
        BucklingInput input = new BucklingInput(500.0, 300.0, -1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), 3, 5, 5, 5);
        assertEquals(Double.POSITIVE_INFINITY, new MinimalBucklingReserveFactorImpl(input).getReserveFactorBound(laminat(true, 0.0, 0.0), 2, ANGLES[0]), 0.0);
    }

    /** Die Kraft in mittragenden Steifen hängt vom Laminat ab, das deckt die Schranke nicht ab. */
    @Test
    public void noBoundIfTheStiffenersCarryLoad() {
        BucklingInput input = new BucklingInput(500.0, 300.0, -1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), 0, 0, 5, 5);
        input.addStiffenerProperty(new DefaultStiffenerProperties("x", StiffenerProperties.X_DIRECTION, 20.0, 70000.0, 200.0, 27000.0, 50.0, 40.0, 5.0, 2.7e-9));
        MinimalBucklingReserveFactorImpl calculator = new MinimalBucklingReserveFactorImpl(input);
        assertTrue(calculator.getReserveFactorBound(laminat(true, 0.0, 0.0), 2, ANGLES[0]) < Double.POSITIVE_INFINITY);
        input.setStiffenerLoad(true);
        assertEquals(Double.POSITIVE_INFINITY, new MinimalBucklingReserveFactorImpl(input).getReserveFactorBound(laminat(true, 0.0, 0.0), 2, ANGLES[0]), 0.0);
    }

    private static Laminat laminat(boolean symmetric, double offset, double... angles) {
        Laminat laminat = TestLaminates.laminat(new DefaultMaterial("cfk", "CFK", 140000.0, 9000.0, 0.3, 4600.0, TestLaminates.RHO, false), symmetric, 0.25, angles);
        laminat.setOffset(offset);
        return laminat;
    }
}
