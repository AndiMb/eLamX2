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
package de.elamx.laminate.failure;

import de.view3d.scene.Vector3;
import de.view3d.scene.Mesh;
import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.elamx.mathtools.MatrixTools;
import java.awt.Color;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Supplier;
import org.openide.filesystems.FileObject;
import org.openide.util.NbBundle;

/**
 * Diese abstrakte Klasse stellt das Standardobjekt für ein Kriterium dar.
 *
 * @author Andreas Hauffe - TU-Dresden - 10.11.2008
 */
public abstract class Criterion {

    private static final Set<Strength> ALL_STRENGTHS = Collections.unmodifiableSet(EnumSet.allOf(Strength.class));

    /** Bis zu diesem Anteil der größten Spannung der Lage kann eine Spannung ein Rundungsfehler sein */
    private static final double ROUNDING = 1.0e-9;

    private String displayName;
    private String description;
    private Color color;

    public Criterion(FileObject obj) {
        setDisplayName((String) obj.getAttribute("displayName"));
        setDescription((String) obj.getAttribute("description"));

        float r = Float.parseFloat((String) obj.getAttribute("color.r"));
        float g = Float.parseFloat((String) obj.getAttribute("color.g"));
        float b = Float.parseFloat((String) obj.getAttribute("color.b"));

        setColor(new Color(r, g, b));
    }

    public abstract ReserveFactor getReserveFactor(Material material, Layer layer, StressStrainState stressStateState);

    /**
     * Liefert die Festigkeiten, die das Kriterium verwendet. Fehlt eine davon,
     * gibt es keinen Reservefaktor.
     */
    protected Set<Strength> getRequiredStrengths() {
        return ALL_STRENGTHS;
    }

    /**
     * Prüft, ob das Kriterium mit den Werten des Materials rechnen kann.
     *
     * @return Meldung für den Nutzer oder {@code null}, wenn alles in Ordnung ist
     */
    public String getInputError(Material material) {
        StringBuilder missing = null;
        for (Strength strength : getRequiredStrengths()) {
            if (!(strength.get(material) > 0.0)) {
                missing = missing == null ? new StringBuilder() : missing.append(", ");
                missing.append(strength.getDisplayName());
            }
        }
        return missing == null ? null : NbBundle.getMessage(Criterion.class, "Criterion.missingStrength", missing);
    }

    /**
     * Wie {@link #getReserveFactor}, prüft aber vorher das Material. Ist es für
     * das Kriterium unvollständig, ist der Reservefaktor NaN und der Name des
     * Versagens die Meldung.
     */
    public final ReserveFactor getCheckedReserveFactor(Material material, Layer layer, StressStrainState stressStateState) {
        String error = getInputError(material);
        if (error != null) {
            return new ReserveFactor(error, Double.NaN);
        }
        return check(() -> getStableReserveFactor(material, layer, stressStateState));
    }

    /**
     * Wie {@link #getReserveFactor}, aber unabhängig von Rundungsfehlern. Viele
     * Kriterien haben für Zug und Druck eigene Formeln, die sich bei 0 nicht
     * treffen: Ist eine Normalspannung 0 oder nur ein Rundungsfehler, gelten
     * beide und der kleinere Reservefaktor zählt. Schub in dieser Größe ist 0.
     */
    final ReserveFactor getStableReserveFactor(Material material, Layer layer, StressStrainState state) {
        double[] stress = state.getStress();
        double limit = ROUNDING * Math.max(Math.abs(stress[0]), Math.max(Math.abs(stress[1]), Math.abs(stress[2])));
        boolean parallel = Math.abs(stress[0]) <= limit;
        boolean normal = Math.abs(stress[1]) <= limit;
        double shear = Math.abs(stress[2]) <= limit ? 0.0 : stress[2];
        ReserveFactor result = getReserveFactor(material, layer,
                shear == stress[2] ? state : new StressStrainState(new double[]{stress[0], stress[1], shear}, state.getStrain()));
        if (!(limit > 0.0) || !(parallel || normal)) {
            return result;
        }
        for (int ii = 0; ii < 4; ii++) {
            double signParallel = (ii & 1) == 0 ? 1.0 : -1.0;
            double signNormal = (ii & 2) == 0 ? 1.0 : -1.0;
            if ((!parallel && signParallel < 0.0) || (!normal && signNormal < 0.0)) {
                continue;
            }
            // Erst der zweite Wert zeigt, dass es an der Formel liegt und nicht an der Größe der kleinen Spannung
            ReserveFactor[] side = new ReserveFactor[2];
            for (int jj = 0; jj < 2 && (jj == 0 || isBelow(side[0], result)); jj++) {
                double small = jj == 0 ? limit : 1.0e-3 * limit;
                side[jj] = getReserveFactor(material, layer, new StressStrainState(new double[]{
                    parallel ? signParallel * small : stress[0], normal ? signNormal * small : stress[1], shear}, state.getStrain()));
            }
            if (side[1] != null && isBelow(side[1], result) && side[1].getMinimalReserveFactor() < 1.01 * side[0].getMinimalReserveFactor()) {
                result = side[1];
            }
        }
        return result;
    }

    private static boolean isBelow(ReserveFactor factor, ReserveFactor other) {
        double value = factor.getMinimalReserveFactor();
        return value >= 0.0 && value < (1.0 - 1.0e-6) * other.getMinimalReserveFactor();
    }

    private static ReserveFactor check(Supplier<ReserveFactor> calculation) {
        ReserveFactor result;
        try {
            result = calculation.get();
        } catch (ArithmeticException ex) {
            return new ReserveFactor(getNotDefinedText(), Double.NaN);
        }
        // Lieber kein Ergebnis als ein falsches: NaN und negative Werte gelten sonst je nach Vergleich als „hält“
        return result.getMinimalReserveFactor() >= 0.0 ? result : new ReserveFactor(getNotDefinedText(), Double.NaN);
    }

    private static String getNotDefinedText() {
        return NbBundle.getMessage(Criterion.class, "Criterion.notDefined");
    }

    /**
     * Prüft den Zusatzwert eines Werkstoffs, mit dem das Kriterium rechnet.
     *
     * @param zeroAllowed ob auch 0 zulässig ist
     * @return Fehlertext oder {@code null}
     */
    protected static String getParameterError(Material material, String key, boolean zeroAllowed) {
        double value = material.getAdditionalValue(key);
        if (value > 0.0 || (zeroAllowed && value == 0.0)) {
            return null;
        }
        return NbBundle.getMessage(Criterion.class, zeroAllowed ? "Criterion.negativeParameter" : "Criterion.invalidParameter",
                material.getAdditionalValueDisplayName(key), value);
    }

    /**
     * Prüft, ob F11*s1² + 2*F12*s1*s2 + F22*s2² für alle Spannungen positiv ist.
     * Sonst ist der Versagenskörper offen und es gibt Spannungen ohne oder mit
     * negativem Reservefaktor.
     *
     * @return Fehlertext oder {@code null}
     */
    protected static String getOpenSurfaceError(double F11, double F22, double F12) {
        return F12 * F12 < F11 * F22 ? null : NbBundle.getMessage(Criterion.class, "Criterion.openSurface");
    }

    /**
     * Wie {@link #getCheckedReserveFactor(Material, Layer, StressStrainState)},
     * der Reservefaktor bezieht sich aber nur auf den veränderlichen Anteil: Er
     * ist das kleinste λ &gt;= 0, bei dem der Zustand konstant + λ * veränderlich
     * den Reservefaktor 1 erreicht. Versagt die Lage schon unter dem konstanten
     * Anteil, ist er 0; versagt sie bei keinem λ, ist er unendlich. Name und Art
     * des Versagens gehören zum Zustand an der Grenze. Zur Genauigkeit siehe
     * {@link LoadFactorSearch}.
     */
    public final ReserveFactor getCheckedReserveFactor(Material material, Layer layer, StressStrainState constant, StressStrainState variable) {
        String error = getInputError(material);
        if (error != null) {
            return new ReserveFactor(error, Double.NaN);
        }
        return check(() -> new LoadFactorSearch(this, material, layer, constant, variable).find());
    }

    public String getDescription() {
        return description;
    }

    private void setDescription(String description) {
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    private void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Color getColor() {
        return color;
    }

    private void setColor(Color color) {
        this.color = color;
    }

    /** Übersetzt den Namen des Versagens, die Texte stehen beim Kriterium selbst. */
    protected String getFailureText(String failureName) {
        return NbBundle.getMessage(getClass(), getClass().getSimpleName() + "." + failureName);
    }

    /**
     * Entscheidet zwischen Faser- und Matrixversagen. Kommt der Schub in beiden
     * Bedingungen vor, sind die Reservefaktoren bei reinem Schub gleich; er
     * zerstört die Matrix.
     */
    protected static boolean isMatrixFailure(double rfMatrix, double rfFibre, double shear) {
        return rfMatrix < rfFibre || (rfMatrix == rfFibre && shear != 0.0);
    }

    @Override
    public String toString() {
        return getDisplayName();
    }

    public Mesh getAsMesh(Material material, double quality) {

        int numPoints_phi = (int) (quality * 30);         // Anzahl der Punkte in phi-Richtung
        int numPoints_theta = 2 * numPoints_phi;           // Anzahl der Punkte in theta-Richtung

        double detlaTheta = Math.PI / (numPoints_theta - 1);
        double deltaPhi = 2.0 * Math.PI / (numPoints_phi - 1);
        
        double scaleX = (material.getRParTen() + material.getRParCom()) / 2.0;
        double scaleYZ = (material.getRNorTen() + material.getRNorCom() + material.getRShear()) / 3.0;
        double transX = (material.getRParTen() - material.getRParCom()) / 2.0;
        
        double nu21 = material.getNue21();

        double temp = 1.0 / (1.0 - material.getNue12() * nu21);
        
        double[][] Qlok = new double[3][3];

        Qlok[0][0] = temp * material.getEpar();
        Qlok[0][1] = temp * material.getEpar() * nu21;
        Qlok[0][2] = 0.0;
        Qlok[1][0] = Qlok[0][1];
        Qlok[1][1] = temp * material.getEnor();
        Qlok[1][2] = 0.0;
        Qlok[2][0] = 0.0;
        Qlok[2][1] = 0.0;
        Qlok[2][2] = material.getG();
        
        double[][] Slok = MatrixTools.getInverse(Qlok);

        double x, y, z;
        
        double[][][] punkte = new double[numPoints_theta][numPoints_phi][3];

        for (int iTheta = 0; iTheta < numPoints_theta; iTheta++) {
            
            x = Math.cos(iTheta * detlaTheta);
            temp = Math.sin(iTheta * detlaTheta);
            
            x *= scaleX; x += transX;
            
            for (int iPhi = 0; iPhi < numPoints_phi; iPhi++) {
                y = temp * Math.cos(iPhi * deltaPhi);
                z = temp * Math.sin(iPhi * deltaPhi);
                
                y *= scaleYZ;
                z *= scaleYZ;
                
                double[] stress = new double[]{x,y,z};
                double[] strain = new double[]{0.0,0.0,0.0};
                
                for (int ii = 0; ii < 3; ii++){
                    for (int jj = 0; jj < 3; jj++){
                        strain[ii] += Slok[ii][jj] * stress[jj];
                    }
                }
                
                ReserveFactor rf = getCheckedReserveFactor(material, null, new StressStrainState(stress, strain));
                double dRF = rf.getMinimalReserveFactor();
                
                punkte[iTheta][iPhi][0] = x*dRF;
                punkte[iTheta][iPhi][1] = y*dRF;
                punkte[iTheta][iPhi][2] = z*dRF;
            }
        }

        Vector3[] vertices = new Vector3[numPoints_phi * numPoints_theta * 4];
        Vector3[] normals = new Vector3[numPoints_phi * numPoints_theta * 4];
        
        double[] p1,p2,p3,p4;
        Vector3 normal;

        for (int i = 0 ; i < numPoints_theta-1; i++){
            for (int j = 0 ; j < numPoints_phi-1; j++){
                // 1. Punkt des Quads
                p1 = punkte[i][j];
                p2 = punkte[i][j+1];
                p3 = punkte[i+1][j+1];
                p4 = punkte[i+1][j];

                vertices[4*(j+i*numPoints_phi)+3] = new Vector3((float)(p1[0]),(float)(p1[1]),(float)(p1[2]));
                normal = getNormal(p1,p2,p4);
                normal = normal.normalize();
                normals[4*(j+i*numPoints_phi)+3] = normal;
                // 2. Punkt des Quads
                vertices[4*(j+i*numPoints_phi)+2] = new Vector3((float)(p2[0]),(float)(p2[1]),(float)(p2[2]));
                normal = getNormal(p2,p3,p1);
                normal = normal.normalize();
                normals[4*(j+i*numPoints_phi)+2] = normal;
                // 3. Punkt des Quads
                vertices[4*(j+i*numPoints_phi)+1] = new Vector3((float)(p3[0]),(float)(p3[1]),(float)(p3[2]));
                normal = getNormal(p3,p4,p2);
                normal = normal.normalize();
                normals[4*(j+i*numPoints_phi)+1] = normal;
                // 4. Punkt des Quads
                vertices[4*(j+i*numPoints_phi)+0] = new Vector3((float)(p4[0]),(float)(p4[1]),(float)(p4[2]));
                normal = getNormal(p4,p1,p3);
                normal = normal.normalize();
                normals[4*(j+i*numPoints_phi)+0] = normal;
            }
        }

        Mesh mesh = new Mesh(vertices);
        mesh.setNormals(normals);

        return mesh;
    }

    private Vector3 getNormal(double[] p1, double[] p2, double[] p3){
        double[] xvec = new double[3];
        double[] yvec = new double[3];
        double[] zvec = new double[3];

        for (int i = 0; i < xvec.length; i++) xvec[i] = p2[i]-p1[i];
        for (int i = 0; i < yvec.length; i++) yvec[i] = p3[i]-p1[i];

        zvec[0] = xvec[1]*yvec[2] - xvec[2]*yvec[1];
        zvec[1] = xvec[2]*yvec[0] - xvec[0]*yvec[2];
        zvec[2] = xvec[0]*yvec[1] - xvec[1]*yvec[0];

        return new Vector3((float)(-zvec[0]),(float)(-zvec[1]),(float)(-zvec[2]));
    }
}
