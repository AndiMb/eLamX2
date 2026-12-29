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

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.Test;

/** Berechnungen in mehreren Fenstern oder während einer Optimierung laufen gleichzeitig. */
public class ConcurrentCalculationTest {

    private static final int RUNS = 400;

    private final CLT_Laminate laminate = createLaminate();

    private static CLT_Laminate createLaminate() {
        DefaultMaterial material = new DefaultMaterial("material", "CFK", 141000.0, 9340.0, 0.35, 4500.0, 1.7e-9, false);
        Laminat laminat = new Laminat("laminat", "Laminat", true);
        List<DataLayer> layers = new ArrayList<>();
        for (double angle : new double[]{0.0, 45.0, -45.0, 90.0}) {
            layers.add(new DataLayer("layer" + angle, "Lage", material, angle, 0.125));
        }
        laminat.addLayers(layers);
        return new CLT_Laminate(laminat);
    }

    @Test
    public void buckling() throws Exception {
        check(terms -> Buckling.calc(laminate, new BucklingInput(500.0, 300.0, -1.0, 0.0, 0.0,
                new StandardDMatrixServiceImpl(), 0, 0, terms, 3)).getEigenvalues_());
    }

    @Test
    public void bucklingWithLegendre() throws Exception {
        check(terms -> {
            BucklingInput input = new BucklingInput(500.0, 300.0, -1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), 0, 0, terms + 6, 9);
            input.setAnsatz(Ansatz.LEGENDRE);
            return Buckling.calc(laminate, input).getEigenvalues_();
        });
    }

    @Test
    public void vibration() throws Exception {
        check(terms -> Vibration.calc(laminate, new VibrationInput(500.0, 300.0,
                new StandardDMatrixServiceImpl(), 0, 0, terms, 3)).getEigenvalues_());
    }

    private interface Calculation {

        double[] calc(int terms) throws Exception;
    }

    private static void check(Calculation calculation) throws Exception {
        double[][] expected = {calculation.calc(2), calculation.calc(3), calculation.calc(4)};
        ExecutorService threads = Executors.newFixedThreadPool(4);
        try {
            List<Future<double[]>> results = new ArrayList<>();
            for (int i = 0; i < RUNS; i++) {
                int terms = 2 + i % 3;
                results.add(threads.submit(() -> calculation.calc(terms)));
            }
            for (int i = 0; i < RUNS; i++) {
                assertArrayEquals("Berechnung " + i, expected[i % 3], results.get(i).get(), 0.0);
            }
        } finally {
            threads.shutdownNow();
        }
    }
}
