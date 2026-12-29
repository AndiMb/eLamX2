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
package de.elamx.clt.plateui.buckling.batchrun;

import de.elamx.core.BatchOutputWriter;
import de.elamx.hdf5.HDF5Writer;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Buckling;
import de.elamx.clt.plate.BucklingResult;
import de.elamx.clt.plateui.buckling.BucklingModuleData;
import de.elamx.core.BatchRunService;
import de.elamx.laminate.Laminat;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openide.util.Lookup;
import org.openide.util.lookup.ServiceProvider;

/**
 *
 * @author Andreas Hauffe
 */
@ServiceProvider(service=BatchRunService.class)
public class BucklingBatchRunServiceImpl implements BatchRunService{
    

    @Override
    public List<String> performBatchTasksAndOutput(Laminat laminate, PrintStream ps, HDF5Writer hdf5writer, String outputType) {
        Collection<? extends BucklingModuleData> col = laminate.getLookup().lookupAll(BucklingModuleData.class);
        if (col.isEmpty()){
            return List.of();
        }
        CLT_Laminate clt_lam = laminate.getLookup().lookup(CLT_Laminate.class);
        if (clt_lam == null) {
            clt_lam = new CLT_Laminate(laminate);
        }
        
        BucklingOutputWriterService outputWriter = BatchOutputWriter.find(Lookup.getDefault().lookupAll(BucklingOutputWriterService.class), outputType);

        HDF5BucklingOutputWriterService hdf5OutputWriter = null;
        if (hdf5writer != null) {
            hdf5OutputWriter = BatchOutputWriter.find(Lookup.getDefault().lookupAll(HDF5BucklingOutputWriterService.class), outputType);
        }

        double minEV = Double.MAX_VALUE;
        String minEV_calculation = "";
        List<String> unsolved = new ArrayList<>();
        for (BucklingModuleData data : col){
            BucklingResult result;
            try {
                result = Buckling.calcWithAccuracy(clt_lam, data.getBucklingInput());
            } catch (ArithmeticException ex) {
                unsolved.add(data.getName() + ": " + ex.getLocalizedMessage());
                continue;
            }
            outputWriter.writeResults(ps, data, data.getLaminat(), result);

            if (hdf5OutputWriter != null) {
                hdf5OutputWriter.writeResults(hdf5writer, data, data.getLaminat(), result);
                for (double ev: result.getEigenvalues_()) {
                    if ((ev >= 0.) && (ev < minEV)) {
                        minEV = ev;
                        minEV_calculation = data.getName();
                    }
                }
            }
        }

        if ((hdf5writer != null) && (minEV != Double.MAX_VALUE)) {
            Map<String, Object> minEVRow = new LinkedHashMap<>();

            minEVRow.put("eigenvalue", minEV);

            minEVRow.put("buckling", minEV_calculation);

            String calculationGroup = hdf5writer.getGroup(laminate).concat("/buckling");
            hdf5writer.writeCompound(calculationGroup.concat("/min pos eigenvalue"), minEVRow);
        }
        return unsolved;
    }
}
