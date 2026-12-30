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
package de.elamx.clt.calculation.lastplyfailureui.batchrun;

import de.elamx.hdf5.HDF5Writer;
import de.elamx.clt.CLT_LastPlyFailureResult;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.calculation.lastplyfailureui.LastPlyFailureModuleData;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openide.util.lookup.ServiceProvider;

/**
 *
 * @author Florian Dexl
 */
@ServiceProvider(service = HDF5LastPlyFailureOutputWriterService.class, position = 1)
public class HDF5LastPlyFailureOutputWriterServiceImpl implements HDF5LastPlyFailureOutputWriterService {


    @Override
    public void writeResults(HDF5Writer hdf5writer, LastPlyFailureModuleData data, CLT_LastPlyFailureResult results) {
        String lastPlyFailureGroup = hdf5writer.getGroup(data.getLaminat()).concat("/last ply failure/");
        if (!hdf5writer.exists(lastPlyFailureGroup)) {
            hdf5writer.createGroup(lastPlyFailureGroup);
        }
        String groupName = hdf5writer.createUniqueGroup(lastPlyFailureGroup.concat(HDF5Writer.toPathName(data.getName())));

        String inputGroupName = groupName.concat("/input");
        hdf5writer.createGroup(inputGroupName);

        double[] forces = data.getLastPlyFailureInput().getLoad().getForceMomentAsVector();

        Map<String, Object> loads = new LinkedHashMap<>();

        loads.put("nxx", forces[0]);

        loads.put("nyy", forces[1]);

        loads.put("nxy", forces[2]);

        loads.put("mxx", forces[3]);

        loads.put("myy", forces[4]);

        loads.put("mxy", forces[5]);

        loads.put("jA", data.getLastPlyFailureInput().getJ_a());

        hdf5writer.writeCompound(inputGroupName.concat("/loads"), loads);

        hdf5writer.write(inputGroupName.concat("/degradationFactor"), data.getLastPlyFailureInput().getDegradationFactor());
        hdf5writer.write(inputGroupName.concat("/epsilonAllow"), data.getLastPlyFailureInput().getEpsilon_crit());
        hdf5writer.write(inputGroupName.concat("/degradeAllOnFibreFailure"), data.getLastPlyFailureInput().isDegradeAllOnFibreFailure());
        hdf5writer.write(inputGroupName.concat("/deltaT"), data.getLastPlyFailureInput().getLoad().getDeltaT());
        hdf5writer.write(inputGroupName.concat("/deltac"), data.getLastPlyFailureInput().getLoad().getDeltaH());
        hdf5writer.write(inputGroupName.concat("/keepHygrothermalConstant"), data.getLastPlyFailureInput().isKeepHygrothermalConstant());
        if (data.getLaminat().getLayers().stream().anyMatch(layer -> layer.hasLoadLevel())) {
            hdf5writer.write(inputGroupName.concat("/note"), "The load levels of the failure criteria are not applied.");
        }

        Map<String, Object> rf;

        String RFGroupName = groupName.concat("/RF results");
        if (results.getRf_first_epsilon() != null) {
            rf = new LinkedHashMap<>();

            rf.put("RF", results.getRf_first_epsilon());

            rf.put("iteration", results.getIter_first_epsilon());

            hdf5writer.writeCompound(RFGroupName.concat("/RF epsilon"), rf);
        }

        if (results.getRf_first_ff() != null) {
            rf = new LinkedHashMap<>();

            rf.put("RF", results.getRf_first_ff());

            rf.put("iteration", results.getIter_first_ff());

            hdf5writer.writeCompound(RFGroupName.concat("/RF first FF"), rf);
        }

        if (results.getRf_first_iff() != null) {
            rf = new LinkedHashMap<>();

            rf.put("RF", results.getRf_first_iff());

            rf.put("iteration", results.getIter_first_iff());

            hdf5writer.writeCompound(RFGroupName.concat("/RF first IFF"), rf);
        }

        hdf5writer.write(RFGroupName.concat("/FF before IFF"), results.isFf_before_iff());

        rf = new LinkedHashMap<>();

        rf.put("RF", results.getExceedance_factor());

        rf.put("iteration", results.getIter_exceedance_factor());

        hdf5writer.writeCompound(RFGroupName.concat("/exceedance factor"), rf);

        int maxIterationNumber = results.getLayerResult().length - 1;

        String iterationGroupName = groupName.concat("/iterations");
        hdf5writer.createGroup(iterationGroupName);
        hdf5writer.setAttribute(iterationGroupName, "max. iteration number", maxIterationNumber);

        String iterationNumGroupName, localLayerResultGroupName;
        for (int iter = 0; iter <= maxIterationNumber; iter++) {
            iterationNumGroupName = iterationGroupName.concat("/iteration " + iter);
            hdf5writer.createGroup(iterationNumGroupName);

            Map<String, Object> iterationResult = new LinkedHashMap<>();

            iterationResult.put("layer of failure", results.getLayerNumber()[iter]);

            iterationResult.put("RF iteration", results.getRf_min()[iter]);

            iterationResult.put("failure type", results.getFailureType()[iter]);

            iterationResult.put("failure type short", FailureTypeShortNameHandler.getInstance().getShortNameForFailureType(results.getFailureType()[iter]));

            hdf5writer.writeCompound(iterationNumGroupName.concat("/iteration result"), iterationResult);

            CLT_LayerResult[] clt_results = results.getLayerResult()[iter];

            int layerNumber = clt_results.length;

            localLayerResultGroupName = iterationNumGroupName.concat("/local layer results");
            hdf5writer.createGroup(localLayerResultGroupName);
            hdf5writer.setAttribute(localLayerResultGroupName, "layer number", layerNumber);

            List<Map<String, Object>> localLayerResults_up = new ArrayList<>();
            List<Map<String, Object>> localLayerResults_lo = new ArrayList<>();
            for (int ii = 0; ii < layerNumber; ii++) {
                CLT_LayerResult r = clt_results[ii];
                boolean ff = results.getFb_fail()[iter][ii];
                boolean iff = results.getZfw_fail()[iter][ii];
                localLayerResults_up.add(toRow(ii + 1, r, r.getSss_upper(), r.getRr_upper(), ff, iff));
                localLayerResults_lo.add(toRow(ii + 1, r, r.getSss_lower(), r.getRr_lower(), ff, iff));
            }
            hdf5writer.writeCompounds(localLayerResultGroupName.concat("/upper"), localLayerResults_up);
            hdf5writer.writeCompounds(localLayerResultGroupName.concat("/lower"), localLayerResults_lo);
        }
    }

    private static Map<String, Object> toRow(int number, CLT_LayerResult result, StressStrainState state, ReserveFactor rf, boolean ff, boolean iff) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("number", number);
        row.put("zmi", result.getClt_layer().getZm());
        row.put("s11", state.getStress()[0]);
        row.put("s22", state.getStress()[1]);
        row.put("s12", state.getStress()[2]);
        row.put("e11", state.getStrain()[0]);
        row.put("e22", state.getStrain()[1]);
        row.put("e12", state.getStrain()[2]);
        row.put("RF", rf.getMinimalReserveFactor());
        row.put("FF", ff);
        row.put("IFF", iff);
        return row;
    }
}
