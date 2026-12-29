/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.clt.optimization.additionaloptimizers.branchandbound;

import de.elamx.clt.optimization.OptimizationInput;
import de.elamx.clt.optimization.Optimizer;
import de.elamx.clt.optimization.additionaloptimizers.DummyBundle;
import de.elamx.clt.optimization.sda.SequentialDecisionApproach;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import java.util.ArrayList;
import java.util.UUID;
import java.util.concurrent.CancellationException;
import org.openide.util.NbBundle;
import org.openide.util.lookup.ServiceProvider;

/**
 *
 * @author Andreas Hauffe
 */
@ServiceProvider(service = Optimizer.class)
public class BranchAndBoundOptimizer extends Optimizer{

    private Laminat bestLam;
    private double bestReserveFactor;
    private int numberOfCheckedLaminates;
    
    /** Sicherheit gegen Rundung: Gleich gute Laminate werden nie ausgelassen. */
    private static final double BOUND_TOLERANCE = 1.0E-6;
    /** So gut ist das gesuchte Laminat der aktuellen Lagenzahl mindestens. */
    private double requiredReserveFactor;

    public BranchAndBoundOptimizer() {
        this(null);
    }

    public BranchAndBoundOptimizer(OptimizationInput input) {
        super(NbBundle.getMessage(DummyBundle.class, "BranchAndBoundOptimizer.name"), input);
    }

    @Override
    public Laminat internalOptimize() {
        ArrayList<MinimalReserveFactorCalculator> calculators = input.getCalculators();

        DataLayer baseLayer = new DataLayer("", NbBundle.getMessage(DummyBundle.class, "Optimized_Layer") + " " + atomicLayerCounter.incrementAndGet(), input.getMaterial(), 0.0, input.getThickness(), input.getCriterion());

        Laminat laminat = new Laminat(UUID.randomUUID().toString(), NbBundle.getMessage(DummyBundle.class, "Optimized_Laminate") + " " + atomicLaminateCounter.incrementAndGet(), false);

        boolean isSymmetricLaminateNeeded = false;

        for (MinimalReserveFactorCalculator calcs : calculators) {
            isSymmetricLaminateNeeded = calcs.isSymmetricLaminateNeeded();
            if (isSymmetricLaminateNeeded) {
                break;
            }
        }

        laminat.setSymmetric(isSymmetricLaminateNeeded || input.isSymmetricLaminat());

        result.setBestLaminate(laminat.getCopyWithoutListener(false));
        result.setMinReserveFactor(-Double.MAX_VALUE);
        result.setNumberOfCheckedLaminates(0);
        result.setNumberOfContraintEvaluations(0);

        // Der Sequential Decision Approach liefert schnell eine zulässige 
        // Lagenzahl. Findet er keine, würde auch diese Suche nie enden.
        SequentialDecisionApproach sda = new SequentialDecisionApproach(input);
        sda.internalOptimize();
        atomicLaminateCounter.decrementAndGet();

        numberOfCheckedLaminates = sda.getResult().getNumberOfCheckedLaminates();
        numberOfEvaluations.set(sda.getResult().getNumberOfContraintEvaluations());
        
        bestLam = laminat;
        bestReserveFactor = -Double.MAX_VALUE;
        for (int numberOfLayers = 1; bestReserveFactor < 1.0; numberOfLayers++) {
            // Unter 1 ist ein Laminat unzulässig. Bei der Lagenzahl des Sequential
            // Decision Approach ist dessen Laminat schon bekannt.
            requiredReserveFactor = numberOfLayers == sda.getResult().getBestLaminate().getLayers().size() ? sda.getResult().getMinReserveFactor() : 1.0;
            search(laminat, new double[numberOfLayers], 0, baseLayer);
            updateResult();
        }

        result.setFinished(true);
        
        return bestLam;
    }
    
    /**
     * Tiefensuche über alle Laminate einer Lagenzahl. Gespeichert wird nur der
     * aktuelle Pfad; mit allen Laminaten einer Stufe wächst der Speicher wie
     * Winkelanzahl^Lagenzahl. Zweige, in denen nach der Schranke der 
     * Nebenbedingungen kein besseres Laminat liegen kann, entfallen.
     */
    private void search(Laminat empty, double[] path, int position, DataLayer baseLayer){
        if (position == path.length) {
            Laminat lam = empty.getCopyWithoutListener(false);
            for (double angle : path) {
                lam.addLayer(baseLayer.getCopyWithoutListeners(angle));
            }
            
            double minResFac = getMinimalReserveFactor(lam, bestReserveFactor);
            numberOfCheckedLaminates++;
            
            if (minResFac > bestReserveFactor) {
                bestReserveFactor = minResFac;
                bestLam           = lam;
            }
            if (numberOfCheckedLaminates % 100 == 0){
                updateResult();
            }
            return;
        }
        if (position > 0 && !canImprove(empty, path, position, baseLayer)) {
            return;
        }
        for (double angle : input.getAngles()) {
            path[position] = angle;
            search(empty, path, position + 1, baseLayer);
        }
    }
    
    private boolean canImprove(Laminat empty, double[] path, int position, DataLayer baseLayer){
        Laminat begin = empty.getCopyWithoutListener(false);
        for (int ii = 0; ii < position; ii++) {
            begin.addLayer(baseLayer.getCopyWithoutListeners(path[ii]));
        }
        double required = Math.max(requiredReserveFactor, bestReserveFactor);
        for (MinimalReserveFactorCalculator calcs : input.getCalculators()) {
            if (Thread.currentThread().isInterrupted()){
                throw new CancellationException();
            }
            double bound = calcs.getReserveFactorBound(begin, path.length - position, input.getAngles());
            if (bound * (1.0 + BOUND_TOLERANCE) < required) {
                return false;
            }
        }
        return true;
    }
    
    private void updateResult(){
        result.setBestLaminate(bestLam.getCopyWithoutListener(false));
        result.setMinReserveFactor(bestReserveFactor);
        result.setNumberOfCheckedLaminates(numberOfCheckedLaminates);
        result.setNumberOfContraintEvaluations(numberOfEvaluations.get());
    }

    @Override
    public Optimizer getInstance(OptimizationInput input) {
        return new BranchAndBoundOptimizer(input);
    }

    @Override
    public boolean onlySymmetricLaminates() {
        return false;
    }
    
}
