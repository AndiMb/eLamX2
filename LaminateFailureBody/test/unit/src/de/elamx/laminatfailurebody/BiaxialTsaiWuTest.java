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
import de.elamx.laminate.addFailureCriteriaAbaqus.AbaqusTsaiWu;
import de.elamx.laminate.addFailureCriteriaAutodesk.AutodeskTsaiWu;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class BiaxialTsaiWuTest {

    @Test
    public void autodesk() {
        check("AutodeskTsaiWu", AutodeskTsaiWu.SIG_BIAX);
    }

    @Test
    public void abaqus() {
        check("AbaqusTsaiWu", AbaqusTsaiWu.SIG_BIAX);
    }

    private static void check(String name, String sigBiax) {
        DefaultMaterial m = Criteria.cfrp();
        for (double s : new double[]{59.5, 60.0, 60.5}) {
            m.putAdditionalValue(sigBiax, s);
            assertNull(Criteria.get(name).getInputError(m));
            assertEquals(1.0, Criteria.rf(name, m, s, s, 0.0), 1e-9);
            assertEquals(1.0, Criteria.rf(name, m, m.getRParTen(), 0.0, 0.0), 1e-9);

            float[] v = Criteria.get(name).getAsMesh(m, 1.0).getVertices();
            for (int i = 0; i < v.length; i += 3) {
                if (v[i] != 0.0f) {
                    assertEquals(1.0, Criteria.rf(name, m, v[i], v[i + 1], v[i + 2]), 1e-3);
                }
            }
        }

        // |F12| >= sqrt(F11*F22): offener Versagenskörper
        m.putAdditionalValue(sigBiax, 100.0);
        assertNotNull(Criteria.get(name).getInputError(m));
        assertTrue(Double.isNaN(Criteria.get(name).getCheckedReserveFactor(m, null, Criteria.state(m, 10.0, 10.0, 0.0)).getMinimalReserveFactor()));
    }
}
