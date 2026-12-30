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

/* Die Klasse ist die Implementierung des Kriteriums aus dem Schadensmodell DaimlerCamaho LSDYNA.
 *
 * @author Tim Dorau
 */

import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.ReserveFactor;
import org.openide.filesystems.FileObject;
import org.openide.util.NbBundle;

/**
 * Diese Klasse ist die Implementierung des LSDYNADaimlerCamanho-Kriteriums.
 *
 * @author Tim Dorau
 */
public class LSDYNADaimlerCamanho extends Criterion {
    
    public static final String G1C = LSDYNADaimlerCamanho.class.getName() + ".g1c";
    public static final String G2C = LSDYNADaimlerCamanho.class.getName() + ".g2c";
    
    public static LSDYNADaimlerCamanho getDefault(FileObject obj) {
        LSDYNADaimlerCamanho hf = new LSDYNADaimlerCamanho(obj);

        return hf;
    }

    public LSDYNADaimlerCamanho(FileObject obj) {
        super(obj);
    }
    
    
    @Override
    public String getInputError(Material material) {
        String error = super.getInputError(material);
        if (error == null) {
            double alpha0 = Math.toRadians(53);
            double eta_L = - (material.getRShear() * Math.cos(2 * alpha0)) / (material.getRNorCom() * Math.cos(alpha0) * Math.cos(alpha0));
            error = KinkBand.getError(material, eta_L);
        }
        if (error == null) {
            error = getParameterError(material, G1C, true);
        }
        if (error == null) {
            error = getParameterError(material, G2C, false);
        }
        return error;
    }

    @Override
    public ReserveFactor getReserveFactor(Material material, Layer l, StressStrainState sss) {
        double[] stresses = sss.getStress();
        double[] strains = sss.getStrain();
        ReserveFactor rf = new ReserveFactor();
        
        /** Unterscheidung von insgesamt 4 Fällen: */
        
        if (stresses[0] == 0.0 && stresses[1] == 0.0 && stresses[2] == 0.0) {
            rf.setFailureName("");
            rf.setMinimalReserveFactor(Double.POSITIVE_INFINITY);
            return rf;
        }
        
        /** Berechnung der Spannungen in der Brucheben
         g1c g2c kritische Energiefreisetzungsraten
         alpha0 Winkel der Bruchebene bei reiner Druckbeanspruchung 53° in rad
         */

        double g1c = material.getAdditionalValue(G1C);
        double g2c = material.getAdditionalValue(G2C);
        double RF_F; double RF_M;
        double alpha0 = Math.toRadians(53);
        
        /* Berechnung der Festigkeiten der Bruchebene R_T, R_L */
        double R_L = material.getRShear();
        double R_T = material.getRNorCom() * Math.cos(alpha0) * (Math.sin(alpha0) + Math.cos(alpha0) / Math.tan(2 * alpha0));
        
        /* innere Reibungsparameter */
        double eta_T = -1 / Math.tan(2 * alpha0);
        double eta_L = - (R_L * Math.cos(2 * alpha0)) / (material.getRNorCom() * Math.cos(alpha0) * Math.cos(alpha0));
        
        /*Spannungen im Knickband unter Winkel phi_C (rad): sig1m, sig2m, tau12m */
        double phi_C_zaehler = 1 - Math.sqrt(1 - 4 * (R_L / material.getRParCom() + eta_L) * (R_L / material.getRParCom()));
        double phi_C_nenner = 2 * (R_L / material.getRParCom() + eta_L);
        double phi_C = Math.atan(phi_C_zaehler / phi_C_nenner);
        double sig_2m = Math.sin(phi_C) * Math.sin(phi_C) * stresses[0]  + Math.cos(phi_C) * Math.cos(phi_C) * stresses[1];
        sig_2m -= 2* Math.sin(phi_C) * Math.cos(phi_C) * Math.abs(stresses[2]);
        double tau_12m = (stresses[1] - stresses[0]) * Math.sin(phi_C) * Math.cos(phi_C) + Math.abs(stresses[2]) * (Math.cos(phi_C) * Math.cos(phi_C) - Math.sin(phi_C) * Math.sin(phi_C));
        
        
        if (stresses[0] > 0.0) {
            // Faserzugversagen mit alpha0 = 0°, maximale Dehnung; durch
            // Querkontraktion kann die Faser trotz Zugspannung gestaucht sein
            RF_F = strains[0] > 0.0 ? material.getRParTen() / Math.abs(material.getEpar()) / strains[0] : Double.POSITIVE_INFINITY;
            rf.setMinimalReserveFactor(RF_F);
            rf.setFailureName("FiberFailureTension");
            rf.setFailureType(ReserveFactor.FIBER_FAILURE);
        } else {
            // Faserdruckversagen mit alpha0 = 53°
            if (Math.abs(tau_12m) + eta_L * sig_2m > 0) {
                RF_F = R_L / (Math.abs(tau_12m) + eta_L * sig_2m);
            }
            else {
                RF_F = Double.POSITIVE_INFINITY;
            }
            rf.setMinimalReserveFactor(RF_F);
            rf.setFailureName("FiberFailureCompression");
            rf.setFailureType(ReserveFactor.FIBER_FAILURE);
        }
        
        if (stresses[1] >= 0.0) {
            // Matrixzugbruch mit alpha0 = 0°
            double g = g1c / g2c;
            double Q_1 = g * (stresses[1] / material.getRNorTen()) * (stresses[1] / material.getRNorTen()) + (stresses[2] / R_L) * (stresses[2] / R_L);
            double L_1 = (1 - g) * stresses[1] / material.getRNorTen();
            RF_M = 2.0 / (L_1 + Math.sqrt(L_1 * L_1 + 4.0 * Q_1)); // auch für g1c = 0, dann kann Q_1 null sein
            if (RF_M < RF_F) {
                rf.setMinimalReserveFactor(RF_M );
                rf.setFailureName("MatrixFailureTension");
                rf.setFailureType(ReserveFactor.MATRIX_FAILURE);
            }
        } else {
            // Matrixdruckbruch Fall 1: alpha = 0°
            if (Math.abs(stresses[2]) + eta_L * stresses[1] > 0) {
                RF_M = R_L / (Math.abs(stresses[2]) + eta_L * stresses[1]);
            }
            else {
                RF_M = Double.POSITIVE_INFINITY;
            }
            // Matrixdruckbruch Fall 2 alpha = 53°:
            double theta = Math.atan(- Math.abs(stresses[2]) / (stresses[1] * Math.sin(alpha0)));
            double tau_Teff = - stresses[1] * Math.cos(alpha0) * (Math.sin(alpha0) - eta_T * Math.cos(alpha0) * Math.cos(theta));
            if (tau_Teff <= 0) {
                tau_Teff = 0;
            }
            double tau_Leff = Math.cos(alpha0) * (Math.abs(stresses[2]) + eta_L * stresses[1] * Math.cos(alpha0) * Math.sin(theta));
            if (tau_Leff <= 0) {
                tau_Leff = 0;
            }
            double Q_2 = tau_Teff / R_T * tau_Teff / R_T + tau_Leff / R_L *  tau_Leff / R_L;
            double RF_M2 = 1 / Math.sqrt(Q_2);
            if (RF_M2 <= RF_M) {
                RF_M = RF_M2;
            }
            if (RF_M  < RF_F) {
            rf.setMinimalReserveFactor(RF_M);
            rf.setFailureName("MatrixFailureCompression");
            rf.setFailureType(ReserveFactor.MATRIX_FAILURE);
            }
        }
        
        rf.setFailureName(NbBundle.getMessage(LSDYNADaimlerCamanho.class, "LSDYNADaimlerCamanho." + rf.getFailureName()));
        return rf;
    }
}
