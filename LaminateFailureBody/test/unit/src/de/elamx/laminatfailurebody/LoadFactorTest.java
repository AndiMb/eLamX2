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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Layer;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.addFailureCriteria.MaxStrain;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.Arrays;
import java.util.Random;
import org.junit.Test;

/** Reservefaktor, der nur den veränderlichen Anteil steigert, für alle Kriterien des Programms. */
public class LoadFactorTest {

    private static final double INF = Double.POSITIVE_INFINITY;

    private static ReserveFactor find(String name, DefaultMaterial m, double[] constant, double[] variable) {
        return Criteria.get(name).getCheckedReserveFactor(m, null, Criteria.state(m, constant), Criteria.state(m, variable));
    }

    private static double factor(String name, double[] constant, double[] variable) {
        return find(name, Criteria.material(name), constant, variable).getMinimalReserveFactor();
    }

    /** Reservefaktor des Kriteriums unter konstant + factor * veränderlich */
    private static double rfAt(String name, DefaultMaterial m, double[] constant, double[] variable, double factor) {
        double[] stress = new double[3];
        for (int ii = 0; ii < 3; ii++) {
            stress[ii] = constant[ii] + factor * variable[ii];
        }
        return Criteria.rf(name, m, stress);
    }

    @Test
    public void maxStressAsCalculatedByHand() {
        // Rn,Zug = 60, Rn,Druck = 140: Eigenspannung schadet und hilft
        assertEquals((60.0 - 20.0) / 25.0, factor("MaxStress", new double[]{0, 20, 0}, new double[]{0, 25, 0}), 1e-12);
        assertEquals((60.0 + 20.0) / 25.0, factor("MaxStress", new double[]{0, -20, 0}, new double[]{0, 25, 0}), 1e-12);
        assertEquals((140.0 + 20.0) / 25.0, factor("MaxStress", new double[]{0, 20, 0}, new double[]{0, -25, 0}), 1e-12);
        // Der Schub erreicht die Grenze zuerst
        ReserveFactor rf = find("MaxStress", Criteria.cfrp(), new double[]{100, 20, -30}, new double[]{500, 10, 70});
        assertEquals((110.0 + 30.0) / 70.0, rf.getMinimalReserveFactor(), 1e-12);
        assertEquals(Criteria.evaluate("MaxStress", Criteria.cfrp(), 0, 0, 1).getFailureName(), rf.getFailureName());
        assertEquals(ReserveFactor.MATRIX_FAILURE, rf.getFailureType());
    }

    @Test
    public void quadraticCriterionAsCalculatedByHand() {
        // Tsai-Wu quer: F2 * s + F22 * s^2 = 1 hat die Wurzeln 60 und -140
        assertEquals((60.0 + 33.0) / 12.0, factor("TsaiWu", new double[]{0, -33, 0}, new double[]{0, 12, 0}), 1e-10);
        assertEquals((140.0 - 33.0) / 12.0, factor("TsaiWu", new double[]{0, -33, 0}, new double[]{0, -12, 0}), 1e-10);
    }

    @Test
    public void failureWithoutLoadGivesZero() {
        for (String name : Criteria.names()) {
            if (name.equals("MaxStrain")) {
                continue; // eigene Grenzen, siehe maxStrainUsesStrains
            }
            double s = name.equals("FibreFailure") || Criteria.isMetal(name) ? 3000.0 : 0.0;
            DefaultMaterial m = Criteria.material(name);
            double[] constant = {s, 100, 200};
            ReserveFactor rf = find(name, m, constant, new double[]{1, -2, 3});
            assertEquals(name, 0.0, rf.getMinimalReserveFactor(), 0.0);
            assertEquals(name, Criteria.evaluate(name, m, constant).getFailureName(), rf.getFailureName());
            assertEquals(name, Criteria.evaluate(name, m, constant).getFailureType(), rf.getFailureType());
        }
    }

    @Test
    public void withoutChangingLoadNothingFails() {
        for (String name : Criteria.names()) {
            for (double[] constant : new double[][]{{0, 0, 0}, {10, 5, 3}, {-10, -5, 3}}) {
                ReserveFactor rf = find(name, Criteria.material(name), constant, new double[3]);
                assertEquals(name, INF, rf.getMinimalReserveFactor(), 0.0);
                assertEquals(name, "", rf.getFailureName());
                assertEquals(name, ReserveFactor.UNDAMAGED, rf.getFailureType());
            }
        }
        // Das Kriterium bewertet nur die Faserspannung, der Bruchkörper ist quer dazu offen
        assertEquals(INF, factor("FibreFailure", new double[]{1000, 20, 0}, new double[]{0, 50, 50}), 0.0);
        // Rundungsfehler in der Faserspannung sind keine Last
        assertEquals(INF, factor("FibreFailure", new double[]{1000, 20, 0}, new double[]{1e-15, 50, 50}), 0.0);
    }

    /** Ohne konstanten Anteil bleibt der Reservefaktor. Nicht für LaRC03: Dort hängt der Knickwinkel von der Last ab. */
    @Test
    public void withoutConstantPartTheReserveFactorRemains() {
        Random random = new Random(1);
        for (String name : Criteria.names()) {
            for (int ii = 0; ii < 200 && !name.equals("AnsysLaRC03"); ii++) {
                double[] stress = random(random, 100.0);
                double expected = Criteria.rf(name, Criteria.material(name), stress);
                assertEquals(name, expected, factor(name, new double[3], stress), 1e-9 * expected);
            }
        }
    }

    private static double[] random(Random random, double size) {
        double[] stress = new double[3];
        for (int ii = 0; ii < 3; ii++) {
            // Manche Komponenten fehlen, die Größenordnungen sind verschieden
            stress[ii] = random.nextInt(5) == 0 ? 0.0 : size * (2.0 * random.nextDouble() - 1.0) * Math.pow(10.0, random.nextInt(3) - 1);
        }
        return stress;
    }

    /**
     * An der Grenze ist der Reservefaktor 1, darunter nirgends kleiner. Nur wo ein
     * Kriterium springt, liegt er unmittelbar davor über und danach unter 1.
     */
    @Test
    public void findsTheFirstLimitForAllCriteria() {
        for (String name : Criteria.names()) {
            Random random = new Random(7);
            DefaultMaterial m = Criteria.material(name);
            int found = 0;
            for (int ii = 0; ii < 1000; ii++) {
                double[] constant = random(random, 60.0);
                double[] variable = random(random, 100.0);
                double start = Criteria.rf(name, m, constant);
                if (start <= 1.0 || ii % 3 == 0) {
                    // Dicht unter der Grenze beginnen, dort schneidet der Weg den Bruchkörper leichter mehrmals
                    double scale = start < 1e6 ? start * (1.0 - 0.1 * random.nextDouble()) : 1.0;
                    for (int jj = 0; jj < 3; jj++) {
                        constant[jj] *= scale;
                    }
                }
                if (Criteria.rf(name, m, constant) <= 1.0) {
                    continue;
                }
                double factor = find(name, m, constant, variable).getMinimalReserveFactor();
                String message = name + Arrays.toString(constant) + Arrays.toString(variable) + factor;
                if (factor == INF) {
                    factor = 1.0e4;
                } else {
                    found++;
                    double limit = rfAt(name, m, constant, variable, Math.max(factor, 1e-9));
                    if (Math.abs(limit - 1.0) > 1e-6) {
                        assertTrue(message, limit < 1.0 && rfAt(name, m, constant, variable, factor * (1.0 - 1e-9)) > 1.0);
                    }
                }
                for (int jj = 0; jj < 200; jj++) {
                    double rf = rfAt(name, m, constant, variable, factor * (1.0 - 1e-9) * jj / 200);
                    assertTrue(message, rf > 1.0 - 1e-9);
                }
            }
            assertTrue(name + found, found > 500);
        }
    }

    @Test
    public void maxStrainUsesStrains() {
        DefaultMaterial m = Criteria.cfrp();
        m.putAdditionalValue(MaxStrain.EPS_X, 0.01);
        m.putAdditionalValue(MaxStrain.EPS_Y, 0.005);
        m.putAdditionalValue(MaxStrain.GAMMA_XY, 0.02);
        Layer layer = new DataLayer("1", "1", m, 90.0, 0.1);
        for (double global : new double[]{0.0, 1.0}) {
            m.putAdditionalValue(MaxStrain.GLOBAL_LOCAL, global);
            // Freie Dehnung unter Temperatur: Dehnungen ohne Spannungen
            StressStrainState constant = new StressStrainState(new double[3], new double[]{0.0, -0.002, 0.0});
            StressStrainState variable = new StressStrainState(new double[]{0, 10, 0}, new double[]{0.0, 0.001, 0.0});
            double limit = global > 0.5 ? 0.01 : 0.005;
            assertEquals((limit + 0.002) / 0.001, Criteria.get("MaxStrain").getCheckedReserveFactor(m, layer, constant, variable).getMinimalReserveFactor(), 1e-9);
        }
    }

    @Test
    public void missingStrengthIsReported() {
        for (String name : Criteria.names()) {
            DefaultMaterial m = new DefaultMaterial("1", "", 141000.0, 9340.0, 0.35, 4500.0, 0.0, false);
            ReserveFactor expected = Criteria.get(name).getCheckedReserveFactor(m, null, Criteria.state(m, 1, 2, 3));
            if (Double.isNaN(expected.getMinimalReserveFactor())) {
                ReserveFactor rf = find(name, m, new double[]{1, 0, 0}, new double[]{0, 2, 3});
                assertTrue(name, Double.isNaN(rf.getMinimalReserveFactor()));
                assertEquals(expected.getFailureName(), rf.getFailureName());
            }
        }
    }
}
