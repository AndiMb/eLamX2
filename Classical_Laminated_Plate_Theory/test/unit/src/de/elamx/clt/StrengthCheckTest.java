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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;
import org.junit.Before;
import org.junit.Test;

/** Zweites Versagenskriterium, Lastniveau und Schichtmitte. */
public class StrengthCheckTest {

    private static final double[] ANGLES = {0.0, 45.0, -45.0, 90.0};

    /** Fasern, davon getrennt quer und Schub */
    private final Criterion first = criterion(stress -> Math.max(Math.abs(stress[0]) / (stress[0] > 0.0 ? 2132.0 : 1450.0),
            Math.hypot(stress[1] / (stress[1] > 0.0 ? 57.0 : 210.0), stress[2] / 93.0)));
    /** Tsai-Wu ohne gemischtes Glied, nach der Anstrengung aufgelöst */
    private final Criterion second = criterion(stress -> {
        double linear = stress[0] * (1.0 / 2132.0 - 1.0 / 1450.0) + stress[1] * (1.0 / 57.0 - 1.0 / 210.0);
        double square = stress[0] * stress[0] / 2132.0 / 1450.0 + stress[1] * stress[1] / 57.0 / 210.0 + stress[2] * stress[2] / 93.0 / 93.0;
        return 0.5 * (linear + Math.sqrt(linear * linear + 4.0 * square));
    });
    private Laminat laminate;
    private CLT_Laminate clt;
    private Loads loads;

    @Before
    public void setUp() {
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "T300", 141000.0, 9340.0, 0.35, 4500.0, 0.0, false);
        material.setRParTen(2132.0);
        material.setRParCom(1450.0);
        material.setRNorTen(57.0);
        material.setRNorCom(210.0);
        material.setRShear(93.0);
        material.setAlphaTNor(3.0e-5);
        laminate = new Laminat(UUID.randomUUID().toString(), "L", false);
        for (double angle : ANGLES) {
            laminate.addLayer(new DataLayer(UUID.randomUUID().toString(), "", material, angle, 0.25, first));
        }
        clt = new CLT_Laminate(laminate);
        loads = new Loads();
        loads.setN_x(120.0);
        loads.setM_y(8.0);
    }

    private static Criterion criterion(ToDoubleFunction<double[]> exposure) {
        return new Criterion(TestLaminates.criterionFile()) {
            @Override
            public ReserveFactor getReserveFactor(Material material, Layer layer, StressStrainState state) {
                return new ReserveFactor("Failure", 1.0 / exposure.applyAsDouble(state.getStress()));
            }
        };
    }

    private CLT_LayerResult[] calc(boolean keepConstant) {
        Strains strains = new Strains();
        CLT_Calculator.determineValues(clt, loads, strains, new boolean[6]);
        return CLT_Calculator.getLayerResults(clt, loads, strains, new boolean[6], keepConstant, true);
    }

    private void all(Consumer<DataLayer> change) {
        laminate.getLayers().forEach(layer -> change.accept((DataLayer) layer));
    }

    private static double value(CLT_LayerResult result, StrengthCheck.Position position) {
        return position.getReserveFactor(result).getMinimalReserveFactor();
    }

    /** Gleiches Kriterium zweimal bei voller Last: bitgleich und das erste maßgebend. */
    @Test
    public void sameCriterionTwice() {
        CLT_LayerResult[] before = calc(false);
        all(layer -> layer.setSecondCriterion(first));
        CLT_LayerResult[] after = calc(false);
        for (int i = 0; i < before.length; i++) {
            for (StrengthCheck.Position position : StrengthCheck.Position.values()) {
                assertEquals(value(before[i], position), value(after[i], position), 0.0);
                assertEquals(1, position.getReserveFactor(after[i]).getCriterionNumber());
            }
        }
    }

    @Test
    public void levelDividesReserveFactor() {
        CLT_LayerResult[] full = calc(false);
        all(layer -> layer.setSecondCriterion(second));
        CLT_LayerResult[] both = calc(false);
        all(layer -> {
            layer.setCriterion(second);
            layer.setSecondCriterion(null);
        });
        CLT_LayerResult[] other = calc(false);
        all(layer -> {
            layer.setCriterion(first);
            layer.setSecondCriterion(second);
            layer.setCriterionLevel(0.6);
            layer.setSecondCriterionLevel(2.0 / 3.0);
        });
        CLT_LayerResult[] reduced = calc(false);
        for (int i = 0; i < full.length; i++) {
            for (StrengthCheck.Position position : StrengthCheck.Position.values()) {
                double a = value(full[i], position);
                double b = value(other[i], position);
                assertEquals(Math.min(a, b), value(both[i], position), 0.0);
                assertEquals(Math.min(a / 0.6, b * 1.5), value(reduced[i], position), 1.0e-12);
                boolean secondGoverns = b * 1.5 < a / 0.6;
                assertSame(secondGoverns ? second : first, position.getReserveFactor(reduced[i]).getCriterion());
                assertEquals(secondGoverns ? 2.0 / 3.0 : 0.6, position.getReserveFactor(reduced[i]).getLevel(), 0.0);
            }
        }
    }

    /** Bei konstanter Temperatur gegen Bisektion auf dem Kriterium, nicht gegen RF/j. */
    @Test
    public void constantPartAgainstBisection() {
        all(layer -> layer.setCriterion(second));
        all(layer -> layer.setCriterionLevel(2.0 / 3.0));
        loads.setDeltaT(-60.0);
        CLT_LayerResult[] results = calc(true);
        Strains mechanical = new Strains();
        Loads force = new Loads();
        force.setN_x(loads.getN_x());
        force.setM_y(loads.getM_y());
        CLT_Calculator.determineValues(clt, force, mechanical, new boolean[6]);
        Strains thermal = new Strains();
        Loads temperature = new Loads();
        temperature.setDeltaT(loads.getDeltaT());
        CLT_Calculator.determineValues(clt, temperature, thermal, new boolean[6]);
        for (CLT_LayerResult result : results) {
            CLT_Layer layer = result.getClt_layer();
            StressStrainState variable = layer.getStressState(mechanical.getEpsilonKappaAsVector(), 0.0, 0.0, CLT_Layer.POSITION_UPPER, false)[0];
            StressStrainState constant = layer.getStressState(thermal.getEpsilonKappaAsVector(), loads.getDeltaT(), 0.0, CLT_Layer.POSITION_UPPER, false)[0];
            double lower = 0.0;
            double upper = 1000.0;
            for (int i = 0; i < 100; i++) {
                double factor = 0.5 * (lower + upper);
                double[] stress = new double[3];
                double[] strain = new double[3];
                for (int k = 0; k < 3; k++) {
                    stress[k] = constant.getStress()[k] + factor * 2.0 / 3.0 * variable.getStress()[k];
                    strain[k] = constant.getStrain()[k] + factor * 2.0 / 3.0 * variable.getStrain()[k];
                }
                if (second.getReserveFactor(layer.getLayer().getMaterial(), layer.getLayer(), new StressStrainState(stress, strain)).getMinimalReserveFactor() > 1.0) {
                    lower = factor;
                } else {
                    upper = factor;
                }
            }
            assertEquals(lower, result.getRr_upper().getMinimalReserveFactor(), 1.0e-6 * lower);
        }
    }

    @Test
    public void residualStressesFail() {
        loads.setDeltaT(-2000.0);
        StrengthCheck strength = StrengthCheck.of(calc(true));
        assertEquals(0.0, strength.critical().getValue(), 0.0);
        assertEquals(1, strength.getNotes(true).size());
        loads.setDeltaT(-20.0);
        assertTrue(StrengthCheck.of(calc(true)).getNotes(true).isEmpty());
    }

    /** Die Mitte liegt zwischen den Rändern und macht den kleinsten Reservefaktor nicht größer. */
    @Test
    public void middle() {
        CLT_LayerResult[] results = calc(false);
        double min = Double.POSITIVE_INFINITY;
        for (CLT_LayerResult result : results) {
            double edges = Math.min(value(result, StrengthCheck.Position.TOP), value(result, StrengthCheck.Position.BOTTOM));
            assertTrue(value(result, StrengthCheck.Position.MIDDLE) >= edges);
            min = Math.min(min, edges);
            for (int k = 0; k < 3; k++) {
                assertEquals(0.5 * (result.getSss_upper().getStress()[k] + result.getSss_lower().getStress()[k]), result.getSss_middle().getStress()[k], 1.0e-9);
            }
        }
        assertEquals(min, StrengthCheck.of(results).critical().getValue(), 0.0);
        assertFalse(CLT_Calculator.getLayerResults(clt, loads, new Strains())[0].hasMiddle());
    }

    /** Ein nicht führbarer Nachweis des zweiten Kriteriums darf nicht hinter dem ersten verschwinden. */
    @Test
    public void unknownSecondCriterion() {
        ((DataLayer) laminate.getLayers().get(2)).setSecondCriterion(criterion(stress -> Double.NaN));
        StrengthCheck strength = StrengthCheck.of(calc(false));
        assertTrue(Double.isNaN(strength.critical().getValue()));
        assertEquals(3, strength.critical().result().getLayer().getNumber());
    }

    @Test
    public void invalidLevel() {
        DataLayer layer = (DataLayer) laminate.getLayers().get(0);
        for (double level : new double[]{0.0, -1.0, 10.1, Double.NaN}) {
            assertThrows(IllegalArgumentException.class, () -> layer.setCriterionLevel(level));
            assertThrows(IllegalArgumentException.class, () -> layer.setSecondCriterionLevel(level));
        }
        layer.setCriterionLevel(10.0);
        assertEquals(10.0, layer.getCriterionLevel(), 0.0);
    }
}
