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
package de.elamx.clt;

import static de.elamx.clt.TestLaminates.E_NOR;
import static de.elamx.clt.TestLaminates.E_PAR;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.failure.Puck;
import org.junit.Test;

public class LastPlyFailureTest {

    private final DefaultMaterial material = TestLaminates.material();
    private final Loads loads = new Loads();

    /** Kreuzverbund unter Zug: erst Zwischenfaserbruch der Querlagen, dann Faserbruch der Längslagen. */
    @Test
    public void crossPlyFailsTransverseFirst() {
        loads.setN_x(100.0);
        CLT_LastPlyFailureResult result = calc(laminat(0.0, 90.0, 0.0), 1.0e-6, true);
        assertEquals(Integer.valueOf(2), result.getLayerNumber()[0]);
        assertTrue(result.getZfw_fail()[0][1]);
        assertFalse(result.getFb_fail()[0][1]);
        // Danach tragen nur die beiden Längslagen: 2 * 0,5 mm * 2000 MPa / 100 N/mm
        assertEquals(20.0, result.getRf_first_ff(), 0.01);
        assertEquals(20.0, result.getExceedance_factor(), 0.01);
        assertFalse(result.isFf_before_iff());
    }

    @Test
    public void originalLaminateIsNotDegraded() {
        loads.setN_x(100.0);
        calc(laminat(0.0, 90.0, 0.0), 1.0e-6, true);
        assertEquals(E_PAR, material.getEpar(), 0.0);
        assertEquals(E_NOR, material.getEnor(), 0.0);
    }

    @Test
    public void usesOffsetOfTheLaminate() {
        loads.setN_x(100.0);
        loads.setM_x(20.0);
        Laminat laminat = laminat(0.0, 90.0, 45.0, 0.0);
        laminat.setOffset(0.8);
        checkFirstIteration(laminat);
    }

    @Test
    public void usesAdditionalValuesOfTheMaterial() {
        // Die Neigungen und A0 weichen von den Vorgabewerten ab und ändern den Reservefaktor.
        material.putAdditionalValue(Puck.PSPD, 0.1);
        material.putAdditionalValue(Puck.PSPZ, 0.6);
        material.putAdditionalValue(Puck.A0, 0.8);
        loads.setN_x(100.0);
        loads.setN_xy(80.0);
        checkFirstIteration(laminat(0.0, 90.0, 45.0));
    }

    @Test
    public void usesExpansionOfTheMaterial() {
        material.setAlphaTPar(-0.5e-6);
        material.setAlphaTNor(30.0e-6);
        material.setBetaPar(1.0e-4);
        material.setBetaNor(4.0e-3);
        loads.setN_x(50.0);
        loads.setDeltaT(-100.0);
        loads.setDeltaH(0.5);
        checkFirstIteration(laminat(0.0, 90.0, 45.0));
    }

    /** Nach Faserbruch trägt die Lage quer weiter, wenn nur die Längssteifigkeit reduziert wird. */
    @Test
    public void transverseStiffnessRemainsAfterFibreFailure() {
        material.setRNorTen(1.0e6);
        material.setRNorCom(1.0e6);
        material.setRShear(1.0e6);
        loads.setN_x(100.0);
        for (double factor : new double[]{5.0e-3, 6.0e-3, 1.0e-6}) {
            CLT_LastPlyFailureResult result = calc(laminat(0.0, 90.0), factor, false);
            assertTrue(result.getFb_fail()[0][0]);
            assertFalse(result.getZfw_fail()[0][0]);
            double[][] q = result.getLayerResult()[0][0].getClt_layer().getQMatLocal();
            assertEquals("Faktor " + factor, E_PAR * factor, q[0][0], 0.01 * E_PAR * factor);
            assertEquals("Faktor " + factor, E_NOR, q[1][1], 0.01 * E_NOR);
        }
    }

    /** Der Abminderungsfaktor 0 ergab 0/0 und damit NaN; er muss dasselbe liefern wie ein sehr kleiner Faktor. */
    @Test
    public void zeroDegradationFactor() {
        loads.setN_x(100.0);
        for (boolean degradeAll : new boolean[]{true, false}) {
            CLT_LastPlyFailureResult expected = calc(laminat(0.0, 90.0, 45.0, -45.0, 0.0), 1.0e-9, degradeAll);
            CLT_LastPlyFailureResult actual = calc(laminat(0.0, 90.0, 45.0, -45.0, 0.0), 0.0, degradeAll);
            assertArrayEquals(expected.getLayerNumber(), actual.getLayerNumber());
            assertEquals(expected.getExceedance_factor(), actual.getExceedance_factor(), 1.0e-9);
            for (Double rf : actual.getRf_min()) {
                assertTrue("RF = " + rf, rf >= 0.0);
            }
        }
        for (double factor : new double[]{-0.1, 1.1, Double.NaN}) {
            assertThrows(ArithmeticException.class, () -> calc(laminat(0.0, 90.0), factor, true));
        }
    }

    /** Bei gleich ausgelasteten Lagen darf nicht der Rundungsfehler, also die Höhe der Last, die Reihenfolge bestimmen. */
    @Test
    public void orderDoesNotDependOnTheLoadLevel() {
        double[] angles = {0.0, 0.0, -80.81, 135.0, 135.0, -80.81, 0.0, 0.0};
        loads.setN_x(-48.07);
        loads.setN_y(28.21);
        loads.setN_xy(-94.45);
        CLT_LastPlyFailureResult expected = calc(laminat(angles), 0.1, true);
        for (int i = 1; i < 50; i++) {
            double scale = Math.pow(1.37, i - 25);
            loads.setN_x(-48.07 * scale);
            loads.setN_y(28.21 * scale);
            loads.setN_xy(-94.45 * scale);
            CLT_LastPlyFailureResult actual = calc(laminat(angles), 0.1, true);
            assertArrayEquals("Lastfaktor " + scale, expected.getLayerNumber(), actual.getLayerNumber());
            for (int k = 0; k < expected.getRf_min().length; k++) {
                assertEquals(expected.getRf_min()[k], actual.getRf_min()[k] * scale, 1.0e-6 * expected.getRf_min()[k]);
            }
        }
    }

    // Hilfen
    private Laminat laminat(double... angles) {
        return TestLaminates.laminat(material, angles);
    }

    private CLT_LastPlyFailureResult calc(Laminat laminat, double factor, boolean degradeAll) {
        return CLT_Calculator.determineValuesLastPlyFailure(new CLT_Laminate(laminat), loads, new Strains(), new boolean[6],
                factor, 0.003, 1.0, degradeAll);
    }

    /** Vor dem ersten Versagen muss dasselbe herauskommen wie in der Laminatrechnung. */
    private void checkFirstIteration(Laminat laminat) {
        CLT_LayerResult[] actual = calc(laminat, 1.0e-6, true).getLayerResult()[0];

        CLT_Laminate cltLaminate = new CLT_Laminate(laminat);
        Strains strains = new Strains();
        CLT_Calculator.determineValues(cltLaminate, loads, strains, new boolean[6]);
        CLT_LayerResult[] expected = CLT_Calculator.getLayerResults(cltLaminate, loads, strains);

        assertEquals(expected.length, actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertArrayEquals(expected[i].getSss_upper().getStress(), actual[i].getSss_upper().getStress(), 1e-8);
            assertArrayEquals(expected[i].getSss_lower().getStress(), actual[i].getSss_lower().getStress(), 1e-8);
            assertEquals(expected[i].getRr_upper().getMinimalReserveFactor(), actual[i].getRr_upper().getMinimalReserveFactor(), 1e-8);
            assertEquals(expected[i].getRr_lower().getMinimalReserveFactor(), actual[i].getRr_lower().getMinimalReserveFactor(), 1e-8);
        }
    }
}
