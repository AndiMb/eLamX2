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

import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_LastPlyFailureResult;
import de.elamx.clt.Loads;
import de.elamx.clt.Strains;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Material;
import de.elamx.laminate.addFailureCriteriaLSDYNA.LSDYNAChangChang;
import de.elamx.laminate.addFailureCriteriaLSDYNA.LSDYNATsaiWu;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.Set;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class FailureTypeTest {

    /** Kriterien, die nicht zwischen Faser- und Matrixversagen unterscheiden */
    private static final Set<String> GENERAL = Set.of("vonMises", "Tresca", "TsaiWu", "TsaiHill", "Hoffman", "AbaqusTsaiWu", "AbaqusAzziTsaiHill", "AutodeskTsaiWu");

    @Test
    public void uniaxialStressesGiveTheExpectedFailureType() {
        for (String name : Criteria.names()) {
            if (GENERAL.contains(name)) {
                continue;
            }
            Material m = Criteria.cfrp();
            m.putAdditionalValue(LSDYNAChangChang.BETA, 1.0);
            m.putAdditionalValue(LSDYNATsaiWu.BETA, 1.0);
            for (double load : new double[]{1.0, 37.0, 1234.5}) {
                check(name, m, ReserveFactor.FIBER_FAILURE, load, 0.0, 0.0);
                check(name, m, ReserveFactor.FIBER_FAILURE, -load, 0.0, 0.0);
                if (!name.equals("FibreFailure")) {
                    check(name, m, ReserveFactor.MATRIX_FAILURE, 0.0, load, 0.0);
                    check(name, m, ReserveFactor.MATRIX_FAILURE, 0.0, -load, 0.0);
                    if (name.equals("Edge")) {
                        check(name, m, ReserveFactor.MATRIX_FAILURE, 0.0, 0.0, load);
                        continue; // eigene Bedingung für Faserdruck mit Schub
                    }
                    // im Laminat ist die Faserspannung nur bis auf Rundung null
                    for (double noise : new double[]{0.0, 1e-13, -1e-13}) {
                        check(name, m, ReserveFactor.MATRIX_FAILURE, noise, 0.0, load);
                        check(name, m, ReserveFactor.MATRIX_FAILURE, noise, 0.0, -load);
                    }
                }
            }
        }
    }

    /** Ein Wert für alle Spannungen sagt nichts über die Versagensart aus. */
    @Test
    public void interactiveCriteriaReportGeneralFailure() {
        for (String name : GENERAL) {
            Material m = Criteria.material(name);
            check(name, m, ReserveFactor.GENERAL_MATERIAL_FAILURE, 100.0, 0.0, 0.0);
            check(name, m, ReserveFactor.GENERAL_MATERIAL_FAILURE, 0.0, 10.0, 0.0);
        }
    }

    /** Jede Lage versagt höchstens einmal, danach endet die Rechnung. */
    @Test
    public void lastPlyFailureEndsForInteractiveCriteria() {
        for (String name : GENERAL) {
            Laminat lam = new Laminat("1", "Test", false);
            for (double angle : new double[]{0.0, 90.0, 45.0, 90.0, 0.0}) {
                lam.addLayer(new DataLayer("1", "1", Criteria.material(name), angle, 0.125, Criteria.get(name)));
            }
            Loads loads = new Loads();
            loads.setN_x(100.0);
            CLT_LastPlyFailureResult result = CLT_Calculator.determineValuesLastPlyFailure(new CLT_Laminate(lam), loads, new Strains(), new boolean[6], 0.1, 0.003, 1.0, false);
            int steps = result.getRf_min().length;
            assertTrue(name + " " + steps, steps >= 1 && steps <= 5);
            for (int ii = 0; ii < steps; ii++) {
                assertEquals(ReserveFactor.GENERAL_MATERIAL_FAILURE, result.getFailureType()[ii].intValue());
                assertArrayEquals(result.getFb_fail()[ii], result.getZfw_fail()[ii]);
            }
        }
    }

    private static void check(String name, Material m, int type, double... stress) {
        assertEquals(name + " " + stress[0] + " " + stress[1] + " " + stress[2], type, Criteria.evaluate(name, m, stress).getFailureType());
    }
}
