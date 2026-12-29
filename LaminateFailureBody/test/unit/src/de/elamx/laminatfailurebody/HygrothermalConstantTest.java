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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Input;
import de.elamx.clt.CLT_LaminateResult;
import de.elamx.clt.CLT_LastPlyFailureResult;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.Loads;
import de.elamx.clt.Strains;
import de.elamx.clt.reservefactor.MinimalReserveFactorImplementation;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.Arrays;
import org.junit.Test;

/** Reservefaktor der mechanischen Last bei konstantem ΔT und ΔH, an ganzen Laminaten. */
public class HygrothermalConstantTest {

    private static final double[] CROSS_PLY = {0.0, 90.0, 0.0};

    private final DefaultMaterial material = Criteria.cfrp();
    private final CLT_Input input = new CLT_Input();

    public HygrothermalConstantTest() {
        material.setAlphaTPar(0.0);
        material.setAlphaTNor(30.0e-6);
        material.setBetaPar(1.0e-4);
        material.setBetaNor(4.0e-3);
    }

    private CLT_Laminate laminate(String criterion, double... angles) {
        return new CLT_Laminate(laminat(criterion, angles));
    }

    private Laminat laminat(String criterion, double... angles) {
        Laminat laminat = new Laminat("l", "l", false);
        for (double angle : angles) {
            laminat.addLayer(new DataLayer("" + laminat.getNumberofLayers(), "", material, angle, 0.5, Criteria.get(criterion)));
        }
        return laminat;
    }

    /** Lagenergebnisse, wobei die vorgegebenen Größen mit factor vervielfacht sind */
    private CLT_LayerResult[] calc(CLT_Laminate laminate, double factor, boolean constant) {
        CLT_LaminateResult result = CLT_Calculator.calculate(laminate, loads(factor, input.getLoad().getDeltaT(), input.getLoad().getDeltaH()), strains(factor), input.isUseStrains());
        return CLT_Calculator.getLayerResults(laminate, result.getLoads(), result.getStrains(), input.isUseStrains(), constant);
    }

    private Loads loads(double factor, double deltaT, double deltaH) {
        Loads loads = new Loads();
        loads.setN_x(factor * input.getLoad().getN_x());
        loads.setN_xy(factor * input.getLoad().getN_xy());
        loads.setM_x(factor * input.getLoad().getM_x());
        loads.setDeltaT(deltaT);
        loads.setDeltaH(deltaH);
        return loads;
    }

    private Strains strains(double factor) {
        Strains strains = new Strains();
        strains.setEpsilon_x(factor * input.getStrains().getEpsilon_x());
        strains.setKappa_y(factor * input.getStrains().getKappa_y());
        return strains;
    }

    private static double min(CLT_LayerResult[] results) {
        double min = Double.POSITIVE_INFINITY;
        for (CLT_LayerResult result : results) {
            min = Math.min(min, Math.min(result.getRr_lower().getMinimalReserveFactor(), result.getRr_upper().getMinimalReserveFactor()));
        }
        return min;
    }

    /** Querspannung der 90°-Lage: Abkühlung erzeugt Zug, er schadet bei Zug und hilft bei Druck in x-Richtung. */
    @Test
    public void residualStressHelpsOrHarms() {
        CLT_Laminate laminate = laminate("MaxStress", CROSS_PLY);
        input.getLoad().setDeltaT(-50.0);
        double residual = calc(laminate, 1.0, false)[1].getSss_upper().getStress()[1];
        assertTrue(residual > 10.0 && residual < 60.0);
        for (double n : new double[]{100.0, -100.0}) {
            input.getLoad().setN_x(n);
            double mechanical = calc(laminate, 1.0, false)[1].getSss_upper().getStress()[1] - residual;
            double strength = n > 0.0 ? 60.0 : 140.0;
            double expected = (strength - Math.signum(n) * residual) / Math.abs(mechanical);

            ReserveFactor rf = calc(laminate, 1.0, true)[1].getRr_upper();
            assertEquals(expected, rf.getMinimalReserveFactor(), 1e-9 * expected);
            assertEquals(ReserveFactor.MATRIX_FAILURE, rf.getFailureType());
            // Bisher wuchs die Eigenspannung mit
            double old = calc(laminate, 1.0, false)[1].getRr_upper().getMinimalReserveFactor();
            assertTrue(n > 0.0 ? expected > old : Math.abs(expected - old) > 0.1);
        }
    }

    @Test
    public void limitIsReachedForAllCriteria() {
        input.getLoad().setN_x(80.0);
        input.getLoad().setN_xy(30.0);
        input.getLoad().setM_x(15.0);
        input.getLoad().setDeltaT(-15.0);
        input.getLoad().setDeltaH(0.02);
        for (boolean useStrain : new boolean[]{false, true}) {
            input.setUseStrains(new boolean[]{useStrain, false, false, false, useStrain, false});
            input.getStrains().setEpsilon_x(0.001);
            input.getStrains().setKappa_y(0.0002);
            for (String name : Criteria.names()) {
                CLT_Laminate laminate = laminate(name, 0.0, 45.0, 90.0, -45.0, 10.0);
                CLT_LayerResult[] results = calc(laminate, 1.0, true);
                double factor = min(results);
                assertTrue(name + factor, factor > 0.0 && factor < Double.POSITIVE_INFINITY);
                assertEquals(name, 1.0, min(calc(laminate, factor, false)), 1e-6);
                for (CLT_LayerResult result : calc(laminate, factor * 1.01, true)) {
                    double rf = Math.min(result.getRr_lower().getMinimalReserveFactor(), result.getRr_upper().getMinimalReserveFactor());
                    assertEquals(name, rf < 1.0, result.isFailed());
                }
                assertEquals(name, 1.0 / 1.01, min(calc(laminate, factor * 1.01, true)), 1e-9);
            }
        }
    }

    @Test
    public void sameNumbersWhenOffOrWithoutTemperatureAndMoisture() {
        input.getLoad().setN_x(80.0);
        input.getLoad().setM_x(15.0);
        for (String name : Criteria.names()) {
            CLT_Laminate laminate = laminate(name, 0.0, 45.0, 90.0);
            for (double deltaT : new double[]{0.0, -40.0}) {
                input.getLoad().setDeltaT(deltaT);
                CLT_LaminateResult result = CLT_Calculator.calculate(laminate, input.getLoad(), input.getStrains(), input.isUseStrains());
                CLT_LayerResult[] expected = CLT_Calculator.getLayerResults(laminate, result.getLoads(), result.getStrains());
                CLT_LayerResult[] actual = calc(laminate, 1.0, deltaT == 0.0);
                for (int ii = 0; ii < expected.length; ii++) {
                    assertEquals(name, expected[ii].getRr_lower().getMinimalReserveFactor(), actual[ii].getRr_lower().getMinimalReserveFactor(), 0.0);
                    assertEquals(name, expected[ii].getRr_upper().getMinimalReserveFactor(), actual[ii].getRr_upper().getMinimalReserveFactor(), 0.0);
                    assertEquals(name, expected[ii].isFailed(), actual[ii].isFailed());
                }
            }
        }
    }

    @Test
    public void zeroAndInfinity() {
        CLT_Laminate laminate = laminate("MaxStress", CROSS_PLY);
        input.getLoad().setDeltaT(-50.0);
        assertEquals(Double.POSITIVE_INFINITY, min(calc(laminate, 1.0, true)), 0.0);
        input.getLoad().setN_x(10.0);
        input.getLoad().setDeltaT(-500.0);
        CLT_LayerResult result = calc(laminate, 1.0, true)[1];
        assertEquals(0.0, result.getRr_upper().getMinimalReserveFactor(), 0.0);
        assertTrue(result.isFailed());
    }

    @Test
    public void optimizationConstraintUsesTheSwitch() {
        input.getLoad().setN_x(80.0);
        input.getLoad().setDeltaT(-30.0);
        Laminat laminat = laminat("Puck", CROSS_PLY);
        CLT_Laminate laminate = new CLT_Laminate(laminat);
        for (boolean constant : new boolean[]{false, true}) {
            input.setKeepHygrothermalConstant(constant);
            MinimalReserveFactorImplementation constraint = new MinimalReserveFactorImplementation(input);
            assertEquals(min(calc(laminate, 1.0, constant)), constraint.getMinimalReserveFactor(laminat), 0.0);
            assertEquals(min(calc(laminate, 1.0, constant)), constraint.getCopy().getMinimalReserveFactor(laminat), 0.0);
            assertEquals(constant, constraint.getHtmlString().matches(".*&Delta;c (constant|konstant)"));
        }
        assertTrue(Math.abs(min(calc(laminate, 1.0, true)) - min(calc(laminate, 1.0, false))) > 0.1);
    }

    private CLT_LastPlyFailureResult lastPlyFailure(double deltaT, boolean constant) {
        return CLT_Calculator.determineValuesLastPlyFailure(laminate("MaxStress", CROSS_PLY), loads(1.0, deltaT, 0.0), new Strains(), new boolean[6],
                1e-6, 0.003, 1.0, true, constant);
    }

    /** Laminat vor dem Schritt step, unabhängig nachgebaut aus den bis dahin versagten Lagen */
    private CLT_Laminate degraded(CLT_LastPlyFailureResult result, int step) {
        Laminat laminat = new Laminat("d", "d", false);
        for (int ii = 0; ii < CROSS_PLY.length; ii++) {
            DefaultMaterial m = Criteria.cfrp();
            m.setAlphaTPar(material.getAlphaTPar());
            m.setAlphaTNor(material.getAlphaTNor());
            boolean matrix = false;
            boolean fibre = false;
            for (int jj = 0; jj < step; jj++) {
                boolean newFibre = result.getFb_fail()[jj][ii] && !fibre;
                boolean newMatrix = result.getZfw_fail()[jj][ii] && !matrix;
                if (newFibre) {
                    m.setEpar(1e-6 * m.getEpar());
                }
                if (newFibre || newMatrix) {
                    m.setEnor(1e-6 * m.getEnor());
                    m.setG(1e-6 * m.getG());
                }
                fibre |= newFibre;
                matrix |= newMatrix;
            }
            laminat.addLayer(new DataLayer("" + ii, "", m, CROSS_PLY[ii], 0.5, Criteria.get("MaxStress")));
        }
        return new CLT_Laminate(laminat);
    }

    /** Unter der λ-fachen Last hat das jeweils degradierte Laminat in der bisherigen Rechnung den Reservefaktor 1. */
    @Test
    public void lastPlyFailureInEveryStep() {
        input.getLoad().setN_x(100.0);
        input.getLoad().setDeltaT(-40.0);
        CLT_LastPlyFailureResult result = lastPlyFailure(-40.0, true);
        assertTrue(result.getRf_min().length >= 3);
        assertFalse(result.isFf_before_iff());
        for (int ii = 0; ii < result.getRf_min().length; ii++) {
            double factor = result.getRf_min()[ii];
            if (factor < Double.POSITIVE_INFINITY) {
                assertEquals("Schritt " + ii, 1.0, min(calc(degraded(result, ii), factor, false)), 1e-8);
            }
        }

        // Dehnungsgrenze: die größte Faserdehnung erreicht bei λ gerade 0,3 %
        double max = 0.0;
        for (CLT_LayerResult layer : calc(degraded(result, result.getIter_first_epsilon()), result.getRf_first_epsilon(), false)) {
            max = Math.max(max, Math.max(Math.abs(layer.getSss_lower().getStrain()[0]), Math.abs(layer.getSss_upper().getStrain()[0])));
        }
        assertEquals(0.003, max, 1e-12);
    }

    @Test
    public void lastPlyFailureWithoutTemperatureOrFromTemperatureAlone() {
        input.getLoad().setN_x(100.0);
        CLT_LastPlyFailureResult off = lastPlyFailure(0.0, false);
        CLT_LastPlyFailureResult on = lastPlyFailure(0.0, true);
        assertEquals(Arrays.asList(off.getRf_min()), Arrays.asList(on.getRf_min()));
        assertEquals(off.getRf_first_epsilon(), on.getRf_first_epsilon());

        // Die Querlage reißt schon beim Abkühlen, die Längslagen tragen danach weiter
        CLT_LastPlyFailureResult cold = lastPlyFailure(-500.0, true);
        assertEquals(0.0, cold.getRf_first_iff(), 0.0);
        assertEquals(2080.0 * 2 * 0.5 / 100.0, cold.getRf_first_ff(), 0.01);
        assertEquals(cold.getRf_first_ff(), cold.getExceedance_factor());
    }
}
