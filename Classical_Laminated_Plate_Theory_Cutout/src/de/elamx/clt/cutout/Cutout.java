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
package de.elamx.clt.cutout;

import de.elamx.clt.CLT_Laminate;
import de.elamx.mathtools.Complex;
import org.openide.util.NbBundle;

/**
 *
 * @author raedel
 */
public class Cutout {
    
    private static final int DEFAULT_WERTE = 721;                               // Voreinstellung für die Anzahl Werte über Lochwinkel
    private static final double MAX_RESIDUAL = 1.0E-6;                          // zulässige bezogene Restkraft senkrecht zum Lochrand
    
    public static int getNumWerte(){return DEFAULT_WERTE;}
    
    public static CutoutResult calc(CLT_Laminate laminat, CutoutInput input) {
        laminat.checkInput();
        CutoutGeometry geometry = input.getCutoutGeometry();
        if (!(geometry.getA() > 0.0 && geometry.getB() > 0.0 && Double.isFinite(geometry.getA()) && Double.isFinite(geometry.getB()))) {
            throw new ArithmeticException(NbBundle.getMessage(Cutout.class, "Cutout.error.dimensions"));
        }
        for (double load : input.getLoads()) {
            if (!Double.isFinite(load)) {
                throw new ArithmeticException(NbBundle.getMessage(Cutout.class, "Cutout.error.loads"));
            }
        }
        
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        // Konstanten
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        
        input.getCutoutGeometry().calcConstants();
        
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        // Berechnung
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        
        CutoutResult result = laminat.isSymmetric() ? calcSymmetric(laminat,input) : calcUnsymmetric(laminat,input);
        if (input.getNotch().isUsed()){result.setNotch(NotchStrength.calc(laminat,input));}
        return result;
    }
        
    private static CutoutResult calcSymmetric(CLT_Laminate laminat, CutoutInput input){
        
        double[] loads = input.getLoads();
        
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        // Werte a,b,p,q,s des Lochs fuer Kraft und Momente
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        
        SymHoleQuantitiesForce  hqf = new SymHoleQuantitiesForce( laminat, loads);
        SymHoleQuantitiesMoment hqm = new SymHoleQuantitiesMoment(laminat, loads, input.getCutoutGeometry());
        
        hqf.calc();
        hqm.calc();
        
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        // Stress Functions
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        
        //Stressfunctions Phi, Psi
        SymStressFunction funcN = new SymStressFunction(hqf, input.getCutoutGeometry());
        SymStressFunction funcM = new SymStressFunction(hqm, input.getCutoutGeometry());
        
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        // N's und M's berechnen
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        
        Complex[] s = hqf.gets();
        Complex[] p = hqm.getp();
        Complex[] q = hqm.getq();
        
        double angle, normal, sar, car;
        double h      = laminat.getTges();
        double vald   = h*h*h/6.0;
        int    values = input.getValues();                                      // Anzahl Werte über 360°-Winkel
        double deltaW = 360.0/(values-1);
        double[][] NM = new double[9][values];
        Complex[] phipsiN, phipsiM;
        
        for (int ii = 0; ii < values; ii++){
            
            angle   = ii*deltaW;
            phipsiN = funcN.calc(angle);
            phipsiM = funcM.calc(angle);
            
            // Richtung der Lochkante, nicht des Ortsvektors
            normal = Math.toRadians(input.getCutoutGeometry().getNormalAngle(angle));
            sar    = Math.sin(normal);
            car    = Math.cos(normal);
            
            NM[0][ii] = input.getCutoutGeometry().getAlpha(angle);                                                                                          //Alpha
            NM[1][ii] = loads[0] + (2.0*Complex.addmultiple(Complex.pow(s[0],2).multiply(phipsiN[0]), Complex.pow(s[1],2).multiply(phipsiN[1])).getRe())*h; //Nx
            NM[2][ii] = loads[1] + (2.0*Complex.addmultiple(phipsiN[0], phipsiN[1]).getRe())*h;                                                             //Ny
            NM[3][ii] = loads[2] - (2.0*Complex.addmultiple(s[0].multiply(phipsiN[0]), s[1].multiply(phipsiN[1])).getRe())*h;                               //Nxy
            NM[4][ii] = loads[3] - (p[0].multiply(phipsiM[0]).add(q[0].multiply(phipsiM[1]))).getRe()*vald;                                                 //Mx
            NM[5][ii] = loads[4] - (p[1].multiply(phipsiM[0]).add(q[1].multiply(phipsiM[1]))).getRe()*vald;                                                 //My
            NM[6][ii] = loads[5] - (p[2].multiply(phipsiM[0]).add(q[2].multiply(phipsiM[1]))).getRe()*vald;                                                 //Mxy
            NM[7][ii] = NM[1][ii]*sar*sar+NM[2][ii]*car*car-2.0*NM[3][ii]*sar*car;                                                                          //Ntheta (N längs der Lochkante)
            NM[8][ii] = NM[4][ii]*sar*sar+NM[5][ii]*car*car-2.0*NM[6][ii]*sar*car;                                                                          //Mtheta (M längs der Lochkante)
        }
        
        return new CutoutResult(laminat, input, NM);
    }
    
    private static CutoutResult calcUnsymmetric(CLT_Laminate laminat, CutoutInput input){
        
        double[] loads = input.getLoads();
        
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        // Werte a,b,p,q,s des Lochs fuer Kraft und Momente
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        
        UnsymHoleQuantities[] hqs = UnsymHoleQuantities.create(laminat);
        
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        // Potentiale
        //~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~~
        
        //Stressfunctions Phi, Psi
        Complex[][][] pots = new Complex[hqs.length][][];
        for (int kk = 0; kk < hqs.length; kk++){
            pots[kk] = new UnsymPotentials(hqs[kk], input.getCutoutGeometry(), loads, input.getValues()).getPotential();
        }

        //9. N, M berechnen
        int    values = input.getValues();                                      // Anzahl Werte über 360°-Winkel
        double deltaW = 360.0/(values-1);
        double[][] NM = new double[9][values];
        double angle, normal, sar, car;
        
        double residual = 0.0;
        double maxForce = 0.0;
        
        //(16)
        for (int ii = 0; ii < values; ii++){
            angle = ii*deltaW;
            
            // Richtung der Lochkante, nicht des Ortsvektors
            normal = Math.toRadians(input.getCutoutGeometry().getNormalAngle(angle));
            sar    = Math.sin(normal);
            car    = Math.cos(normal);
            
            NM[0][ii] = input.getCutoutGeometry().getAlpha(angle);
            for (int kk = 0; kk < hqs.length; kk++){
                for (int jj = 0; jj < 4; jj++){
                    Complex pot = pots[kk][jj][ii].multiply(2.0/hqs.length);
                    NM[1][ii] += hqs[kk].getc()[jj].multiply(pot).getRe();  //Nx
                    NM[2][ii] += hqs[kk].getd()[jj].multiply(pot).getRe();  //Ny
                    NM[3][ii] += hqs[kk].gete()[jj].multiply(pot).getRe();  //Nxy
                    NM[4][ii] += hqs[kk].getf()[jj].multiply(pot).getRe();  //Mx
                    NM[5][ii] += hqs[kk].getg()[jj].multiply(pot).getRe();  //My
                    NM[6][ii] += hqs[kk].geth()[jj].multiply(pot).getRe();  //Mxy
                }
            }

            NM[7][ii] = NM[1][ii]*sar*sar + NM[2][ii]*car*car - 2*NM[3][ii]*sar*car;  //Ntheta (N längs der Lochkante)
            // freier Rand: Kraft senkrecht zur Lochkante muss verschwinden
            residual = Math.max(residual, Math.hypot(NM[1][ii]*car + NM[3][ii]*sar, NM[3][ii]*car + NM[2][ii]*sar));
            maxForce = Math.max(maxForce, Math.abs(NM[7][ii]));
            NM[8][ii] = NM[4][ii]*sar*sar + NM[5][ii]*car*car - 2*NM[6][ii]*sar*car;  //Mtheta (M längs der Lochkante)
        }
        
        for (int ii = 0; ii < 3; ii++){                                         // auch bei reiner Momentenlast ein sinnvoller Bezug
            maxForce = Math.max(maxForce, Math.abs(loads[ii+3])/laminat.getTges());
        }
        if (!(residual <= MAX_RESIDUAL*maxForce)){                              // auch bei NaN
            throw new ArithmeticException(NbBundle.getMessage(Cutout.class, "Cutout.error.boundary"));
        }
        
        return new CutoutResult(laminat, input, NM);
    }
    
}
