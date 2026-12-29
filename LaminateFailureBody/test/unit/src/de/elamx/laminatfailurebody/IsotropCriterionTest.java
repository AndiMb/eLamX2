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
import de.elamx.laminate.failure.ReserveFactor;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class IsotropCriterionTest {

    /** Die Rechnung öffnete für jede Materialkopie einen Dialog, der Hinweis steht jetzt beim Ergebnis. */
    @Test
    public void anisotropicMaterialIsReportedInTheResult() {
        for (String name : new String[]{"vonMises", "Tresca"}) {
            DefaultMaterial m = Criteria.isotropic();
            ReserveFactor isotropic = Criteria.evaluate(name, m, 100.0, 20.0, 5.0);
            m.setEnor(0.5 * m.getEpar());
            ReserveFactor anisotropic = Criteria.evaluate(name, m, 100.0, 20.0, 5.0);
            assertEquals(isotropic.getMinimalReserveFactor(), anisotropic.getMinimalReserveFactor(), 0.0);
            assertFalse(isotropic.getFailureName().contains(m.getName()));
            assertTrue(anisotropic.getFailureName().contains(m.getName()));
        }
    }
}
