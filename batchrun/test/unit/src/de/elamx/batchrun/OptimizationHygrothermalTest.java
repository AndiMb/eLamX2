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
package de.elamx.batchrun;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Input;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.calculation.CalculationModuleData;
import de.elamx.clt.calculation.services.MRFC_ModuleDataGeneratorImpl;
import de.elamx.clt.optimization.OptimizationInput;
import de.elamx.clt.optimization.Optimizer;
import de.elamx.clt.optimization.sda.SequentialDecisionApproach;
import de.elamx.clt.pressurevessel.PressureVesselInput;
import de.elamx.clt.pressurevessel.TubeQuantity;
import de.elamx.clt.pressurevessel.optimization.TubeReserveFactorImplementation;
import de.elamx.clt.reservefactor.MinimalReserveFactorImplementation;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.Puck;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import java.util.ArrayList;
import java.util.List;
import org.junit.BeforeClass;
import org.junit.Test;
import org.openide.util.lookup.Lookups;

/** Optimierung mit der Festigkeit unter mechanischer Last bei konstantem ΔT als Nebenbedingung. */
public class OptimizationHygrothermalTest {

    @BeforeClass
    public static void startModules() {
        LayerRepository.startModules();
    }

    @Test
    public void optimizerAndCalculationUseTheSwitch() {
        DefaultMaterial material = new DefaultMaterial("m", "M", 141000.0, 9340.0, 0.35, 4500.0, 0.0, false);
        material.setAlphaTNor(30.0e-6);
        material.setRParTen(2080.0);
        material.setRParCom(1250.0);
        material.setRNorTen(60.0);
        material.setRNorCom(140.0);
        material.setRShear(110.0);
        Criterion puck = Lookups.forPath("elamx/failurecriteria").lookup(Puck.class);

        for (int ii = 0; ii < 2; ii++) {
            CLT_Input input = new CLT_Input();
            input.getLoad().setN_x(600.0);
            input.getLoad().setN_y(300.0);
            input.getLoad().setDeltaT(-60.0);
            input.setKeepHygrothermalConstant(ii == 1);
            MinimalReserveFactorImplementation constraint = new MinimalReserveFactorImplementation(input);
            Optimizer optimizer = new SequentialDecisionApproach(new OptimizationInput(new double[]{0.0, 45.0, -45.0, 90.0}, 0.125, material, puck,
                    new ArrayList<>(List.of(constraint)), true));
            optimizer.optimize(false);
            Laminat best = optimizer.getResult().getBestLaminate();
            assertTrue(optimizer.getResult().getMinReserveFactor() >= 1.0);
            assertEquals(constraint.getMinimalReserveFactor(best), optimizer.getResult().getMinReserveFactor(), 1e-9);

            // Die Berechnung zum optimierten Laminat übernimmt den Schalter
            new CLT_Laminate(best);
            assertTrue(new MRFC_ModuleDataGeneratorImpl().generateELamXModuleData(best, constraint));
            assertEquals(ii == 1, best.getLookup().lookup(CalculationModuleData.class).getDataHolder().isKeepHygrothermalConstant());
        }
    }

    /** Unter Außendruck beult das Rohr, lange bevor die Festigkeit erreicht ist. */
    @Test
    public void tubeIsOptimizedWithBuckling() {
        DefaultMaterial material = new DefaultMaterial("m", "M", 141000.0, 9340.0, 0.35, 4500.0, 0.0, false);
        material.setRParTen(2080.0);
        material.setRParCom(1250.0);
        material.setRNorTen(60.0);
        material.setRNorCom(140.0);
        material.setRShear(110.0);
        Criterion puck = Lookups.forPath("elamx/failurecriteria").lookup(Puck.class);
        PressureVesselInput input = new PressureVesselInput();
        input.setRadius(100.0);
        input.setPressure(-0.3);
        PressureVesselInput withoutLength = input.copy();
        input.getTube().set(TubeQuantity.LENGTH, 500.0);
        TubeReserveFactorImplementation tube = new TubeReserveFactorImplementation(input);
        int[] layers = new int[2];
        for (int ii = 0; ii < 2; ii++) {
            MinimalReserveFactorCalculator constraint = ii == 0 ? new de.elamx.clt.pressurevessel.optimization.MinimalReserveFactorImplementation(withoutLength) : tube;
            Optimizer optimizer = new SequentialDecisionApproach(new OptimizationInput(new double[]{0.0, 45.0, -45.0, 90.0}, 0.125, material, puck,
                    new ArrayList<>(List.of(constraint)), true));
            optimizer.optimize(false);
            Laminat best = optimizer.getResult().getBestLaminate();
            layers[ii] = best.getAllLayers().size();
            if (ii == 1) {
                assertTrue(tube.getMinimalReserveFactor(best) >= 1.0);
            }
        }
        assertTrue(layers[0] + " " + layers[1], layers[1] > layers[0]);
    }
}
