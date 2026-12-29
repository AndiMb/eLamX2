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
package de.elamx.clt.calculation.batchrun;

import de.elamx.hdf5.HDF5Writer;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.Loads;
import de.elamx.clt.Strains;
import de.elamx.clt.calculation.CalculationModuleData;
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
@ServiceProvider(service = HDF5CalculationOutputWriterService.class, position = 1)
public class HDF5CalculationOutputWriterServiceImpl implements HDF5CalculationOutputWriterService {


    @Override
    public void writeResults(HDF5Writer hdf5writer, CalculationModuleData data, Loads loads, Strains strain, CLT_LayerResult[] results) {
        String calculationGroup = hdf5writer.getGroup(data.getLaminat()).concat("/calculation/");
        if (!hdf5writer.exists(calculationGroup)) {
            hdf5writer.createGroup(calculationGroup);
        }
        String groupName = hdf5writer.createUniqueGroup(calculationGroup.concat(HDF5Writer.toPathName(data.getName())));

        double[] forces = loads.getForceMomentAsVector();

        Map<String, Object> mechanicalLoads = new LinkedHashMap<>();

        mechanicalLoads.put("nxx", forces[0]);

        mechanicalLoads.put("nyy", forces[1]);

        mechanicalLoads.put("nxy", forces[2]);

        mechanicalLoads.put("mxx", forces[3]);

        mechanicalLoads.put("myy", forces[4]);

        mechanicalLoads.put("mxy", forces[5]);

        hdf5writer.writeCompound(groupName.concat("/mechanical loads"), mechanicalLoads);

        Map<String, Object> hygrothermalLoads = new LinkedHashMap<>();

        hygrothermalLoads.put("nxx", loads.getnT_x());

        hygrothermalLoads.put("nyy", loads.getnT_y());

        hygrothermalLoads.put("nxy", loads.getnT_xy());

        hygrothermalLoads.put("mxx", loads.getmT_x());

        hygrothermalLoads.put("myy", loads.getmT_y());

        hygrothermalLoads.put("mxy", loads.getmT_xy());

        hygrothermalLoads.put("deltaT", loads.getDeltaT());

        hygrothermalLoads.put("deltac", loads.getDeltaH());

        hdf5writer.writeCompound(groupName.concat("/hygrothermal loads"), hygrothermalLoads);
        hdf5writer.write(groupName.concat("/keepHygrothermalConstant"), data.getDataHolder().isKeepHygrothermalConstant());

        double[] strains = strain.getEpsilonKappaAsVector();

        Map<String, Object> globalStrains = new LinkedHashMap<>();

        globalStrains.put("exx", strains[0]);

        globalStrains.put("eyy", strains[1]);

        globalStrains.put("gxy", strains[2]);

        globalStrains.put("kxx", strains[3]);

        globalStrains.put("kyy", strains[4]);

        globalStrains.put("kxy", strains[5]);

        hdf5writer.writeCompound(groupName.concat("/global strains"), globalStrains);

        int layerResultsNum = results.length;
        
        hdf5writer.createGroup(groupName.concat("/local layer results"));

        List<Map<String, Object>> llres_lo = new ArrayList<>();
        List<Map<String, Object>> llres_up = new ArrayList<>();
        for (CLT_LayerResult result : results) {
            llres_lo.add(toRow(result.getSss_lower(), result.getRr_lower()));
            llres_up.add(toRow(result.getSss_upper(), result.getRr_upper()));
        }
        hdf5writer.writeCompounds(groupName.concat("/local layer results/lower"), llres_lo);
        hdf5writer.setAttribute(groupName.concat("/local layer results/lower"), "number of layers", layerResultsNum);
        
        hdf5writer.writeCompounds(groupName.concat("/local layer results/upper"), llres_up);
        hdf5writer.setAttribute(groupName.concat("/local layer results/upper"), "number of layers", layerResultsNum);
    }

    private static Map<String, Object> toRow(StressStrainState state, ReserveFactor rf) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("s11", state.getStress()[0]);
        row.put("s22", state.getStress()[1]);
        row.put("s12", state.getStress()[2]);
        row.put("e11", state.getStrain()[0]);
        row.put("e22", state.getStrain()[1]);
        row.put("e12", state.getStrain()[2]);
        row.put("RF", rf.getMinimalReserveFactor());
        return row;
    }
}
