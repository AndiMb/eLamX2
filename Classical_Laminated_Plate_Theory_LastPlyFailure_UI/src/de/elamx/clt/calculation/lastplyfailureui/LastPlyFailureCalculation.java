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
package de.elamx.clt.calculation.lastplyfailureui;

import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_LastPlyFailureResult;
import de.elamx.clt.Loads;
import de.elamx.clt.Strains;
import de.elamx.clt.calculation.lastplyfailure.LastPlyFailureInput;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import de.elamx.laminate.LayerMaterial;
import de.elamx.laminate.MaterialSnapshot;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.Callable;

/**
 * Last-Ply-Failure-Rechnung mit Kopien aller Eingaben; spätere Änderungen am
 * Laminat, an den Werkstoffen oder den Lasten erreichen sie nicht.
 *
 * @author Andreas Hauffe
 */
final class LastPlyFailureCalculation implements Callable<CLT_LastPlyFailureResult> {

    private final Laminat laminate;
    private final Loads loads = new Loads();
    private final Strains strains = new Strains();
    private final boolean[] useStrains;
    private final double degradationFactor;
    private final double epsilonCrit;
    private final double jA;
    private final boolean degradeAll;
    private final boolean keepHygrothermalConstant;

    LastPlyFailureCalculation(Laminat original, LastPlyFailureInput input) {
        laminate = new Laminat(original.getUUID(), original.getName(), false);
        // getAllLayers() berücksichtigt Symmetrie und z-Richtung schon, den Versatz nicht
        laminate.setOffset(original.getOffset());
        Map<LayerMaterial, DefaultMaterial> materials = new IdentityHashMap<>();
        for (Layer layer : original.getAllLayers()) {
            DefaultMaterial material = materials.computeIfAbsent(layer.getMaterial(), MaterialSnapshot::of);
            DataLayer copy = new DataLayer(layer.getUUID(), layer.getName(), material,
                    layer.getAngle(), layer.getThickness(), layer.getCriterion());
            copy.setSecondCriterion(layer.getSecondCriterion());
            laminate.addLayer(copy);
        }

        Loads l = input.getLoad();
        loads.setN_x(l.getN_x());
        loads.setN_y(l.getN_y());
        loads.setN_xy(l.getN_xy());
        loads.setM_x(l.getM_x());
        loads.setM_y(l.getM_y());
        loads.setM_xy(l.getM_xy());
        loads.setDeltaT(l.getDeltaT());
        loads.setDeltaH(l.getDeltaH());

        Strains s = input.getStrain();
        strains.setEpsilon_x(s.getEpsilon_x());
        strains.setEpsilon_y(s.getEpsilon_y());
        strains.setGamma_xy(s.getGamma_xy());
        strains.setKappa_x(s.getKappa_x());
        strains.setKappa_y(s.getKappa_y());
        strains.setKappa_xy(s.getKappa_xy());

        useStrains = input.isUseStrains().clone();
        degradationFactor = input.getDegradationFactor();
        epsilonCrit = input.getEpsilon_crit();
        jA = input.getJ_a();
        degradeAll = input.isDegradeAllOnFibreFailure();
        keepHygrothermalConstant = input.isKeepHygrothermalConstant();
    }

    @Override
    public CLT_LastPlyFailureResult call() {
        return CLT_Calculator.determineValuesLastPlyFailure(new CLT_Laminate(laminate), loads, strains, useStrains,
                degradationFactor, epsilonCrit, jA, degradeAll, keepHygrothermalConstant);
    }
}
