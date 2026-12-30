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

import de.elamx.laminate.Material;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

/**
 * Eigenschaften, die jedes registrierte Versagenskriterium erfüllen muss.
 */
@RunWith(Parameterized.class)
public class CriteriaTest {

    @Parameterized.Parameters(name = "{0}")
    public static Collection<Object[]> criteria() {
        List<Object[]> list = new ArrayList<>();
        for (String name : Criteria.names()) {
            list.add(new Object[]{name});
        }
        return list;
    }

    private final String name;
    private final Material m;

    public CriteriaTest(String name) {
        this.name = name;
        this.m = Criteria.material(name);
    }

    @Test
    public void reserveFactorIsOneAtTheStrengths() {
        if (name.equals("MaxStrain")) {
            return; // rechnet mit Dehnungsgrenzen
        }
        assertEquals(1.0, Criteria.rf(name, m, m.getRParTen(), 0.0, 0.0), 1e-9);
        assertEquals(1.0, Criteria.rf(name, m, -m.getRParCom(), 0.0, 0.0), 1e-9);
        if (name.equals("FibreFailure")) {
            return;
        }
        assertEquals(1.0, Criteria.rf(name, m, 0.0, m.getRNorTen(), 0.0), 1e-9);
        assertEquals(1.0, Criteria.rf(name, m, 0.0, -m.getRNorCom(), 0.0), 1e-9);
        if (Criteria.isMetal(name)) {
            return; // die Schubfestigkeit folgt aus der Zugfestigkeit
        }
        assertEquals(1.0, Criteria.rf(name, m, 0.0, 0.0, m.getRShear()), 1e-9);
        assertEquals(1.0, Criteria.rf(name, m, 0.0, 0.0, -m.getRShear()), 1e-9);
    }

    @Test
    public void reserveFactorIsALoadFactor() {
        for (double[] s : randomStresses()) {
            double rf = Criteria.rf(name, m, s);
            assertTrue(name + " " + s[0] + " " + s[1] + " " + s[2] + ": " + rf, rf > 0.0);
            if (rf < 1e6) {
                assertEquals(1.0, Criteria.rf(name, m, rf * s[0], rf * s[1], rf * s[2]), 1e-8);
                assertEquals(1.0, Criteria.rf(name, m, 1e-3 * s[0], 1e-3 * s[1], 1e-3 * s[2]) * 1e-3 / rf, 1e-8);
            }
        }
    }

    @Test
    public void signOfShearDoesNotMatter() {
        for (double[] s : randomStresses()) {
            ReserveFactor plus = Criteria.evaluate(name, m, s[0], s[1], s[2]);
            ReserveFactor minus = Criteria.evaluate(name, m, s[0], s[1], -s[2]);
            assertEquals(1.0, minus.getMinimalReserveFactor() / plus.getMinimalReserveFactor(), 1e-9);
            assertEquals(plus.getFailureType(), minus.getFailureType());
        }
    }

    @Test
    public void meshLiesOnTheFailureSurface() {
        float[] v = Criteria.get(name).getAsMesh(m, 1.0).getVertices();
        int checked = 0;
        for (int i = 0; i < v.length; i += 3) {
            if (v[i + 1] == 0.0f && v[i + 2] == 0.0f) {
                continue; // Mitte der Stirnflächen und leere Vierecke
            }
            // Sind die Formeln für Zug und Druck in Faserrichtung bei 0 verschieden, hat der Körper dort eine Stufe
            double side = v[i] == 0.0f && Criteria.rf(name, m, 0.0, v[i + 1], v[i + 2]) < 0.999 ? 1e-3 : 0.0;
            double rf = Math.max(Criteria.rf(name, m, v[i] + side, v[i + 1], v[i + 2]), Criteria.rf(name, m, v[i] - side, v[i + 1], v[i + 2]));
            assertEquals(v[i] + " " + v[i + 1] + " " + v[i + 2], 1.0, rf, 1e-3);
            checked++;
        }
        assertTrue(checked > 0);
    }

    private static double[][] randomStresses() {
        Random random = new Random(1);
        double[][] stresses = new double[2000][];
        for (int i = 0; i < stresses.length; i++) {
            stresses[i] = new double[]{(2.0 * random.nextDouble() - 1.0) * 1500.0, (2.0 * random.nextDouble() - 1.0) * 150.0, (2.0 * random.nextDouble() - 1.0) * 120.0};
        }
        return stresses;
    }
}
