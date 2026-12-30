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
package de.elamx.clt.plate;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Boundary.Ansatz;

/**
 *
 * @author Andreas Hauffe
 */
public class BucklingResult extends Result{
    
    /** Sinkt die Beullast mit mehr Termen um einen größeren Anteil, ist das Ergebnis unbrauchbar. */
    private static final double MAX_CHANGE = 0.05;

    private double[]     n_crit;
    private double       smallestPositiveEigenValue;
    private double       refinedEigenValue = Double.NaN;
    private int          refinedM;
    private int          refinedN;
    private Ansatz       refinedAnsatz;
    private double[]     eigenvalues_;
    private double[][][] eigenvectors_;
    
    public BucklingResult(CLT_Laminate laminate, BucklingInput input){
        super(laminate, input.copy());
    }

    public double[] getN_crit() {
        return n_crit;
    }

    protected void setN_crit(double[] n_crit) {
        this.n_crit = n_crit;
    }

    public double getSmallestPositiveEigenValue() {
        return smallestPositiveEigenValue;
    }

    public void setSmallestPositiveEigenValue(double smallestPositiveEigenValue) {
        this.smallestPositiveEigenValue = smallestPositiveEigenValue;
    }
    
    /**
     * Kleinster positiver Eigenwert mit {@link #getRefinedM} x {@link #getRefinedN}
     * Termen und {@link #getRefinedAnsatz} statt der Eingaben. Der Ritz-Ansatz nähert sich dem wahren Wert
     * von oben, dieser Wert ist also der bessere, aber noch nicht der wahre.
     *
     * @return NaN, wenn er nicht berechnet wurde
     */
    public double getRefinedEigenValue() {
        return refinedEigenValue;
    }

    public int getRefinedM() {
        return refinedM;
    }

    public int getRefinedN() {
        return refinedN;
    }

    /** Kann bei Balken-Eigenformen ein anderer sein als in den Eingaben. */
    public Ansatz getRefinedAnsatz() {
        return refinedAnsatz;
    }

    void setRefinedEigenValue(double refinedEigenValue, int m, int n, Ansatz ansatz) {
        this.refinedEigenValue = refinedEigenValue;
        refinedM = m;
        refinedN = n;
        refinedAnsatz = ansatz;
    }

    /**
     * Anteil, um den die Beullast bei der Nachrechnung sinkt. Der Fehler
     * des Ergebnisses ist mindestens so groß.
     *
     * @return NaN, wenn er nicht bekannt ist
     */
    public double getRefinementChange() {
        if (!(refinedEigenValue > 0.0 && smallestPositiveEigenValue > 0.0)) {
            return Double.NaN;
        }
        return Math.max(0.0, 1.0 - refinedEigenValue / smallestPositiveEigenValue);
    }

    /**
     * Die Terme reichen nicht: Bei der Nachrechnung sinkt die Beullast um mehr als 5 %
     * oder die Platte beult überhaupt erst.
     */
    public boolean isInaccurate() {
        return refinedEigenValue > 0.0 && !(refinedEigenValue >= (1.0 - MAX_CHANGE) * smallestPositiveEigenValue && smallestPositiveEigenValue > 0.0);
    }

    public void setEigenForms(double[] eigenvalues, double[][][] eigenvectors){
        eigenvalues_  = eigenvalues;
        eigenvectors_ = eigenvectors;
    }

    public double[] getEigenvalues_() {
        return eigenvalues_;
    }

    public double[][][] getEigenvectors_() {
        return eigenvectors_;
    }
}
