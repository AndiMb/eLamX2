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
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.Loads;
import de.elamx.clt.Strains;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.Set;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import org.junit.Test;

public class MissingStrengthTest {

    /** Diese Kriterien kommen ohne Schubfestigkeit aus. */
    private static final Set<String> WITHOUT_SHEAR = Set.of("MaxStrain", "FibreFailure", "vonMises", "Tresca");

    @Test
    public void missingShearStrengthIsReported() {
        for (String name : Criteria.names()) {
            DefaultMaterial m = Criteria.material(name);
            assertNull(name, Criteria.get(name).getInputError(m));
            m.setRShear(0.0);
            ReserveFactor rf = Criteria.get(name).getCheckedReserveFactor(m, null, Criteria.state(m, 100.0, 10.0, 0.0));
            if (WITHOUT_SHEAR.contains(name)) {
                assertTrue(name, rf.getMinimalReserveFactor() > 0.0);
            } else {
                assertTrue(name, Double.isNaN(rf.getMinimalReserveFactor()));
                assertTrue(name + ": " + rf.getFailureName(), rf.getFailureName().contains("R\u2225\u22a5"));
            }
        }
    }

    @Test
    public void stressesAreCalculatedWithoutStrengths() {
        for (String name : Criteria.names()) {
            DefaultMaterial m = Criteria.material(name);
            m.setRParTen(0.0);
            m.setRParCom(0.0);
            m.setRNorTen(0.0);
            m.setRNorCom(0.0);
            m.setRShear(0.0);
            CLT_Laminate lam = new CLT_Laminate(laminate(name, m, m));
            Loads loads = new Loads();
            loads.setN_x(100.0);
            Strains strains = new Strains();
            CLT_Calculator.determineValues(lam, loads, strains, new boolean[6]);
            CLT_LayerResult[] results = CLT_Calculator.getLayerResults(lam, loads, strains);
            double stress = results[0].getSss_upper().getStress()[0];
            assertTrue(name, stress != 0.0 && Double.isFinite(stress));
            assertEquals(!name.equals("MaxStrain"), Double.isNaN(results[0].getRr_upper().getMinimalReserveFactor()));
        }
    }

    /** Eine Lage ohne Festigkeiten darf nicht als unzerstörbar gelten, egal an welcher Stelle sie liegt. */
    @Test
    public void lastPlyFailureReportsTheIncompleteLayer() {
        DefaultMaterial complete = Criteria.cfrp();
        DefaultMaterial incomplete = Criteria.cfrp();
        incomplete.setRNorTen(0.0);
        for (Laminat lam : new Laminat[]{laminate("Puck", complete, incomplete), laminate("Puck", incomplete, complete)}) {
            CLT_LastPlyFailureResult result = lastPlyFailure(lam);
            assertEquals(1, result.getRf_min().length);
            assertTrue(Double.isNaN(result.getRf_min()[0]));
            assertEquals(ReserveFactor.UNDAMAGED, result.getFailureType()[0].intValue());
        }
        assertFalse(Double.isNaN(lastPlyFailure(laminate("Puck", complete, complete)).getRf_min()[0]));
    }

    private static Laminat laminate(String criterion, DefaultMaterial first, DefaultMaterial second) {
        Laminat lam = new Laminat("1", "Test", false);
        lam.addLayer(new DataLayer("1", "1", first, 0.0, 0.125, Criteria.get(criterion)));
        lam.addLayer(new DataLayer("2", "2", second, 90.0, 0.125, Criteria.get(criterion)));
        return lam;
    }

    private static CLT_LastPlyFailureResult lastPlyFailure(Laminat lam) {
        Loads loads = new Loads();
        loads.setN_x(100.0);
        return CLT_Calculator.determineValuesLastPlyFailure(new CLT_Laminate(lam), loads, new Strains(), new boolean[6], 0.1, 0.003, 1.0, false);
    }
}
