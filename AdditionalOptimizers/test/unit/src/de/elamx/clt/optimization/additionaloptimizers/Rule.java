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
package de.elamx.clt.optimization.additionaloptimizers;

import de.elamx.clt.optimization.OptimizationInput;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.function.BiFunction;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.ToDoubleFunction;

/** Nebenbedingung aus einer Formel. */
final class Rule implements MinimalReserveFactorCalculator {

    private final ToDoubleFunction<Laminat> reserveFactor;

    private final BiFunction<Laminat, Integer, Double> bound;

    private Rule(ToDoubleFunction<Laminat> reserveFactor, BiFunction<Laminat, Integer, Double> bound) {
        this.reserveFactor = reserveFactor;
        this.bound = bound;
    }

    static OptimizationInput input(ToDoubleFunction<Laminat> reserveFactor, double... angles) {
        return boundedInput(reserveFactor, (begin, further) -> Double.POSITIVE_INFINITY, angles);
    }

    static OptimizationInput boundedInput(ToDoubleFunction<Laminat> reserveFactor, BiFunction<Laminat, Integer, Double> bound, double... angles) {
        DefaultMaterial material = new DefaultMaterial("cfk", "CFK", 140000.0, 9000.0, 0.3, 4600.0, 1.6e-9, false);
        return new OptimizationInput(angles, 0.125, material, null, new ArrayList<>(Collections.singletonList(new Rule(reserveFactor, bound))), false);
    }

    /**
     * Dieselbe Regel, die Rechnung wird aber bei der angegebenen Auswertung
     * abgebrochen, auch wenn die in einem Hilfsthread läuft. Der Optimierer
     * muss im Thread des Aufrufs laufen.
     */
    static ToDoubleFunction<Laminat> interruptedAt(int evaluation, ToDoubleFunction<Laminat> reserveFactor) {
        AtomicInteger counter = new AtomicInteger();
        Thread optimizer = Thread.currentThread();
        return laminat -> {
            if (counter.incrementAndGet() == evaluation) {
                optimizer.interrupt();
            }
            return reserveFactor.applyAsDouble(laminat);
        };
    }

    @Override
    public double getMinimalReserveFactor(Laminat laminat) {
        return reserveFactor.applyAsDouble(laminat);
    }

    @Override
    public double getReserveFactorBound(Laminat begin, int numberOfFurtherLayers, double[] angles) {
        return bound.apply(begin, numberOfFurtherLayers);
    }

    @Override
    public boolean isSymmetricLaminateNeeded() {
        return false;
    }

    @Override
    public MinimalReserveFactorCalculator getCopy() {
        return this;
    }

    @Override
    public String getHtmlString() {
        return "";
    }
}
