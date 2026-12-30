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
package de.elamx.laminate.addFailureCriteriaLSDYNA;

import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.ReserveFactor;
import org.openide.filesystems.FileObject;
import org.openide.util.NbBundle;

/**
 * Diese Klasse ist die Implementierung von LS-DYNA MAT054.
 * @author Tim Dorau
 */

public class LSDYNAChangChang extends Criterion {

    public static final String BETA = LSDYNAChangChang.class.getName() + ".beta";

    public static LSDYNAChangChang getDefault(FileObject obj) {
        LSDYNAChangChang LSDtw = new LSDYNAChangChang(obj);
        return LSDtw;
    }

    public LSDYNAChangChang(FileObject obj) {
        super(obj);
    }

    @Override
    public String getInputError(Material material) {
        String error = super.getInputError(material);
        if (error == null) {
            error = getParameterError(material, BETA, true);
        }
        return error;
    }

    @Override
    public ReserveFactor getReserveFactor(Material material, Layer l, StressStrainState sss) {
        double dTemp;
        double beta = material.getAdditionalValue(BETA);
        double[] stresses = sss.getStress();
        ReserveFactor rf = new ReserveFactor();
        double R_F = 0; double RF_M;
        
        if (stresses[0] == 0.0 && stresses[1] == 0.0 && stresses[2] == 0.0) {
            rf.setFailureName("");
            rf.setMinimalReserveFactor(Double.POSITIVE_INFINITY);
            return rf;
        }
        
        //Faserzugversagen
        if (stresses[0] >= 0.0) {
            /* e_f^2 = (sigma_1/R_t)^2 + beta * (tau/S)^2 - 1, mit beta = 1 das Kriterium
             * von Hashin, mit beta = 0 maximale Spannung. Angegeben für MAT_054 in
             * M. Osborne, Single-Element Characterization of the LS-DYNA MAT54 Material
             * Model, University of Washington 2012, Gl. 17. MAT_055 verwendet für die
             * Faser dieselben Gleichungen.
             */
            double Q_1 = stresses[0] * stresses[0] / material.getRParTen() / material.getRParTen();
            Q_1 += beta * stresses[2] * stresses[2] / material.getRShear() / material.getRShear();
            R_F = Math.sqrt(1.0 / Q_1);
            rf.setMinimalReserveFactor(R_F);
            rf.setFailureName("FiberFailureTension");
            rf.setFailureType(ReserveFactor.FIBER_FAILURE);
        }

        //Faserdruckversagen
        if (stresses[0] < 0.0) {
            double F_S = Math.sqrt(stresses[0] * stresses[0]) / material.getRParCom();
            R_F = 1 / (F_S);
            rf.setMinimalReserveFactor(R_F);
            rf.setFailureName("FiberFailureCompression");
            rf.setFailureType(ReserveFactor.FIBER_FAILURE);
        }
        
       //Matrixzugversagen
        if (stresses[1] >= 0.0) {
            double M_S = stresses[1] * stresses[1] / material.getRNorTen() / material.getRNorTen();
            M_S += stresses[2] * stresses[2] / material.getRShear() / material.getRShear();
            RF_M = Math.sqrt(1 / (M_S));
            if (isMatrixFailure(RF_M, R_F, stresses[2])) {
                rf.setMinimalReserveFactor(RF_M);
                rf.setFailureName("MatrixFailureTension");
                rf.setFailureType(ReserveFactor.MATRIX_FAILURE);
            }
        }

        //Matrixdruckversagen
        if (stresses[1] < 0.0) {
            double Q = 0.25 * stresses[1] * stresses[1] / material.getRShear() / material.getRShear();
            Q += stresses[2] * stresses[2] / material.getRShear() / material.getRShear();
            double L = 0.25 * material.getRNorCom() / material.getRShear() / material.getRShear();
            L -= 1.0 / material.getRNorCom();
            L *= stresses[1];
            dTemp = L * L + 4.0 * Q;
            if (dTemp < 0.0) {
                throw new ArithmeticException("illegal double value: " + dTemp);
            }
            RF_M = (Math.sqrt(dTemp) - L) / (2.0 * Q);
            if (isMatrixFailure(RF_M, R_F, stresses[2])) {
                rf.setMinimalReserveFactor(RF_M);
                rf.setFailureName("MatrixFailureCompression");
                rf.setFailureType(ReserveFactor.MATRIX_FAILURE);
            }

        }

        rf.setFailureName(NbBundle.getMessage(LSDYNAChangChang.class, "LSDYNAChangChang." + rf.getFailureName()));
        return rf;
    }
}

