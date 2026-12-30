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
import de.elamx.clt.plate.Boundary.Boundary;
import de.elamx.clt.plate.Boundary.PlateBoundaries;
import de.elamx.clt.plate.Mechanical.InplaneLoad;
import de.elamx.clt.plate.Mechanical.Plate;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plate.Stiffener.Stiffener;
import de.elamx.clt.plate.Stiffener.Stiffenerx;
import de.elamx.clt.plate.Stiffener.Stiffenery;
import de.elamx.mathtools.MatrixTools;

/**
 * Diese Klasse enthält die statische Methode calc. Damit kann das Beulproblem
 * für eine Rechteckplatte unter verschiedenen Randbedingungen gelöst werden.
 * Sie wird in eLamX mit dem Berechnungsbutton gestartet werden. Innerhalb der
 * calc-Methode werden die Steifigkeitsmatrix und die geometrische
 * Streifigkeitsmatrix belegt. Anschließend wird das Eigenwertproblem mit einem
 * internen Eigenwertrechner gelöst. Es werden alle Eigenwerte m*n und deren
 * Eigenformen bestimmt. Die Ergebnisse werden im DataMemory gespeichert.
 *
 * @author Martin Rädel
 * @author Andreas Hauffe
 * @author Markus Herrich
 */
public class Buckling {

    /**
     * Wie {@link #calc}, rechnet aber den kleinsten positiven Eigenwert mit
     * doppelt so vielen Termen nach, bei Balken-Eigenformen auch mit
     * Legendre-Polynomen. Jeder Ansatz liefert eine obere Schranke, deshalb gilt
     * der kleinere Wert. Der Unterschied zeigt, wie genau das Ergebnis ist, siehe
     * {@link BucklingResult#getRefinedEigenValue}.
     */
    public static BucklingResult calcWithAccuracy(CLT_Laminate laminat, BucklingInput input) {
        BucklingResult result = calc(laminat, input);
        int m = Math.max(input.getM(), Math.min(2 * input.getM(), input.getAnsatz().getMaxTerms(input.getBcx())));
        int n = Math.max(input.getN(), Math.min(2 * input.getN(), input.getAnsatz().getMaxTerms(input.getBcy())));
        if (m > input.getM() || n > input.getN()) {
            refine(result, laminat, input, m, n);
        }
        if (input.getAnsatz() == Ansatz.BEAM) {
            BucklingInput legendre = (BucklingInput) input.copy();
            legendre.setAnsatz(Ansatz.LEGENDRE);
            refine(result, laminat, legendre, Ansatz.LEGENDRE.getDefaultTerms(), Ansatz.LEGENDRE.getDefaultTerms());
        }
        return result;
    }

    private static void refine(BucklingResult result, CLT_Laminate laminat, BucklingInput input, int m, int n) {
        try {
            double eigenValue = calcSmallestPositiveEigenValue(laminat, input, m, n);
            double before = result.getRefinedEigenValue();
            if (Double.isNaN(before) || eigenValue > 0.0 && !(before > 0.0 && before <= eigenValue)) {
                result.setRefinedEigenValue(eigenValue, m, n, input.getAnsatz());
            }
        } catch (ArithmeticException ex) {
            // Das eigentliche Ergebnis gilt trotzdem, nur seine Genauigkeit bleibt offen
        }
    }

    /**
     * Nur der kleinste positive Eigenwert, ohne Eigenformen. Das geht viel
     * schneller als {@link #calc}.
     *
     * @return NaN, wenn es keinen positiven Eigenwert gibt
     * @throws ArithmeticException wie {@link #calc}
     */
    static double calcSmallestPositiveEigenValue(CLT_Laminate laminat, BucklingInput input) {
        return calcSmallestPositiveEigenValue(laminat, input, input.getM(), input.getN());
    }

    private static double calcSmallestPositiveEigenValue(CLT_Laminate laminat, BucklingInput input, int m, int n) {
        double[][] kmat = new double[m * n][m * n];
        double[][] kgmat = new double[m * n][m * n];
        RitzBlocks blocks = fillMatrices(laminat, input, m, n, kmat, kgmat);
        return blocks.getSmallestPositiveEigenValue(kgmat, kmat);
    }

    /**
     * Diese Methode berechnet für die gegebenen Daten die Eigenwerte und
     * Eigenformen Alle Ergebnisse werden im DataMemory (m, n, Eigenwerte,
     * Eigenvektoren, Randbedingungen) gespeichert und können von da verwendet
     * werden.
     *
     * @param laminat Das betrachtete Laminat
     * @param input Eingabegrößen
     * @return Ergebnisse der Beulberechnung
     * 
     */
    public static BucklingResult calc(CLT_Laminate laminat, BucklingInput input) {
        RitzBlocks.checkInput(laminat, input);

        BucklingResult result = new BucklingResult(laminat, input);

        // Anzahl der Ansatzterme in x- und y-Richtung
        int m_ = input.getM();
        int n_ = input.getN();

        // Initialisierung der Matrizen
        // Achtung: An dieser Stelle wäre in anderen Programmiersprachen ein Nullsetzen
        // der Matrixeinträge notwendig. Java macht dies intern automatrisch.
        double[][] kmat = new double[m_ * n_][m_ * n_]; // Steifigkeitsmatrix
        double[][] kgmat = new double[m_ * n_][m_ * n_]; // geometrische Steifigkeitsmatrix

        RitzBlocks blocks = fillMatrices(laminat, input, m_, n_, kmat, kgmat);

        // Initialiesierung des Eigenvektorfeldes
        // m und n werden unabhängig gespeichert, da dies für die 3D-Darstellung
        // Vorteile bringt
        int number = m_ * n_;
        double[][][] eigenvecs = new double[number][m_][n_];

        // Eigener Eigenwertlöser
        double[] eigenvalues = blocks.getEigenValues(kgmat, kmat, eigenvecs);

        // kleinsten positiven eigenwert aus array suchen
        // initialisieren mit erstem eigenwert
        if ((m_ * n_) > 0) {
            double eigvalcrit = eigenvalues[0];
            //System.out.println(eigvalcrit);
            // kleinsten positiven eigenwert aus array suchen
            // Eigenwerte kommen betragsmäßig sortiert aus eigenvaluesCalc
            // Suche nach erstem positiven Eigenwert
            for (int ii = 0; ii < eigenvalues.length; ii++) {
                if (eigenvalues[ii] >= 0) {
                    eigvalcrit = eigenvalues[ii];
                    break;
                }
            }
            
            double[] nveccrit = new double[3];

            nveccrit[0] = eigvalcrit * input.getNx();
            nveccrit[1] = eigvalcrit * input.getNy();
            nveccrit[2] = eigvalcrit * input.getNxy();

            result.setN_crit(nveccrit);
            result.setSmallestPositiveEigenValue(eigvalcrit);
        }

        result.setEigenForms(eigenvalues, eigenvecs);
        
        return result;
    }

    /** Belegt die Steifigkeitsmatrix und die geometrische Steifigkeitsmatrix für m_ x n_ Terme. */
    private static RitzBlocks fillMatrices(CLT_Laminate laminat, BucklingInput input, int m_, int n_, double[][] kmat, double[][] kgmat) {
        RitzBlocks.checkInput(laminat, input);

        double length = input.getLength();
        double width = input.getWidth();

        // create new object plate with geometric dimensions
        Plate plate_ = new Plate(length, width);

        // create new object load with in-plane loads
        InplaneLoad load_ = new InplaneLoad(input.getNx(), input.getNy(), input.getNxy());

        PlateBoundaries boundaries = RitzBlocks.createSupported(input, m_, n_);
        Boundary bx = boundaries.x();
        Boundary by = boundaries.y();

        // Aufruf der Methoden add für Platte, Last zum Füllen von Kmat und Kgmat
        plate_.addStiffness(laminat, kmat, m_, n_, input.getDMatrixService(), bx, by); // fill stiffness matrix from Plate.class
        load_.add(kgmat, m_, n_, bx, by);                  // fill geometric stiffness matrix from Load.class

        
        double[] strain = input.isStiffenerLoad() ? getStrain(laminat, input) : null;
        for (StiffenerProperties s : input.getStiffenerProperties()) {
            Stiffener stiff;
            switch(s.getDirection()){
                case StiffenerProperties.X_DIRECTION:
                    stiff = new Stiffenerx(s, s.getPosition()); break;
                case StiffenerProperties.Y_DIRECTION:
                    stiff = new Stiffenery(s, s.getPosition()); break;
                default:
                    stiff = new Stiffenerx(s, s.getPosition()); break;
            }
            stiff.addStiffness(kmat, m_, n_, bx, by);
            if (strain != null && s.getE() * s.getA() != 0.0) {
                double force = s.getE() * s.getA() * strain[s.getDirection() == StiffenerProperties.Y_DIRECTION ? 1 : 0];
                stiff.addLoad(kgmat, force, m_, n_, bx, by);
            }
        }
        return new RitzBlocks(input, boundaries, m_, n_);
    }

    /** Dehnungen der ebenen Platte unter nx, ny und nxy. */
    private static double[] getStrain(CLT_Laminate laminat, BucklingInput input) {
        return MatrixTools.MatVecMult(MatrixTools.getInverse(laminat.getAMatrix()), new double[]{input.getNx(), input.getNy(), input.getNxy()});
    }
}
