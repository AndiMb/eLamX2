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
package de.elamx.clt.optimization;

import de.elamx.core.GlobalProperties;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.laminate.optimization.MRFC_ModuleDataGenerator;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Supplier;
import org.openide.util.Lookup;
import org.openide.util.NbBundle;

/**
 *
 * @author Andreas Hauffe
 */
public abstract class Optimizer{
    
    protected final OptimizationInput input;
    protected final OptimizationResult result;
    /** Bisher berechnete Nebenbedingungen, auch in den Hilfsthreads */
    protected final AtomicInteger numberOfEvaluations = new AtomicInteger(0);
    /** So viele Laminate bewertet eine {@link ParallelEvaluation} gleichzeitig. */
    protected int numberOfThreads = Runtime.getRuntime().availableProcessors();
    protected static final AtomicInteger atomicLaminateCounter = new AtomicInteger(0);
    protected final AtomicInteger atomicLayerCounter = new AtomicInteger(0);
    
    private final String name;

    public Optimizer(String name, OptimizationInput input) {
        this.input  = input;
        this.result = new OptimizationResult();
        this.name   = name;
    }
    
    /**
     * Sucht das Laminat. Läuft im aufrufenden Thread.
     * 
     * @return das beste Laminat
     * @throws CancellationException nach {@link Thread#interrupt()}
     * @throws IllegalStateException wenn auch viele Lagen die 
     * Nebenbedingungen nicht erfüllen. Die Meldung ist übersetzt und für den
     * Nutzer bestimmt.
     */
    public abstract Laminat internalOptimize();
    
    /**
     * Kleinster Reservefaktor des Laminats über alle Nebenbedingungen.
     * 
     * @param laminat zu bewertendes Laminat
     * @return Reservefaktor; 0, wenn er nicht definiert ist
     * @throws CancellationException wenn die Rechnung abgebrochen wurde
     */
    protected final double getMinimalReserveFactor(Laminat laminat){
        return getMinimalReserveFactor(laminat, Double.NEGATIVE_INFINITY);
    }
    
    /**
     * Wie {@link #getMinimalReserveFactor(Laminat)}, hört aber auf, sobald das
     * Laminat nicht mehr besser als ein bekanntes sein kann.
     * 
     * @param laminat zu bewertendes Laminat
     * @param bestReserveFactor Reservefaktor des bisher besten Laminats
     * @return Reservefaktor; ist er nicht größer als der bisher beste, 
     * können Nebenbedingungen ausgelassen worden sein
     */
    protected final double getMinimalReserveFactor(Laminat laminat, double bestReserveFactor){
        double minResFac = Double.MAX_VALUE;
        for (MinimalReserveFactorCalculator calcs : input.getCalculators()) {
            if (Thread.currentThread().isInterrupted()){
                throw new CancellationException();
            }
            minResFac = Math.min(minResFac, calcs.getMinimalReserveFactor(laminat));
            numberOfEvaluations.incrementAndGet();
            if (minResFac <= bestReserveFactor) {
                break;
            }
        }
        return Double.isNaN(minResFac) ? 0.0 : minResFac;
    }
    
    /**
     * Bewertet mehrere Laminate gleichzeitig. {@link #close} wartet, bis alle
     * Hilfsthreads beendet sind.
     */
    protected final class ParallelEvaluation implements AutoCloseable{
        
        private final ExecutorService executor = Executors.newFixedThreadPool(numberOfThreads, task -> {
            Thread thread = new Thread(task, "eLamX optimization");
            thread.setDaemon(true);
            return thread;
        });
        
        public ParallelEvaluation(){}
        
        /**
         * Wie {@link #getMinimalReserveFactor(Laminat)} für jedes Laminat. Wirft
         * eine Rechnung eine Ausnahme, kommt die des ersten betroffenen 
         * Laminats beim Aufrufer an.
         * 
         * @param laminates erzeugen die Laminate, laufen in den Hilfsthreads
         * @return Reservefaktoren in der Reihenfolge der Laminate
         * @throws CancellationException wenn die Rechnung abgebrochen wurde
         */
        public double[] getMinimalReserveFactors(List<? extends Supplier<Laminat>> laminates){
            List<Future<Double>> results = new ArrayList<>(laminates.size());
            for (Supplier<Laminat> laminat : laminates) {
                results.add(executor.submit(() -> getMinimalReserveFactor(laminat.get())));
            }
            double[] reserveFactors = new double[results.size()];
            try {
                for (int ii = 0; ii < reserveFactors.length; ii++) {
                    reserveFactors[ii] = results.get(ii).get();
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            } catch (ExecutionException ex) {
                if (ex.getCause() instanceof RuntimeException) {
                    throw (RuntimeException) ex.getCause();
                }
                if (ex.getCause() instanceof Error) {
                    throw (Error) ex.getCause();
                }
                throw new IllegalStateException(ex.getCause());
            }
            if (Thread.currentThread().isInterrupted()){
                throw new CancellationException();
            }
            return reserveFactors;
        }
        
        @Override
        public void close(){
            executor.shutdownNow();
            executor.close();
        }
    }
    
    /**
     * Beendet eine Suche, die Lage um Lage hinzufügt, wenn sie ihr Ziel nicht
     * erreichen kann: Bei vorgegebener Dehnung zum Beispiel hängt der
     * Reservefaktor nicht von der Lagenzahl ab. Steigt er nicht schneller als
     * vorher und würde auch bei gleicher Steigung bis zur größten Lagenzahl 
     * unter 1 bleiben, ist die Suche aussichtslos.
     */
    protected static final class LayerLimit{
        
        private static final int MAX_LAYERS = 1000;
        private static final int INTERVAL   = 50;                               // Schritte zwischen zwei Vergleichen
        
        private double bestReserveFactor = -Double.MAX_VALUE;
        private double lastReserveFactor;
        private int    lastNumberOfLayers;
        private double lastSlope         = Double.NEGATIVE_INFINITY;
        private int    steps             = 0;
        
        public LayerLimit(){}
        
        /**
         * Aufruf nach jedem Schritt, der das Ziel noch nicht erreicht hat.
         * 
         * @param numberOfLayers Lagenzahl dieses Schritts
         * @param reserveFactor bester Reservefaktor dieses Schritts
         * @throws IllegalStateException wenn weitere Lagen nicht helfen
         */
        public void check(int numberOfLayers, double reserveFactor){
            bestReserveFactor = Math.max(bestReserveFactor, reserveFactor);
            boolean hopeless = numberOfLayers >= MAX_LAYERS;
            
            if (steps % INTERVAL == 0){
                if (steps > 0){
                    double slope = (bestReserveFactor - lastReserveFactor)/(numberOfLayers - lastNumberOfLayers);
                    hopeless |= slope <= lastSlope && bestReserveFactor + slope*(MAX_LAYERS - numberOfLayers) < 1.0;
                    lastSlope = slope;
                }
                lastReserveFactor  = bestReserveFactor;
                lastNumberOfLayers = numberOfLayers;
            }
            steps++;
            
            if (hopeless){
                throw new IllegalStateException(NbBundle.getMessage(Optimizer.class, "Optimizer.error.notReachable",
                        GlobalProperties.getDefault().format(GlobalProperties.FORMAT_RESERVE_FACTOR, bestReserveFactor), numberOfLayers));
            }
        }
    }
    
    public final void optimize(boolean addToLookup){
        Laminat laminat = internalOptimize();
        
        if (laminat == null){
            return;
        }
        
        if (addToLookup){

            Collection<? extends MRFC_ModuleDataGenerator> dataGens = Lookup.getDefault().lookupAll(MRFC_ModuleDataGenerator.class);

            laminat = laminat.getCopy(false);

            boolean test;
            for (MinimalReserveFactorCalculator calcs : input.getCalculators()) {
                for (MRFC_ModuleDataGenerator gen : dataGens) {
                    test = gen.generateELamXModuleData(laminat, calcs);
                    if (test) {
                        break;
                    }
                }
            }

            eLamXLookup.getDefault().add(laminat);
        }
    }
    
    public abstract Optimizer getInstance(OptimizationInput input);
    
    public abstract boolean onlySymmetricLaminates();

    public final OptimizationResult getResult() {
        return result;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return getName();
    }
}
