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
package de.elamx.clt.plate.Mechanical;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_Laminate.MassMoments;
import de.elamx.clt.plate.Boundary.Boundary;
import de.elamx.clt.plate.dmatrix.DMatrixService;

/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
/**
 * Diese Klasse stellt eine Platte für das Beulen einer Rechteckplatte dar. Hier
 * kann die globale Steifigkeitsmatrix gefüllt werden.
 *
 * @author Martin Rädel
 * @author Oliver Hennig
 * @author Andreas Hauffe
 */
public class Plate {

    private double width_ = 0.0; // Breite der Platte (Ausdehnung in x-Richtung)
    private double length_ = 0.0; // Länge der Platte (Ausdehnung in y-Richtung)

    /**
     * Erzeugt ein neues Plattenobjekt mit Länge und Breite.
     *
     * @param length Länge der Platte (Ausdehnung in x-Richtung)
     * @param width Breite der Platte (Ausdehnung in y-Richtung)
     */
    public Plate(double length, double width) {
        length_ = length;
        width_ = width;
    }

    /**
     * Setzen der Länge der Platte (Ausdehnung in x-Richtung).
     *
     * @param length Länge der Platte (Ausdehnung in x-Richtung)
     */
    public void setLength(double length) {
        length_ = length;
    }

    /**
     * Gibt die Länge der Platte (Ausdehnung in x-Richtung) zurück
     *
     * @return Länge der Platte (Ausdehnung in x-Richtung)
     */
    public double getLength() {
        return length_;
    }

    /**
     * Setzen der Breite der Platte (Ausdehnung in x-Richtung).
     *
     * @param width Breite der Platte (Ausdehnung in x-Richtung)
     */
    public void setWidth(double width) {
        width_ = width;
    }

    /**
     * Gibt die Breite der Platte (Ausdehnung in x-Richtung) zurück.
     *
     * @return Breite der Platte (Ausdehnung in x-Richtung)
     */
    public double getWidth() {
        return width_;
    }
    
    /**
     * Fügt die Eigenschaften der Platte der Steifigkeitsmatix basierend auf den
     * Randbedingungen hinzu. Dabei werden die Werte auf die entsprechenden Terme
     * addiert. Deshalb muss die Steifigkeitsmatrix am Anfang null gesetzt werden.
     * @param laminat Laminat der Platte
     * @param kmat Steifigkeitsmatrix (m*n x m*n)
     * @param m Anzahl der Terme für den Ritz-Ansatz in x-Richtung
     * @param n Anzahl der Terme für den Ritz-Ansatz in y-Richtung
     * @param dMatServ Objekt, das eine eventuell angepasst D-Matrix des Laminates für die Berechnung bereitstellt
     * @param bx Randbedingungsobjekt in x-Richtung
     * @param by Randbedingungsobjekt in y-Richtung
     */
    public void addStiffness(CLT_Laminate laminat, double[][] kmat, int m, int n, DMatrixService dMatServ, Boundary bx, Boundary by){

        // Hier wird die D-Matrix des Laminates gespeichert.
        // Gegebenenfalls Nutzung von D-Tilde anstelle von D Matrix
        double [][] dmat = dMatServ.getDMatrix(laminat);

        // Integrale in y-Richtung, i-Ansatz und p-Ansatz
        double[][] y00 = Boundary.getMatrix(n, by::IXX);
        double[][] y01 = Boundary.getMatrix(n, by::IXdX);
        double[][] y02 = Boundary.getMatrix(n, by::IXdX2);
        double[][] y11 = Boundary.getMatrix(n, by::IdXdX);
        double[][] y12 = Boundary.getMatrix(n, by::IdXdX2);
        double[][] y22 = Boundary.getMatrix(n, by::IdX2dX2);

        for (int pp = 0; pp < m; pp++){
            for (int ii = 0; ii < m; ii++){
                double x00 = bx.IXX(ii,pp);
                double x11 = bx.IdXdX(ii,pp);
                double x22 = bx.IdX2dX2(ii,pp);
                double x01 = bx.IXdX(ii,pp);
                double x10 = bx.IXdX(pp,ii);
                double x02 = bx.IXdX2(ii,pp);
                double x20 = bx.IXdX2(pp,ii);
                double x12 = bx.IdXdX2(ii,pp);
                double x21 = bx.IdXdX2(pp,ii);
                if (x00 == 0.0 && x11 == 0.0 && x22 == 0.0 && x01 == 0.0 && x10 == 0.0 && x02 == 0.0 && x20 == 0.0 && x12 == 0.0 && x21 == 0.0) {
                    continue;
                }
                for (int qq = 0; qq < n; qq++){
                    double[] row = kmat[pp*n + qq];
                    int l = ii*n;
                    for (int jj = 0; jj < n; jj++){
                        row[l + jj] += ( dmat[0][0]*(x22 * y00[jj][qq])
                                    +   dmat[0][1]*(x02 * y02[qq][jj] + x20 * y02[jj][qq])
                                    + 2*dmat[0][2]*(x12 * y01[qq][jj] + x21 * y01[jj][qq])
                                    +   dmat[1][1]*(x00 * y22[jj][qq])
                                    + 2*dmat[1][2]*(x10 * y12[jj][qq] + x01 * y12[qq][jj])
                                    + 4*dmat[2][2]*(x11 * y11[jj][qq]));
                    }
                }
            }
        }
    }
    
    public void addMass(CLT_Laminate laminat, double[][] mmat, int m, int n, Boundary bx, Boundary by){
        
        // I1 (nur bei unsymmetrischem Aufbau ungleich null) kommt im Modell nicht vor, da es keine Verschiebungen in der Ebene enthält.
        MassMoments mm = laminat.getMassMoments();
        
        double I0 = mm.getI0();
        double I2 = mm.getI2();
        
        int k = -1; // Laufvariable (1. Index) für die Steifigkeitsmatrix
        int l = -1; // Laufvariable (2. Index) für die Steifigkeitsmatrix
        for (int pp = 0; pp < m; pp++){
            for (int qq = 0; qq < n; qq++){
                k++;
                l=-1;
                for (int ii = 0; ii < m; ii++){
                    for (int jj = 0; jj < n; jj++){                        
                        l++;
                        mmat[k][l] -= (I0*bx.IXX(ii,pp)*by.IXX(jj,qq)
                                    +  I2*(bx.IdXdX(ii,pp)*by.IXX(jj,qq) + bx.IXX(ii,pp)*by.IdXdX(jj,qq)));
                    }
                }
            }
        }
    }
    
    public void addStiffnessAndMass(CLT_Laminate laminat, double[][] kmat, double[][] mmat, int m, int n, DMatrixService dMatServ, Boundary bx, Boundary by){
        addMass(laminat, mmat, m, n, bx, by);
        addStiffness(laminat, kmat, m, n, dMatServ, bx, by);
    }
}
