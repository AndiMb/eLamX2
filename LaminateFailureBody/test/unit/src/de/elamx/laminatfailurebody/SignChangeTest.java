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

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.addFailureCriteriaLSDYNA.LSDYNAChangChang;
import de.elamx.laminate.addFailureCriteriaLSDYNA.LSDYNATsaiWu;
import java.util.Arrays;
import java.util.Random;
import org.junit.Test;

/**
 * Viele Kriterien haben für Zug und Druck eigene Formeln. Ist eine Spannung nur wegen der Rundung nicht genau 0, darf ihr
 * Vorzeichen nicht über den Reservefaktor entscheiden.
 */
public class SignChangeTest {

    /** Reiner Schub mit Querdruck: Der Schub zählt beim Faserzug, nicht beim Faserdruck. */
    @Test
    public void bothFormulasCountAtZero() {
        DefaultMaterial m = Criteria.cfrp();
        m.setRNorCom(250.0);
        m.setRShear(80.0);
        double expected = 80.0 / 90.0;
        for (double noise : new double[]{0.0, 7.0e-15, -7.0e-15, 1.0e-9, -1.0e-9}) {
            assertEquals(expected, Criteria.rf("Hashin", m, noise, -60.0, 90.0), 1.0e-9);
        }
        // Außerhalb der Rundung gilt nur die eigene Formel
        assertTrue(Criteria.rf("Hashin", m, -1.0e-3, -60.0, 90.0) > 1.01 * expected);
        // Ohne Versagen in dieser Richtung bleibt der Reservefaktor unendlich
        assertEquals(Double.POSITIVE_INFINITY, Criteria.rf("FibreFailure", m, 0.0, 50.0, 0.0), 0.0);
        // Mit konstantem Anteil gilt dasselbe
        StressStrainState nothing = Criteria.state(m, 0.0, 0.0, 0.0);
        assertEquals(expected, Criteria.get("Hashin").getCheckedReserveFactor(m, null, nothing, Criteria.state(m, -7.0e-15, -60.0, 90.0)).getMinimalReserveFactor(), 1.0e-9);
    }

    /** R / -0.0 ist -∞: Eine Null mit Vorzeichen darf den Reservefaktor nicht ändern, auch nicht mit konstantem Anteil. */
    @Test
    public void negativeZeroCountsAsZero() {
        StringBuilder differences = new StringBuilder();
        double[] values = {-0.0, 25.0, -25.0};
        for (String name : Criteria.names()) {
            DefaultMaterial m = Criteria.material(name);
            for (int ii = 1; ii < 27; ii++) {
                double[] negative = {values[ii % 3], values[ii / 3 % 3], values[ii / 9]};
                double[] positive = {negative[0] + 0.0, negative[1] + 0.0, negative[2] + 0.0};
                StressStrainState load = Criteria.state(m, 10.0, -10.0, 10.0);
                double[] expected = {Criteria.rf(name, m, positive),
                    Criteria.get(name).getCheckedReserveFactor(m, null, Criteria.state(m, positive), load).getMinimalReserveFactor()};
                double[] actual = {Criteria.rf(name, m, negative),
                    Criteria.get(name).getCheckedReserveFactor(m, null, Criteria.state(m, negative), load).getMinimalReserveFactor()};
                if (!Arrays.equals(expected, actual)) {
                    differences.append(name).append(' ').append(Arrays.toString(negative)).append(": ").append(Arrays.toString(actual))
                            .append(" statt ").append(Arrays.toString(expected)).append('\n');
                }
            }
        }
        assertEquals("", differences.toString());
    }

    @Test
    public void roundingDoesNotDecideAboutTheReserveFactor() {
        StringBuilder jumps = new StringBuilder();
        for (String name : Criteria.names()) {
            Random random = new Random(1);
            int number = 0;
            String example = "";
            for (int ii = 0; ii < 7000; ii++) {
                DefaultMaterial m = Criteria.material(name);
                if (!Criteria.isMetal(name)) {
                    // Welche Formel den kleineren Wert liefert, hängt vom Verhältnis der Festigkeiten ab
                    m.setRNorTen(m.getRNorTen() * (0.5 + random.nextDouble()));
                    m.setRNorCom(m.getRNorCom() * (0.5 + 2.0 * random.nextDouble()));
                    m.setRShear(m.getRShear() * (0.5 + random.nextDouble()));
                    m.putAdditionalValue(LSDYNAChangChang.BETA, random.nextDouble());
                    m.putAdditionalValue(LSDYNATsaiWu.BETA, random.nextDouble());
                }
                double[] stress = new double[3];
                double max = 0.0;
                for (int jj = 0; jj < 3; jj++) {
                    // Alle Muster aus Spannungen, die 0 sind, und anderen
                    stress[jj] = (ii % 7 + 1 >> jj & 1) == 0 ? 0.0 : (jj == 0 ? 1000.0 : 100.0) * random.nextGaussian();
                    max = Math.max(max, Math.abs(stress[jj]));
                }
                double[] disturbed = stress.clone();
                for (int jj = 0; jj < 3; jj++) {
                    disturbed[jj] += 1.0e-12 * max * (2.0 * random.nextDouble() - 1.0);
                }
                double expected = Criteria.rf(name, m, stress);
                double actual = Criteria.rf(name, m, disturbed);
                if (!(Math.abs(actual - expected) <= 1.0e-6 * expected) && Double.compare(expected, actual) != 0) {
                    number++;
                    example = " z. B. " + java.util.Arrays.toString(stress) + " -> " + java.util.Arrays.toString(disturbed) + ": " + expected + " / " + actual;
                }
            }
            if (number > 0) {
                jumps.append('\n').append(name).append(": ").append(number).append(example);
            }
        }
        assertEquals("", jumps.toString());
    }
}
