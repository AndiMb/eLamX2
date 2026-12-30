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
package de.elamx.clt.optimizationui;

import de.elamx.clt.optimization.OptimizationInput;
import de.elamx.clt.optimization.OptimizationResult;
import de.elamx.clt.optimization.Optimizer;
import de.elamx.core.LaminatStringGenerator;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.LayerMaterial;
import de.elamx.laminate.MaterialSnapshot;
import de.elamx.laminate.optimization.MRFC_ModuleDataGenerator;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import java.util.Collection;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import org.openide.util.Lookup;

/**
 * Ein Optimierungslauf mit Kopien aller Eingaben; spätere Änderungen am
 * Werkstoff oder an den Randbedingungen erreichen ihn nicht.
 *
 * @author Andreas Hauffe
 */
final class OptimizationRun implements Callable<Laminat> {

    /** Zwischenstand, im Rechenthread aus dem Ergebnis gelesen. */
    static final class Progress {

        final int constraintEvaluations;
        final int numberOfLayers;
        final double minReserveFactor;
        final String laminate;

        private Progress(OptimizationResult result) {
            constraintEvaluations = result.getNumberOfContraintEvaluations();
            numberOfLayers = result.getBestLaminate().getNumberofLayers();
            minReserveFactor = result.getMinReserveFactor();
            laminate = LaminatStringGenerator.getLaminatAsHTMLString(result.getBestLaminate());
        }
    }

    private final LayerMaterial material;
    private final OptimizationInput input;
    private final Optimizer optimizer;

    /** @param progress erhält die Zwischenstände im Rechenthread */
    OptimizationRun(OptimizationModuleData data, Consumer<Progress> progress) {
        material = data.getOptimizationInput().getMaterial();
        input = data.getOptimizationInput().copy();
        input.setMaterial(MaterialSnapshot.of(material));
        optimizer = data.getOptimizer().getInstance(input);
        optimizer.getResult().addPropertyChangeListener(evt -> {
            // Am Anfang steht noch der Startwert der Suche
            if (optimizer.getResult().getBestLaminate() != null && optimizer.getResult().getMinReserveFactor() > -Double.MAX_VALUE) {
                progress.accept(new Progress(optimizer.getResult()));
            }
        });
    }

    @Override
    public Laminat call() {
        optimizer.optimize(false);
        return optimizer.getResult().getBestLaminate();
    }

    /** @return das gefundene Laminat mit dem Werkstoff des Projekts und den Berechnungen zu den Randbedingungen */
    Laminat createLaminate(Laminat best, String name) {
        Laminat laminat = best.getCopy(false);
        laminat.setName(name);
        for (DataLayer layer : laminat.getOriginalLayers()) {
            layer.setMaterial(material);
        }

        Collection<? extends MRFC_ModuleDataGenerator> dataGens = Lookup.getDefault().lookupAll(MRFC_ModuleDataGenerator.class);
        for (MinimalReserveFactorCalculator calcs : input.getCalculators()) {
            for (MRFC_ModuleDataGenerator gen : dataGens) {
                if (gen.generateELamXModuleData(laminat, calcs)) {
                    break;
                }
            }
        }
        return laminat;
    }
}
