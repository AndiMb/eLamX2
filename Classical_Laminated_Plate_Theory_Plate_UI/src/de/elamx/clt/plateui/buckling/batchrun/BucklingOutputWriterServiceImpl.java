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
import de.elamx.clt.plate.BucklingInput;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.BucklingResult;
import de.elamx.clt.plateui.buckling.BucklingModuleData;
import de.elamx.clt.plateui.buckling.InputPanel;
import de.elamx.laminate.Laminat;
import de.elamx.utilities.Utilities;
import java.io.PrintStream;
import java.util.Locale;
import org.openide.util.lookup.ServiceProvider;

/**
 *
 * @author Andreas Hauffe
 */
@ServiceProvider(service=BucklingOutputWriterService.class, position=1)
public class BucklingOutputWriterServiceImpl implements BucklingOutputWriterService{
    
    @Override
    public void writeResults(PrintStream out, BucklingModuleData data, Laminat laminate, BucklingResult result){
        Locale lo = Locale.ENGLISH;      
        double [][] dmat = data.getBucklingInput().getDMatrixService().getDMatrix(data.getLaminat().getLookup().lookup(CLT_Laminate.class));
        String dMatrixOption = data.getBucklingInput().getDMatrixService().getBatchRunOutput();
        out.println("********************************************************************************");
        out.println(Utilities.centeredText("BUCKLING", 80));
        out.println(Utilities.centeredText(data.getName(), 80));
        out.println("********************************************************************************");
        out.println();
        out.println("Laminate: " + laminate.getName());
        out.println();
        out.println("D-matrix option: " + dMatrixOption);
        out.println("D-matrix used:");
        for (int ii=0; ii<3; ii++) {
            out.printf(lo,"  %10.1f    %10.1f    %10.1f%n"  , dmat[ii][0], dmat[ii][1], dmat[ii][2]);
        }
        out.println();
        out.println("Effective aspect ratio:");
        if (data.getAlphaBar() != null) {
            out.printf(lo,"  alpha_bar  = %17.10E%n"  , data.getAlphaBar());
        } else {
            out.printf(lo,"  alpha_bar  = - (stiffeners specified)");
        }
        out.println();
        out.println("Plate geometry:");
        out.printf(lo,"  length     = %17.10E%n"  , data.getBucklingInput().getLength());
        out.printf(lo,"  width      = %17.10E%n"  , data.getBucklingInput().getWidth());
        out.println();
        out.println("Boundary conditions:");
        out.printf(lo,"  x          : %s%n", InputPanel.getBoundaryConditionString(data.getBucklingInput().getBcx()));
        out.printf(lo,"  y          : %s%n", InputPanel.getBoundaryConditionString(data.getBucklingInput().getBcy()));
        out.println();
        out.println("Number of terms:");
        out.printf(lo,"  n_x        = %3d%n"  , data.getBucklingInput().getM());
        out.printf(lo,"  n_y        = %3d%n"  , data.getBucklingInput().getN());
        out.println();
        // Nur bei neuen Einstellungen, damit bestehende Ausgaben gleich bleiben
        if (data.getBucklingInput().getAnsatz() != Ansatz.BEAM) {
            out.println("Shape functions: Legendre polynomials");
            out.println();
        }
        if (data.getBucklingInput().isStiffenerLoad() && !data.getBucklingInput().getStiffenerProperties().isEmpty()) {
            out.println("Stiffeners carry load: yes (the loads are the force flows in the plate only)");
            out.println();
        }
        out.println("critical load");
        double[] ncrit = result.getN_crit();
        out.printf(lo,"  nx_crit  = %17.10E%n"  , ncrit[0]);
        out.printf(lo,"  ny_crit  = %17.10E%n"  , ncrit[1]);
        out.printf(lo,"  nxy_crit = %17.10E%n"  , ncrit[2]);
        out.println();
        if (!Double.isNaN(result.getRefinementChange())) {
            out.println("Accuracy (the error is at least this large):");
            out.printf(lo,"  %d x %d terms%s: critical load %.2f %% lower%n", result.getRefinedM(), result.getRefinedN(),
                    result.getRefinedAnsatz() == ((BucklingInput) result.getInput()).getAnsatz() ? "" : " (Legendre polynomials)", 100.0 * result.getRefinementChange());
            out.println();
        }
        if (result.isInaccurate()) {
            out.println("WARNING: " + getWarning(result));
            out.println();
        }
        double[] eigenvalues = result.getEigenvalues_();
        out.println("Eigenvalues 1 to " + eigenvalues.length);
        for (int ii = 0; ii < eigenvalues.length; ii++) {
            out.printf(lo,"  Eigenv%03d = %17.10E%n", (ii+1), eigenvalues[ii]);
        }
        out.println();
        out.println();
    }  

    /** @param result mit zu wenigen Termen, siehe {@link BucklingResult#isInaccurate} */
    static String getWarning(BucklingResult result) {
        String lower = result.getRefinementChange() > 0.0
                ? String.format(Locale.ENGLISH, "at least %.1f %% lower", 100.0 * result.getRefinementChange())
                : String.format(Locale.ENGLISH, "at most %.4E times the given load", result.getRefinedEigenValue());
        if (((BucklingInput) result.getInput()).getAnsatz() == Ansatz.BEAM) {
            return "Beam mode shapes are too inaccurate here, the critical load is not reliable. The true value is " + lower
                    + ". Use Legendre polynomials (<ansatz>LEGENDRE</ansatz>).";
        }
        return "Too few terms, the critical load is not reliable. The true value is " + lower + ". Increase the number of terms.";
    }
}
