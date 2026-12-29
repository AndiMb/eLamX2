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
import de.elamx.clt.CLT_Layer;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;

/**
 * Obere Schranke der Beullast für Laminate, von denen erst einige Lagen
 * feststehen.
 * <p>
 * Der Lastfaktor ist das Minimum von (Formänderungsenergie)/(Arbeit der Last)
 * über alle Ansatzfunktionen, für die die Last Arbeit leistet. Diese Arbeit
 * hängt nicht vom Laminat ab. Eine steifere Lage erhöht die Energie jeder
 * Verformung und kann den Lastfaktor daher nicht senken. Die offenen Lagen
 * erhalten deshalb ein Material, das für jede Dehnung mindestens so steif ist
 * wie das echte unter jedem erlaubten Winkel.
 */
final class BucklingBound {

    private static final int FREE_FREE = 3;
    private static final int SIMPLE_FREE = 5;

    private BucklingBound() {
    }

    static double calc(Laminat begin, int numberOfFurtherLayers, double[] angles, BucklingInput input) {
        if (begin.getLayers().isEmpty() || !input.getDMatrixService().growsWithLayerStiffness() || !isSupported(input)) {
            return Double.POSITIVE_INFINITY;
        }
        Laminat laminat = begin.getCopyWithoutListener(false);
        Layer pattern = begin.getLayers().get(0);
        DefaultMaterial stiffest = getStiffestMaterial(pattern, angles);
        if (stiffest == null) {
            return Double.POSITIVE_INFINITY;
        }
        for (int ii = 0; ii < numberOfFurtherLayers; ii++) {
            laminat.addLayer(new DataLayer("", "", stiffest, 0.0, pattern.getThickness()));
        }
        double bound = Buckling.calcSmallestPositiveEigenValue(new CLT_Laminate(laminat), input);
        return bound > 0.0 ? bound : Double.POSITIVE_INFINITY;
    }

    /** Ohne Starrkörperbewegung und mit Steifen, die nur versteifen. */
    private static boolean isSupported(BucklingInput input) {
        if (input.getBcx() == FREE_FREE || input.getBcx() == SIMPLE_FREE || input.getBcy() == FREE_FREE || input.getBcy() == SIMPLE_FREE) {
            return false;
        }
        for (StiffenerProperties s : input.getStiffenerProperties()) {
            // Die Kraft in der Steife hängt vom Laminat ab und damit auch die Arbeit der Last
            if (input.isStiffenerLoad() && s.getE() * s.getA() != 0.0) {
                return false;
            }
            if (!(s.getE() * s.getI() >= 0.0 && s.getG() * s.getJ() >= 0.0)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Mittelwert der Steifigkeit über alle Winkel und ihre Spiegelbilder, so
     * weit vergrößert, dass er jede einzelne übertrifft.
     *
     * @return {@code null}, wenn das Material nicht positiv definit ist
     */
    static DefaultMaterial getStiffestMaterial(Layer pattern, double[] angles) {
        double q11 = 0.0, q22 = 0.0, q12 = 0.0, q66 = 0.0;
        double[][][] qs = new double[angles.length][][];
        for (int ii = 0; ii < angles.length; ii++) {
            qs[ii] = new CLT_Layer(new DataLayer("", "", pattern.getMaterial(), angles[ii], pattern.getThickness())).getQMatGlobal();
            q11 += qs[ii][0][0] / angles.length;
            q22 += qs[ii][1][1] / angles.length;
            q12 += qs[ii][0][1] / angles.length;
            q66 += qs[ii][2][2] / angles.length;
        }
        if (!(q11 > 0.0 && q66 > 0.0 && q11 * q22 - q12 * q12 > 0.0)) {
            return null;
        }
        // Cholesky-Zerlegung des Mittelwerts, er hat keine 16- und 26-Glieder
        double l11 = Math.sqrt(q11);
        double l21 = q12 / l11;
        double l22 = Math.sqrt(q22 - l21 * l21);
        double l33 = Math.sqrt(q66);
        double factor = 0.0;
        for (double[][] q : qs) {
            // C = L^-1 Q L^-T; ihr größter Eigenwert ist der nötige Faktor
            double c11 = q[0][0] / (l11 * l11);
            double c12 = (q[0][1] - l21 * q[0][0] / l11) / (l11 * l22);
            double c22 = (q[1][1] - 2.0 * l21 * q[0][1] / l11 + l21 * l21 * q[0][0] / (l11 * l11)) / (l22 * l22);
            double c13 = q[0][2] / (l11 * l33);
            double c23 = (q[1][2] - l21 * q[0][2] / l11) / (l22 * l33);
            double c33 = q[2][2] / (l33 * l33);
            factor = Math.max(factor, getLargestEigenvalue(c11, c22, c33, c12, c13, c23));
        }
        factor *= 1.0 + 1.0E-9;
        q11 *= factor;
        q22 *= factor;
        q12 *= factor;
        q66 *= factor;
        return new DefaultMaterial("", "", q11 - q12 * q12 / q22, q22 - q12 * q12 / q11, q12 / q22, q66, 0.0, false);
    }

    /** Größter Eigenwert einer symmetrischen 3x3-Matrix. */
    private static double getLargestEigenvalue(double a11, double a22, double a33, double a12, double a13, double a23) {
        double mean = (a11 + a22 + a33) / 3.0;
        double b11 = a11 - mean, b22 = a22 - mean, b33 = a33 - mean;
        double p = Math.sqrt((b11 * b11 + b22 * b22 + b33 * b33 + 2.0 * (a12 * a12 + a13 * a13 + a23 * a23)) / 6.0);
        if (p == 0.0) {
            return mean;
        }
        double det = b11 * (b22 * b33 - a23 * a23) - a12 * (a12 * b33 - a23 * a13) + a13 * (a12 * a23 - b22 * a13);
        double r = Math.max(-1.0, Math.min(1.0, det / (2.0 * p * p * p)));
        return mean + 2.0 * p * Math.cos(Math.acos(r) / 3.0);
    }
}
