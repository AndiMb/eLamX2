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
package de.elamx.laminate.failure;

import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import org.openide.filesystems.FileObject;

/**
 * Kriterien nach Tsai und Hill. Sie unterscheiden sich nur im Vorzeichen des
 * Produkts der beiden Normalspannungen.
 *
 * @author Tim Dorau
 */
public abstract class TsaiHillCriterion extends Criterion {

    public TsaiHillCriterion(FileObject obj) {
        super(obj);
    }

    /** Anteil des Produkts der beiden Normalspannungen, wie es das Kriterium bewertet. */
    protected abstract double getInteraction(double F12, double sigmaPar, double sigmaNor);

    @Override
    public String getInputError(Material material) {
        String error = super.getInputError(material);
        for (int par = -1; par <= 1 && error == null; par += 2) {
            for (int nor = -1; nor <= 1 && error == null; nor += 2) {
                double rPar = par > 0 ? material.getRParTen() : material.getRParCom();
                double rNor = nor > 0 ? material.getRNorTen() : material.getRNorCom();
                double F12 = -1 / (2 * rPar * rPar);
                // Nur eine negative Kopplung kann die Vergleichsspannung aufheben
                if (getInteraction(F12, par, nor) < 0.0) {
                    error = getOpenSurfaceError(1 / (rPar * rPar), 1 / (rNor * rNor), F12);
                }
            }
        }
        return error;
    }

    @Override
    public ReserveFactor getReserveFactor(Material material, Layer l, StressStrainState sss) {
        double[] stresses = sss.getStress();
        ReserveFactor rf = new ReserveFactor();

        /** Berechnung der Koeffizienten der quadratischen Gleichung */
        double F1 = 0;
        double F2 = 0;
        double F11;
        double F22;
        double F12;
        double F66 = 1 / (material.getRShear() * material.getRShear());

        if (stresses[0] > 0) {
            F11 = 1 / (material.getRParTen() * material.getRParTen());
            F12 = -1 / (2 * material.getRParTen() * material.getRParTen());
        } else {
            F11  = 1 / (material.getRParCom() * material.getRParCom());
            F12 = -1 / (2 * material.getRParCom() * material.getRParCom());
        }

        if (stresses[1] > 0) {
            F22 = 1 / (material.getRNorTen() * material.getRNorTen());
        } else {
            F22 = 1 / (material.getRNorCom() * material.getRNorCom());
        }

        // Berechnung Reservefakto aus Failure Index über quadratische Gleichung
        double Q = F11 * stresses[0] * stresses[0];
        Q += getInteraction(F12, stresses[0], stresses[1]);
        Q += F22 * stresses[1] * stresses[1];
        Q += F66 * stresses[2] * stresses[2];

        double resFac = 1 / Math.sqrt(Q);

        rf.setMinimalReserveFactor(resFac);
        rf.setFailureName("Failure");
        rf.setFailureType(ReserveFactor.GENERAL_MATERIAL_FAILURE);

        if (Q == 0.0) {
            rf.setFailureName("");
            rf.setMinimalReserveFactor(Double.POSITIVE_INFINITY);
        } else {
            rf.setFailureName(getFailureText(rf.getFailureName()));
        }

        return rf;
    }
}
