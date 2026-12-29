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
import de.elamx.laminate.addFailureCriteriaLSDYNA.LSDYNAChangChang;
import de.elamx.laminate.addFailureCriteriaLSDYNA.LSDYNATsaiWu;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class LSDYNABetaTest {

    private final DefaultMaterial m = Criteria.cfrp();

    @Test
    public void betaWeightsTheShearForBothSigns() {
        m.putAdditionalValue(LSDYNAChangChang.BETA, 0.5);
        m.putAdditionalValue(LSDYNATsaiWu.BETA, 0.5);
        double expected = 1.0 / Math.sqrt(Math.pow(1000.0 / 2080.0, 2) + 0.5 * Math.pow(60.0 / 110.0, 2));
        for (String name : new String[]{"LSDYNAChangChang", "LSDYNATsaiWu"}) {
            assertEquals(expected, Criteria.rf(name, m, 1000.0, 0.0, 60.0), 1e-9);
            assertEquals(expected, Criteria.rf(name, m, 1000.0, 0.0, -60.0), 1e-9);
        }
    }

    /** Mit beta = 1 ist MAT_054 für Faserzug das Kriterium von Hashin. */
    @Test
    public void betaOneIsHashin() {
        m.putAdditionalValue(LSDYNAChangChang.BETA, 1.0);
        for (double t : new double[]{0.0, 20.0, -60.0, 100.0}) {
            assertEquals(Criteria.rf("Hashin", m, 1500.0, 10.0, t), Criteria.rf("LSDYNAChangChang", m, 1500.0, 10.0, t), 1e-9);
        }
    }

    /** Sehr kleine Spannungen ohne Faserspannung warfen eine MissingResourceException. */
    @Test
    public void tinyStressesAreAccepted() {
        for (String name : new String[]{"LSDYNAChangChang", "LSDYNATsaiWu"}) {
            assertEquals(1.0, Criteria.rf(name, m, 0.0, 0.0, 1e-9) * 1e-9 / 110.0, 1e-9);
        }
    }
}
