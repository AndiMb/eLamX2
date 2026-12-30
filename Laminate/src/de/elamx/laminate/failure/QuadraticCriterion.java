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
import de.view3d.scene.Mesh;
import de.view3d.scene.Transform;
import de.view3d.scene.Vector3;
import org.openide.filesystems.FileObject;
import org.openide.util.NbBundle;

/**
 * Kriterien, deren Versagenskörper ein Ellipsoid durch die fünf Festigkeiten
 * ist (Tsai-Wu, Hoffman). Sie unterscheiden sich nur im Beiwert F12.
 *
 * @author Andreas Hauffe
 */
public abstract class QuadraticCriterion extends Criterion {

    public QuadraticCriterion(FileObject obj) {
        super(obj);
    }

    /** Beiwert für das Produkt der beiden Normalspannungen. */
    protected abstract double getF12(Material material);

    /** F12 aus dem normierten Beiwert f12*. */
    protected static double getNormalizedF12(Material material, double f12star) {
        double F11 = 1 / (material.getRParTen() * material.getRParCom());
        double F22 = 1 / (material.getRNorTen() * material.getRNorCom());
        return f12star * Math.sqrt(F11 * F22);
    }

    /** F12 aus der gleichachsigen Festigkeit: sigma_1 = sigma_2 = sig_biax ergibt Versagen. */
    protected static double getBiaxialF12(Material material, double sig_biax) {
        double F1 = 1 / material.getRParTen() - 1 / material.getRParCom();
        double F2 = 1 / material.getRNorTen() - 1 / material.getRNorCom();
        double F11 = 1 / (material.getRParTen() * material.getRParCom());
        double F22 = 1 / (material.getRNorTen() * material.getRNorCom());
        return (1 - (F1 + F2) * sig_biax - (F11 + F22) * sig_biax * sig_biax) / (2 * sig_biax * sig_biax);
    }

    /**
     * Nur mit |F12| &lt; sqrt(F11*F22) ist der Versagenskörper geschlossen.
     *
     * @return Meldung oder {@code null}, wenn die gleichachsige Festigkeit möglich ist
     */
    protected static String getBiaxialError(Material material, double sig_biax) {
        if (Math.abs(getBiaxialF12(material, sig_biax)) < getNormalizedF12(material, 1.0)) {
            return null;
        }
        return NbBundle.getMessage(QuadraticCriterion.class, "Criterion.invalidF12", sig_biax);
    }

    @Override
    public String getInputError(Material material) {
        String error = super.getInputError(material);
        return error != null ? error : getF12Error(material);
    }

    /** Fehlertext, wenn mit dem F12 dieses Kriteriums der Versagenskörper offen ist, sonst {@code null}. */
    protected String getF12Error(Material material) {
        return getOpenSurfaceError(1 / (material.getRParTen() * material.getRParCom()), 1 / (material.getRNorTen() * material.getRNorCom()), getF12(material));
    }

    @Override
    public ReserveFactor getReserveFactor(Material material, Layer l, StressStrainState sss) {
        double[] stresses = sss.getStress();
        ReserveFactor rf = new ReserveFactor();

        double F1 = 1 / material.getRParTen() - 1 / material.getRParCom();
        double F2 = 1 / material.getRNorTen() - 1 / material.getRNorCom();
        double F11 = 1 / (material.getRParTen() * material.getRParCom());
        double F22 = 1 / (material.getRNorTen() * material.getRNorCom());
        double F12 = getF12(material);
        double F66 = 1 / (material.getRShear() * material.getRShear());

        double Q = F11 * stresses[0] * stresses[0];
        Q += 2.0 * F12 * stresses[0] * stresses[1];
        Q += F22 * stresses[1] * stresses[1];
        Q += F66 * stresses[2] * stresses[2];

        double L = F1 * stresses[0] + F2 * stresses[1];

        double resFac = (Math.sqrt(L * L + 4.0 * Q) - L) / (2.0 * Q);

        rf.setMinimalReserveFactor(resFac);
        rf.setFailureName("Failure");
        rf.setFailureType(ReserveFactor.GENERAL_MATERIAL_FAILURE);

        if (Q == 0.0 && L == 0.0) {
            rf.setFailureName("");
            rf.setMinimalReserveFactor(Double.POSITIVE_INFINITY);
        } else {
            rf.setFailureName(getFailureText(rf.getFailureName()));
        }

        return rf;
    }

    @Override
    public Mesh getAsMesh(Material material, double quality) {

        /* Allgemeine Bemerkungen:
         * Der Ellipsiod wird zunächst als Kugel aufgebaut, da sich für diese
         * einfacher ein strukturiertes Netz erzeugen läßt. Dann wird eine
         * Transformation der Kugel zum Ellipsoiden mit den entsprechenden
         * Halbachsen vorgenommen. Zum Schluss wird der Körper um die z-Achse
         * gedreht.
         */

        // Berechnen der Festigkeitsparameter des Kriteriums aus den Festigkeiten
        double F1 = 1 / material.getRParTen() - 1 / material.getRParCom();
        double F2 = 1 / material.getRNorTen() - 1 / material.getRNorCom();
        double F11 = 1 / (material.getRParTen() * material.getRParCom());
        double F22 = 1 / (material.getRNorTen() * material.getRNorCom());
        double F12 = getF12(material);
        double F66 = 1 / (material.getRShear() * material.getRShear());

        int numPoints_phi = (int) (quality * 25);                        // Anzahl der Punkte in phi-Richtung
        int numPoints_teta = 2 * numPoints_phi;           // Anzahl der Punkte in theta-Richtung

        double delta_phi = 2 * Math.PI / numPoints_phi;    // Winkelabstaende
        double delta_teta = Math.PI / numPoints_teta;

        /* Ab hier erfolgt die Transformation.
         * Diese wurde von Markus Herrich (Numerische Mathematik) im Rahmen
         * eines Industriepraktikums im August 2008 am Lehrstuhl für
         * Luftfahrzeugtechnik erstellt. Eine Dokumentation ist am
         * Lehrstuhl erhältlich.
         */
        // Berechnen eines Hilfsvektors
        Vector3 m = new Vector3(F1 / 2.0, F2 / 2.0, 0);

        // Berechnen des Mittelpunktes im globalen Koordinatensystem
        double s2 = (F12 * F1 - F11 * F2) / (2.0 * F11 * F22 - 2.0 * F12 * F12);
        Vector3 s = new Vector3(-(F1 + 2.0 * F12 * s2) / (2.0 * F11), s2, 0);

        double mts = m.dot(s);

        double temp1 = (F11 + F22) / 2.0;
        double temp2 = Math.sqrt(F12 * F12 + (F11 - F22) * (F11 - F22) / 4.0);

        // Berechnen der Eigenwerte
        double lambda1 = temp1 + temp2;
        double lambda2 = temp1 - temp2;
        double lambda3 = F66;

        // Berechnen der Halbachsen des Ellipsoiden
        double halfA = Math.sqrt((1 - mts) / lambda1);
        double halfB = Math.sqrt((1 - mts) / lambda2);
        double halfC = Math.sqrt((1 - mts) / lambda3);

        // Berechen des Drehwinkels um die z-Achse
        double alpha = Math.PI / 2.0;
        if (F12 != 0.0) {
            alpha = -Math.signum(F12) * Math.asin(1.0 / Math.sqrt(1.0 + (F11 - lambda2) * (F11 - lambda2) / F12 / F12));
        }

        // Kugel drehen (Pole in x-Richtung, dort ist der Ellipsoid am längsten), zum
        // Ellipsoiden skalieren, um die z-Achse drehen und verschieben
        Transform trans3D = Transform.translation(s.x(), s.y(), s.z())
                .multiply(Transform.rotationZ(-alpha))
                .multiply(Transform.scale(halfA, halfB, halfC))
                .multiply(Transform.rotationX(Math.PI / 2.0));

        Vector3[][] points = new Vector3[numPoints_teta + 1][numPoints_phi + 1];
        Vector3[][] vectors = new Vector3[numPoints_teta + 1][numPoints_phi + 1];
        double x, y, z, temp;
        double xnor, ynor, znor;
        for (int ii = 0; ii <= numPoints_teta; ii++) {

            z = Math.cos(delta_teta * ii);
            temp = Math.sin(delta_teta * ii);

            for (int jj = 0; jj <= numPoints_phi; jj++) {
                x = temp * Math.cos(delta_phi * jj);
                y = temp * Math.sin(delta_phi * jj);
                points[ii][jj] = new Vector3((float) x, (float) y, (float) z);
                points[ii][jj] = trans3D.apply(points[ii][jj]);
                xnor = 2 * F11 * points[ii][jj].x() + 2 * F12 * points[ii][jj].y() + F1;
                ynor = 2 * F22 * points[ii][jj].y() + 2 * F12 * points[ii][jj].x() + F2;
                znor = 2 * F66 * points[ii][jj].z();
                vectors[ii][jj] = new Vector3((float) xnor, (float) ynor, (float) znor);
                vectors[ii][jj] = vectors[ii][jj].normalize();
            }
        }

        int numPoints = (numPoints_phi + 1) * (numPoints_teta + 1) * 4;  // Anzahl der Punkte für die Vernetzung
        Vector3[] vertices = new Vector3[numPoints];
        Vector3[] normals  = new Vector3[numPoints];



        /* Aufbauen des Netzen und Setzen der Flächennormalen an jedem Punkt.
         * Die Normalen sind für die Beleuchtung wichtig. Vorder- und Rückseite
         * der Elemente wird aber über die Reihenfolge der gegebenen Punkte definiert.
         */
        for (int jj = 0; jj < numPoints_phi; jj++) {
            for (int ii = 0; ii < numPoints_teta; ii++) {

                vertices[(ii + jj * numPoints_teta) * 4] = points[ii][jj];
                normals[(ii + jj * numPoints_teta) * 4] = vectors[ii][jj];

                vertices[(ii + jj * numPoints_teta) * 4 + 1] = points[ii + 1][jj];
                normals[(ii + jj * numPoints_teta) * 4 + 1] = vectors[ii + 1][jj];

                vertices[(ii + jj * numPoints_teta) * 4 + 2] = points[ii + 1][jj + 1];
                normals[(ii + jj * numPoints_teta) * 4 + 2] = vectors[ii + 1][jj + 1];

                vertices[(ii + jj * numPoints_teta) * 4 + 3] = points[ii][jj + 1];
                normals[(ii + jj * numPoints_teta) * 4 + 3] = vectors[ii][jj + 1];
            }
        }

        Mesh mesh = new Mesh(vertices);
        mesh.setNormals(normals);

        return mesh;
    }
}
