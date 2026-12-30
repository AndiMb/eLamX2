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

import de.elamx.core.BatchOutputWriter;
import de.elamx.hdf5.HDF5Writer;
import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.InterlaminarShear;
import de.elamx.clt.calculation.CalculationModuleData;
import de.elamx.clt.calculation.ExtendedResults;
import de.elamx.core.BatchRunService;
import de.elamx.laminate.Laminat;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.openide.util.Lookup;
import org.openide.util.lookup.ServiceProvider;

/**
 *
 * @author Andreas Hauffe
 */
@ServiceProvider(service = BatchRunService.class)
public class CalculationBatchRunServiceImpl implements BatchRunService {


    @Override
    public List<String> performBatchTasksAndOutput(Laminat laminate, PrintStream ps, HDF5Writer hdf5writer, String outputType) {
        Collection<? extends CalculationModuleData> col = laminate.getLookup().lookupAll(CalculationModuleData.class);
        if (col.isEmpty()) {
            return List.of();
        }
        CLT_Laminate clt_lam = laminate.getLookup().lookup(CLT_Laminate.class);
        if (clt_lam == null) {
            clt_lam = new CLT_Laminate(laminate);
        }

        CalculationOutputWriterService outputWriter = BatchOutputWriter.find(Lookup.getDefault().lookupAll(CalculationOutputWriterService.class), outputType);

        HDF5CalculationOutputWriterService hdf5OutputWriter = null;
        if (hdf5writer != null) {
            hdf5OutputWriter = BatchOutputWriter.find(Lookup.getDefault().lookupAll(HDF5CalculationOutputWriterService.class), outputType);

        }

        double minRF = Double.MAX_VALUE;
        String minRF_calculation = "";
        int minRF_layer = -1;
        String minRF_position = "";
        List<String> unsolved = new ArrayList<>();
        for (CalculationModuleData data : col) {
            CLT_LayerResult[] layerResults;
            try {
                CLT_Calculator.determineValues(clt_lam, data.getDataHolder().getLoad(), data.getDataHolder().getStrains(), data.getDataHolder().isUseStrains());
                layerResults = CLT_Calculator.getLayerResults(data.getLaminat().getLookup().lookup(CLT_Laminate.class), data.getDataHolder().getLoad(), data.getDataHolder().getStrains(),
                        data.getDataHolder().isUseStrains(), data.getDataHolder().isKeepHygrothermalConstant());
            } catch (ArithmeticException ex) {
                unsolved.add(data.getName() + ": " + ex.getLocalizedMessage());
                continue;
            }
            outputWriter.writeResults(ps, data, data.getDataHolder().getLoad(), data.getDataHolder().getStrains(), layerResults);
            try {
                for (ExtendedResults.Section section : ExtendedResults.of(data, false)) {
                    section.result().write(ps, section.title(), data.getName());
                    if (hdf5writer != null) {
                        section.result().write(hdf5writer, laminate, section.title().toLowerCase(Locale.ROOT), data.getName());
                    }
                }
            } catch (ArithmeticException ex) {
                unsolved.add(data.getName() + ": " + ex.getLocalizedMessage());
            }

            if (hdf5OutputWriter != null) {
                hdf5OutputWriter.writeResults(hdf5writer, data, data.getDataHolder().getLoad(), data.getDataHolder().getStrains(), layerResults);

                for (int lay = 0; lay < layerResults.length; lay++) {
                    if (isMoreCritical(layerResults[lay].getRr_lower().getMinimalReserveFactor(), minRF)) {
                        minRF = layerResults[lay].getRr_lower().getMinimalReserveFactor();
                        minRF_calculation = data.getName();
                        minRF_layer = lay + 1;
                        minRF_position = "lower";
                    }

                    if (isMoreCritical(layerResults[lay].getRr_upper().getMinimalReserveFactor(), minRF)) {
                        minRF = layerResults[lay].getRr_upper().getMinimalReserveFactor();
                        minRF_calculation = data.getName();
                        minRF_layer = lay + 1;
                        minRF_position = "upper";
                    }
                }

                if (data.getDataHolder().hasTransverseForces()) {
                    double shearRF = Double.NaN;
                    int shearLayer = 0; // keine Lage, wenn der Reservefaktor nicht bestimmbar ist
                    try {
                        InterlaminarShear.Result shear = InterlaminarShear.calc(clt_lam, data.getDataHolder().getQ_x(), data.getDataHolder().getQ_y());
                        shearRF = shear.getMinimalReserveFactor();
                        shearLayer = shear.plies().indexOf(shear.critical()) + 1;
                    } catch (ArithmeticException ex) {
                        // steht schon in der Meldung zu dieser Berechnung
                    }
                    if (isMoreCritical(shearRF, minRF)) {
                        minRF = shearRF;
                        minRF_calculation = data.getName();
                        minRF_layer = shearLayer;
                        minRF_position = "shear";
                    }
                }
            }
        }

        if ((hdf5writer != null) && (minRF != Double.MAX_VALUE)) {
            Map<String, Object> minRFRow = new LinkedHashMap<>();

            minRFRow.put("RF", minRF);

            minRFRow.put("calculation", minRF_calculation);

            minRFRow.put("layer", minRF_layer);

            minRFRow.put("position", minRF_position);

            String calculationGroup = hdf5writer.getGroup(laminate).concat("/calculation");
            hdf5writer.writeCompound(calculationGroup.concat("/min RF"), minRFRow);
        }
        return unsolved;
    }

    /** Ein nicht bestimmbarer Reservefaktor (NaN) darf nicht untergehen: Das Minimum ist dann unbekannt. */
    static boolean isMoreCritical(double reserveFactor, double min) {
        return !Double.isNaN(min) && !(reserveFactor >= min);
    }
}
