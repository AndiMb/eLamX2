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

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.failure.Puck;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class PuckTest {

    private final DefaultMaterial m = Criteria.cfrp();

    /** Der erlaubte Randwert ergibt dasselbe wie ein Wert knapp daneben. */
    @Test
    public void limitsOfTheParametersAreContinuous() {
        checkLimit(Puck.LAMBDA_MIN, 1.0, 1.0 - 1e-10);
        checkLimit(Puck.PSPD, 0.0, 1e-7);
    }

    private void checkLimit(String key, double limit, double near) {
        double old = m.getAdditionalValue(key);
        for (double s1 : new double[]{-1200.0, -900.0, 0.0, 500.0, 1500.0}) {
            for (double s2 : new double[]{-130.0, -50.0, 0.0, 30.0}) {
                for (double t : new double[]{0.0, 30.0, -90.0}) {
                    m.putAdditionalValue(key, limit);
                    double rf = Criteria.rf("Puck", m, s1, s2, t);
                    m.putAdditionalValue(key, near);
                    assertEquals(Criteria.rf("Puck", m, s1, s2, t), rf, 1e-4 * rf);
                }
            }
        }
        m.putAdditionalValue(key, old);
    }

    @Test
    public void meshIsValidAtTheLimits() {
        m.putAdditionalValue(Puck.LAMBDA_MIN, 1.0);
        m.putAdditionalValue(Puck.PSPD, 0.0);
        for (float v : Criteria.get("Puck").getAsMesh(m, 1.0).getVertices()) {
            assertEquals(true, Float.isFinite(v));
        }
    }
}
