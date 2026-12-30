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

import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.hdf5.HDF5Writer;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.BucklingResult;
import de.elamx.clt.plateui.buckling.BucklingModuleData;
import de.elamx.clt.plateui.buckling.InputPanel;
import de.elamx.laminate.Laminat;
import java.util.LinkedHashMap;
import java.util.Map;
import org.openide.util.lookup.ServiceProvider;

/**
 *
 * @author Florian Dexl
 */
@ServiceProvider(service = HDF5BucklingOutputWriterService.class, position = 1)
public class HDF5BucklingOutputWriterServiceImpl implements HDF5BucklingOutputWriterService {


    @Override
    public void writeResults(HDF5Writer hdf5writer, BucklingModuleData data, Laminat laminate, BucklingResult result) {
        String bucklingGroup = hdf5writer.getGroup(data.getLaminat()).concat("/buckling/");
        if (!hdf5writer.exists(bucklingGroup)) {
            hdf5writer.createGroup(bucklingGroup);
        }
        String groupName = hdf5writer.createUniqueGroup(bucklingGroup.concat(HDF5Writer.toPathName(data.getName())));
        
        String inputGroup = groupName.concat("/input data/");

        hdf5writer.createGroup(inputGroup);

        Map<String, Object> plateGeometry = new LinkedHashMap<>();

        plateGeometry.put("length", data.getBucklingInput().getLength());

        plateGeometry.put("width", data.getBucklingInput().getWidth());
        
        hdf5writer.writeCompound(inputGroup.concat("/plate geometry"), plateGeometry);

        hdf5writer.write(inputGroup.concat("/BCx"), InputPanel.getBoundaryConditionString(data.getBucklingInput().getBcx()));
        hdf5writer.write(inputGroup.concat("/BCy"), InputPanel.getBoundaryConditionString(data.getBucklingInput().getBcy()));

        Map<String, Object> termNumber = new LinkedHashMap<>();

        termNumber.put("m (x)", data.getBucklingInput().getM());

        termNumber.put("n (y)", data.getBucklingInput().getN());
        
        hdf5writer.writeCompound(inputGroup.concat("/term number"), termNumber);        

        // Nur bei neuen Einstellungen, damit bestehende Ausgaben gleich bleiben
        if (data.getBucklingInput().getAnsatz() != Ansatz.BEAM) {
            hdf5writer.write(inputGroup.concat("/shape functions"), "Legendre polynomials");
        }
        if (data.getBucklingInput().isStiffenerLoad() && !data.getBucklingInput().getStiffenerProperties().isEmpty()) {
            hdf5writer.write(inputGroup.concat("/stiffeners carry load"), "yes");
        }

        double[][] dmat = data.getBucklingInput().getDMatrixService().getDMatrix(data.getLaminat().getLookup().lookup(CLT_Laminate.class));
        String dMatrixOption = data.getBucklingInput().getDMatrixService().getBatchRunOutput();

        hdf5writer.write(groupName.concat("/D matrix used"), dmat);
        hdf5writer.setAttribute(groupName.concat("/D matrix used"), "D matrix option", dMatrixOption);

        if (data.getAlphaBar() != null) {
            hdf5writer.write(groupName.concat("/effective aspect ratio"), data.getAlphaBar());
        }

        double[] ncrit = result.getN_crit();
        Map<String, Object> criticalLoad = new LinkedHashMap<>();

        criticalLoad.put("nx_crit", ncrit[0]);

        criticalLoad.put("ny_crit", ncrit[1]);

        criticalLoad.put("nxy_crit", ncrit[2]);

        hdf5writer.writeCompound(groupName.concat("/critical load"), criticalLoad);

        if (result.isInaccurate()) {
            hdf5writer.write(groupName.concat("/warning"), BucklingOutputWriterServiceImpl.getWarning(result));
        }

        double[] eigenvalues = result.getEigenvalues_();
        int numberOfEigenvalues = eigenvalues.length;
        hdf5writer.write(groupName.concat("/eigenvalues"), eigenvalues);
        hdf5writer.setAttribute(groupName.concat("/eigenvalues"), "number of eigenvalues", numberOfEigenvalues);
    }
}
