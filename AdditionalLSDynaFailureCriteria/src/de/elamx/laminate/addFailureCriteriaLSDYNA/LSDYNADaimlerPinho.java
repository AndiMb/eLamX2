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

/* Die Klasse ist die Implementierung von LSDYNA Daimler Pinho in 2D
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

public class LSDYNADaimlerPinho extends Criterion {
    
    public static final String ALP0 = LSDYNADaimlerPinho.class.getName() + ".alp0";
    
    public static LSDYNADaimlerPinho getDefault(FileObject obj) {
        LSDYNADaimlerPinho LSDP = new LSDYNADaimlerPinho(obj);

        return LSDP;
    }

    public LSDYNADaimlerPinho(FileObject obj) {
        super(obj);
    }

    // Alle ganzzahligen Winkel der Bruchebene im Intervall [0,PI[
    private static final double[] COS = new double[180];
    private static final double[] SIN = new double[180];

    static {
        for (int alpha = 0; alpha < 180; alpha++) {
            COS[alpha] = Math.cos(Math.toRadians(alpha));
            SIN[alpha] = Math.sin(Math.toRadians(alpha));
        }
    }

    @Override
    public String getInputError(Material material) {
        String error = super.getInputError(material);
        if (error == null) {
            double alp0 = Math.ceil(material.getAdditionalValue(ALP0));
            if (!(alp0 > 0.0 && alp0 < 90.0)) {
                return NbBundle.getMessage(LSDYNADaimlerPinho.class, "LSDYNADaimlerPinho.invalidAngle", material.getAdditionalValue(ALP0));
            }
            // R_T und eta_T wie in getReserveFactor, zusammengefasst
            double alp0Rad = Math.toRadians(alp0);
            double R_T = material.getRNorCom() / (2.0 * Math.tan(alp0Rad));
            error = KinkBand.getError(material, material.getRShear() * -1 / Math.tan(2 * alp0Rad) / R_T);
        }
        return error;
    }

    @Override
    public ReserveFactor getReserveFactor(Material material, Layer l, StressStrainState sss) {
        double[] stresses = sss.getStress();
        ReserveFactor rf = new ReserveFactor();

        if (stresses[0] == 0.0 && stresses[1] == 0.0 && stresses[2] == 0.0) {
            rf.setFailureName("");
            rf.setMinimalReserveFactor(Double.POSITIVE_INFINITY);
            return rf;
        }

        // Definition von alpha0 bei reiner Druckbeanspruchung und Umrechnung in Rad
        double alp0Rad = Math.toRadians((int) Math.ceil(material.getAdditionalValue(ALP0)));
        // Berechnung der Festigkeit der Bruchebene
        double R_T = material.getRNorCom() * Math.cos(alp0Rad) * (Math.sin(alp0Rad) + Math.cos(alp0Rad) / Math.tan(2 * alp0Rad));
        // Berechnung des inneren Reibungsparameters
        double eta_T = -1 / Math.tan(2 * alp0Rad);

        // Zwischenfaserbruch
        double RF_M = 1.0 / getMaxPlaneStressExposure(material, R_T, eta_T, stresses[1], stresses[2]);
        rf.setMinimalReserveFactor(RF_M);
        rf.setFailureName(stresses[1] >= 0.0 ? "MatrixFailureTension" : "MatrixFailureCompression");
        rf.setFailureType(ReserveFactor.MATRIX_FAILURE);

        if (stresses[0] >= 0.0) {
            // Faserzugversagen
            double RF_F = material.getRParTen() / stresses[0];
            if (RF_F <= RF_M) {
                rf.setMinimalReserveFactor(RF_F);
                rf.setFailureName("FiberFailureTension");
                rf.setFailureType(ReserveFactor.FIBER_FAILURE);
            }
        } else {
            // Faserdruckversagen
            double RF_F = getKinkingReserveFactor(material, R_T, eta_T, stresses, RF_M);
            if (RF_F <= RF_M) {
                rf.setMinimalReserveFactor(RF_F);
                rf.setFailureName("FiberFailureCompression");
                rf.setFailureType(ReserveFactor.FIBER_FAILURE);
            }
        }

        rf.setFailureName(NbBundle.getMessage(LSDYNADaimlerPinho.class, "LSDYNADaimlerPinho." + rf.getFailureName()));
        return rf;
    }

    /**
     * Größte Anstrengung (Kehrwert des Reservefaktors) aller Bruchebenen. Für
     * Druck auf die Ebene lautet das Kriterium mit dem Lastfaktor f
     * (f*tau_T/(R_T - eta_T*f*sig_n))^2 + (f*tau_L/(R_L - eta_L*f*sig_n))^2 = 1.
     * Wegen eta_L/R_L = eta_T/R_T lässt es sich nach f auflösen.
     */
    private static double getMaxPlaneStressExposure(Material material, double R_T, double eta_T, double sig_2, double tau_12) {
        double R_L = material.getRShear();
        double max = 0.0;
        for (int alpha = 0; alpha < COS.length; alpha++) {
            double sig_n = sig_2 * COS[alpha] * COS[alpha];
            double tau_T = -sig_2 * SIN[alpha] * COS[alpha] / R_T;
            double tau_L = tau_12 * COS[alpha] / R_L;
            double shear = tau_T * tau_T + tau_L * tau_L;
            double exposure;
            if (sig_n >= 0.0) {
                double normal = sig_n / material.getRNorTen();
                exposure = Math.sqrt(normal * normal + shear);
            } else {
                exposure = Math.sqrt(shear) + eta_T * sig_n / R_T;
            }
            max = Math.max(max, exposure);
        }
        return max;
    }

    /**
     * Reservefaktor für das Knicken der Fasern. Der Winkel des Knickbandes hängt
     * von der Last ab, daher wird der Lastfaktor iterativ bestimmt.
     *
     * @param RF_M Reservefaktor für Zwischenfaserbruch
     * @return der Reservefaktor oder unendlich, wenn er größer als RF_M ist
     */
    private static double getKinkingReserveFactor(Material material, double R_T, double eta_T, double[] stresses, double RF_M) {
        double R_L = material.getRShear();
        double G = material.getG();
        double ratio = R_L / material.getRParCom();
        double eta_L = R_L * eta_T / R_T;

        // Berechnung des Verdrehwinkels bei reinem Faserdruck und der anfänglichen Fehlausrichtung
        double theta_C = Math.atan((1 - Math.sqrt(1 - 4 * (ratio + eta_L) * ratio)) / (2 * (ratio + eta_L)));
        double theta_i = theta_C - theta_C * material.getRParCom() / G;

        // Ab dieser Last wird der Verdrehwinkel unendlich groß
        double limit = RF_M;
        if (stresses[0] < stresses[1]) {
            limit = Math.min(limit, G / (stresses[1] - stresses[0]) * (1.0 - 1.0e-9));
        }

        // Erste Last suchen, bei der die Anstrengung 1 erreicht, dann eingrenzen (Illinois-Verfahren)
        double low = 0.0;
        double fLow = -1.0;
        double high = 0.0;
        double fHigh = -1.0;
        int steps = 10;
        for (int ii = 1; ii <= steps && fHigh < 0.0; ii++) {
            low = high;
            fLow = fHigh;
            high = limit * ii / steps;
            fHigh = high * getKinkBandExposure(material, R_T, eta_T, stresses, high, theta_i) - 1.0;
        }
        if (!(fHigh >= 0.0)) {
            // Begrenzt der Schubmodul (z. B. nach einem Zwischenfaserbruch), knicken die Fasern dort ohne weiteren
            // Widerstand aus. Sonst versagt zuerst die Matrix.
            return limit < RF_M ? limit : Double.POSITIVE_INFINITY;
        }
        int side = 0;
        for (int ii = 0; ii < 100 && high - low > 1.0e-13 * high; ii++) {
            double x = (low * fHigh - high * fLow) / (fHigh - fLow);
            double f = x * getKinkBandExposure(material, R_T, eta_T, stresses, x, theta_i) - 1.0;
            if (Math.abs(f) < 1.0e-14) {
                return x;
            }
            if (f > 0.0) {
                high = x;
                fHigh = f;
                if (side > 0) {
                    fLow *= 0.5;
                }
                side = 1;
            } else {
                low = x;
                fLow = f;
                if (side < 0) {
                    fHigh *= 0.5;
                }
                side = -1;
            }
        }
        return high;
    }

    /** Anstrengung im Knickband bei dem Verdrehwinkel, der sich unter der factor-fachen Last einstellt. */
    private static double getKinkBandExposure(Material material, double R_T, double eta_T, double[] stresses, double factor, double theta_i) {
        double sig_1 = stresses[0];
        double sig_2 = stresses[1];
        // Das Knickband dreht sich in Richtung des Schubs, das Vorzeichen hat daher keinen Einfluss
        double tau = Math.abs(stresses[2]);
        double G = material.getG();
        double theta = (theta_i * G + factor * tau) / (G + factor * (sig_1 - sig_2));

        // Spannungen im Knickband, um den Winkel theta verdreht
        double cos = Math.cos(2 * theta);
        double sin = Math.sin(2 * theta);
        double sig_2m = (sig_1 + sig_2) / 2 - (sig_1 - sig_2) / 2 * cos - tau * sin;
        double tau_12m = -(sig_1 - sig_2) / 2 * sin + tau * cos;
        return getMaxPlaneStressExposure(material, R_T, eta_T, sig_2m, tau_12m);
    }
}
