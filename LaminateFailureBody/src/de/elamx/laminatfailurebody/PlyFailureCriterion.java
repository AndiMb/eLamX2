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
package de.elamx.laminatfailurebody;

import de.view3d.scene.ColorRGBA;
import de.view3d.scene.Vector3;
import de.view3d.scene.Mesh;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_Layer;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import de.elamx.laminate.LayerMaterial;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.ReserveFactor;
import de.elamx.mathtools.MatrixTools;
import java.awt.Color;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;


/**
 * 
 * 
 * 
 * @author Iwan Kapppes
 * @version 0.1
 */
public class PlyFailureCriterion{

    public static final int    FIRST_PLY_FAILURE = 0;
    public static final int    FINAL_FAILURE     = 1;

    private static final double ALPHA_START = -Math.PI/2.0;
    private static final double ALPHA_END   =  Math.PI/2.0;
    private static final double BETA_START  =  0.0;
    private static final double BETA_END    =  2.0*Math.PI;

    // Reservefaktoren darüber gelten als unbegrenzt, bezogen auf die Dehnsteifigkeit
    // des Laminats. Rundungsfehler ergeben statt unendlich sehr große Werte.
    private static final double UNBOUNDED = 1.0E6;

    private final PlyState[] plies;
    private final ArrayList<Color> layerColor_;

    private final int failureType_;
    private final int alphaSteps_;
    private final int betaSteps_;
    private final double maxReserveFactor;
    private final String inputError;                // Grund, warum mit dem Laminat nicht gerechnet werden kann

    private static final double EPS = 1.0E-8;
    private static final double EPS_ZERO = 1.0E-14;

    private double scalingFaktor = 0.0;

    private final double[] axisIntersections = {0.0, 0.0, 0.0, 0.0, 0.0, 0.0};

    // Steifigkeiten je Menge der auf Zwischenfaserbruch versagten Lagen
    private final Map<BitSet, Stiffness> stiffnesses = new ConcurrentHashMap<>();

    /**
     * Kopiert alle Eingaben, das Laminat darf sich während der Rechnung ändern.
     */
    public PlyFailureCriterion(Laminat laminate, ArrayList<Color> layerColor, int failureType, int resolution){
        layerColor_     = layerColor;
        failureType_    = failureType;
        alphaSteps_     = (int)(resolution/4.0+0.76)*4;                         // Die Anzahl der Schritte muss durch vier teilbar sein, damit die Schnittpunkte mit den Achsen Teile der Punktwolke sind.
        betaSteps_      = alphaSteps_;

        if (laminate.getLayers().isEmpty()){
            plies = new PlyState[0];
            inputError = null;
            maxReserveFactor = 0.0;
            return;
        }
        CLT_Laminate clt_lam = laminate.getLookup().lookup(CLT_Laminate.class);
        if (clt_lam == null) {
            clt_lam = new CLT_Laminate(laminate);
        }
        inputError = clt_lam.getInputError();
        CLT_Layer[] origLayers = clt_lam.getCLTLayers();
        plies = new PlyState[origLayers.length];
        double stiffness = 0.0;
        for (int ii = 0; ii < origLayers.length; ii++){
            plies[ii] = new PlyState(origLayers[ii], failureType == FIRST_PLY_FAILURE);
            stiffness += origLayers[ii].getLayer().getMaterial().getEpar() * origLayers[ii].getLayer().getThickness();
        }
        maxReserveFactor = UNBOUNDED * stiffness;
    }

    /**
     * Berechnet den Versagenskörper. Richtungen ohne Versagen lassen die Fläche
     * offen, ihr Schnittpunkt mit der Achse ist unendlich. Versagt das Laminat
     * in keiner Richtung, gibt es keine Fläche.
     *
     * @throws CancellationException wenn der Thread unterbrochen wurde
     */
    public FailureSurfaceResult getCriterion(){

        if (plies.length == 0){
            return null;
        }
        if (inputError != null){
            throw new ArithmeticException(inputError);
        }

        double[][][] punkte = getPointInformation();

        ArrayList<double[][]> quads = new ArrayList<>(alphaSteps_*betaSteps_);
        for (int i = 0 ; i < alphaSteps_ ; i++){
            for (int j = 0 ; j < betaSteps_ ; j++){
                double[][] quad = {punkte[i][j+1], punkte[i+1][j+1], punkte[i+1][j], punkte[i][j]};
                if (isBounded(quad)) {
                    quads.add(quad);
                }
            }
        }

        if (quads.isEmpty()) {
            return new FailureSurfaceResult(null, scalingFaktor, axisIntersections);
        }

        Vector3[] vertices = new Vector3[quads.size()*4];
        Vector3[] normals  = new Vector3[quads.size()*4];
        ColorRGBA[] colors  = new ColorRGBA[quads.size()*4];

        int index = 0;
        for (double[][] quad : quads) {
            for (int k = 0; k < 4; k++) {
                double[] p = quad[k];
                vertices[index] = new Vector3((float)(p[0]),(float)(p[1]),(float)(p[2]));
                // die Punkte laufen entgegen der Reihenfolge im Netz um
                normals[index] = getNormal(p, quad[(k+3)%4], quad[(k+1)%4]).normalize();
                Color c = layerColor_.get((int)p[3]);
                colors[index] = new ColorRGBA(c.getRed()/255.f, c.getGreen()/255.f, c.getBlue()/255.f, c.getAlpha()/255.f);
                index++;
            }
        }

        Mesh mesh = new Mesh(vertices);
        mesh.setNormals(normals);
        mesh.setColors(colors);

        return new FailureSurfaceResult(mesh, scalingFaktor, axisIntersections);
    }

    private static boolean isBounded(double[][] quad) {
        for (double[] p : quad) {
            if (p[3] < 0.0) {
                return false;
            }
        }
        return true;
    }

    public ColorRGBA getColor() {
        float r = 0;
        float g = 0;
        float b = 1;
        if (failureType_ == PlyFailureCriterion.FIRST_PLY_FAILURE){
            g = 1;
            b = 0;
        }
        
        return new ColorRGBA(r,g,b, 1.0f);
    }

    /** Punktinformationen für die Darstellung 1-3 x,y,z Koordinate, 4 Lage (Farbe), -1 für unbegrenzt */
    private double[][][] getPointInformation(){
        double[][][] punkte = new double [alphaSteps_+1][][];

        ExecutorService executor = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors(), task -> {
            Thread thread = new Thread(task, "eLamX failure body");
            thread.setDaemon(true);
            return thread;
        });
        try {
            List<Future<double[][]>> rows = new ArrayList<>();
            for (int ii = 0; ii < alphaSteps_+1; ii++){
                int row = ii;
                rows.add(executor.submit(() -> getRow(row)));
            }
            for (int ii = 0; ii < alphaSteps_+1; ii++){
                punkte[ii] = rows.get(ii).get();
            }
        } catch (InterruptedException ex) {
            throw new CancellationException();
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof ArithmeticException) {
                throw (ArithmeticException) ex.getCause();
            }
            throw new IllegalStateException(ex.getCause());
        } finally {
            executor.shutdownNow();
        }

        double maxVal = 0.0;
        for (double[][] row : punkte){
            for (double[] punkt : row){
                if (punkt[3] >= 0.0){
                    for(int kk = 0; kk < 3; kk++) maxVal = Math.max(maxVal, Math.abs(punkt[kk]));
                }
            }
        }
        scalingFaktor = maxVal;

        axisIntersections[0] = punkte[alphaSteps_][0][0];
        axisIntersections[1] = punkte[0][0][0];
        axisIntersections[2] = punkte[alphaSteps_/2][betaSteps_/4][1];
        axisIntersections[3] = punkte[alphaSteps_/2][3*betaSteps_/4][1];
        axisIntersections[4] = punkte[alphaSteps_/2][0][2];
        axisIntersections[5] = punkte[alphaSteps_/2][betaSteps_/2][2];

        return punkte;
    }

    private double[][] getRow(int ii){
        double dAlpha    = (ALPHA_END-ALPHA_START)/alphaSteps_;   // Delta in Alpharichtung
        double dBeta     = ( BETA_END- BETA_START)/betaSteps_;    // Delta in Betarichtung
        double alpha     = dAlpha*ii+ALPHA_START;
        double cos_alpha = Math.cos(alpha);

        double[][] row = new double[betaSteps_+1][];
        for (int jj = 0; jj < betaSteps_+1; jj++){
            if (Thread.currentThread().isInterrupted()){
                throw new CancellationException();
            }
            double beta = dBeta*jj+BETA_START;
            row[jj] = getPoint(new double[]{Math.sin(alpha), Math.sin(beta) * cos_alpha, Math.cos(beta) * cos_alpha});
        }
        return row;
    }

    private double[] getPoint(double[] nVec){
        int numLayers = plies.length;                   // Anzahl der Lagen
        BitSet   ZFB        = new BitSet(numLayers);    // Lagen mit Zwischenfaserbruch
        double[] rfMinLayer = new double[numLayers];    // Vektor mit den minimalen Reservefaktoren der Lagen
        int[]    failTypLay = new int[numLayers];
        double[] eVec       = new double[6];            // Verzerrungsvektor

        double rfMax        = 0.0;                      // maximaler Reservefaktor
        int    lastLayerNum = -1;                       // Lagennummer

        Stiffness stiffness = getStiffness(ZFB);

        do{
            // Berechnen der Dehnungen
            for (int mm = 0; mm < 6; mm++){
                eVec[mm] = 0;
                for (int nn = 0; nn < 3; nn++) eVec[mm] += stiffness.inverse[mm][nn] * nVec[nn];
            }

            // Suchen des minimalen Reservefaktors
            double RF = Double.MAX_VALUE;
            int layerNum = -1;
            for (int mm = 0; mm < numLayers; mm++) {
                ReserveFactor rf = plies[mm].getReserveFactor(eVec, ZFB.get(mm));
                rfMinLayer[mm] = rf.getMinimalReserveFactor();
                failTypLay[mm] = rf.getFailureType();
                if (Double.isNaN(rfMinLayer[mm])){          // sonst fiele die Lage im Vergleich einfach weg
                    throw new ArithmeticException(rf.getFailureName());
                }
                if(rfMinLayer[mm] < RF){
                    RF = rfMinLayer[mm];
                    layerNum = mm;
                }
            }

            if(rfMax < RF){
                rfMax = RF;
                lastLayerNum = layerNum;
            }

            if (failureType_ == FIRST_PLY_FAILURE) break;

            /*
              Diese Schleife ist nur notwendig, da auch mehrere Lagen
              auf einmal versagen könnten. Hier werden alle Lagen raus-
              gesucht, die den kleinsten Reservefaktor haben.
            */
            boolean firstFB = false;
            boolean changed = false;
            for (int iii = 0; iii < numLayers; iii++) {
                if (RF * (1.0+EPS) > rfMinLayer[iii]){
                    if (failTypLay[iii] == ReserveFactor.FIBER_FAILURE || failTypLay[iii] == ReserveFactor.GENERAL_MATERIAL_FAILURE){
                        firstFB = true;
                        break;
                    }else if (failTypLay[iii] == ReserveFactor.MATRIX_FAILURE && !ZFB.get(iii)){
                        ZFB.set(iii);
                        changed = true;
                    }
                }
            }

            /*
            wenn der erste Faserbruch eintritt oder alle Lagen 
            auf Zwischenfaserbuch versagt sind, letztes ist insbesondere
            für Laminate mit einer Lage wichtig. Ohne weitere
            Abminderung bliebe auch der nächste Durchlauf gleich.
            */
            if (firstFB || !changed || ZFB.cardinality() == numLayers){
                break;
            }

            stiffness = getStiffness(ZFB);

        } while(stiffness.regular); // solange, wie die ABD-Matrix keine Fastnullelemente auf der Hauptdiagonalen hat

        if (rfMax > maxReserveFactor){
            rfMax = Double.POSITIVE_INFINITY;
            lastLayerNum = -1;
        }

        // Punkt für die Darstellung
        return new double[]{rfMax*nVec[0], rfMax*nVec[1], rfMax*nVec[2], lastLayerNum};
    }

    private static Vector3 getNormal(double[] p1, double[] p2, double[] p3){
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

    private Stiffness getStiffness(BitSet ZFB){
        Stiffness stiffness = stiffnesses.get(ZFB);
        if (stiffness == null){
            stiffness = calcStiffness(ZFB);
            stiffnesses.put((BitSet)ZFB.clone(), stiffness);
        }
        return stiffness;
    }

    private Stiffness calcStiffness(BitSet ZFB){

        int ii, jj, m, n;
        double thick;
        double[][] Qmat;
        double[][] A = new double[3][3];
        double[][] B = new double[3][3];
        double[][] D = new double[3][3];
        double[][] ABD = new double[6][6];
        
        double temp, zm;
        CLT_Layer layer;
        for (ii = 0; ii < plies.length; ii++){
            layer = ZFB.get(ii) ? plies[ii].matrixFailed : plies[ii].intact;
            Qmat  = layer.getQMatGlobal();
            thick = layer.getLayer().getThickness();
            zm    = layer.getZm();
            for (m = 0; m < 3; m++){
                for (n = 0; n < 3; n++){
                    temp = Qmat[m][n] * thick;
                    A[m][n] += temp;
                    B[m][n] += temp * zm;
                    D[m][n] += temp * (thick*thick/12.0 + zm*zm);
                }
            }
        }
        
        for(ii = 0; ii < 3; ii++){
            for(jj = 0; jj <= ii; jj++){
                ABD[ii][jj] = A[ii][jj];
            }
        }

        for(ii = 0; ii < 3; ii++){
            System.arraycopy(B[ii], 0, ABD[ii+3], 0, 3);
        }

        for(ii = 0; ii < 3; ii++){
            for(jj = 0; jj <= ii; jj++){
                ABD[ii+3][jj+3] = D[ii][jj];
            }
        }
        
        for(ii = 0; ii < 6; ii++){
            for(jj = ii+1; jj < 6; jj++){
                ABD[ii][jj] = ABD[jj][ii];
            }
        }
        
        boolean ABD_ok = true;
        for (ii = 0; ii < 6; ii++){
            if (Math.abs(ABD[ii][ii]) < EPS_ZERO ){
                ABD_ok = false;
                break;
            }
        }

        try {
            return new Stiffness(MatrixTools.getInverse(ABD), ABD_ok);
        } catch (ArithmeticException ex) {
            if (ZFB.isEmpty()) {
                throw ex;
            }
            // Die verbliebenen Lagen haben keine ausreichende Steifigkeit mehr, die Suche endet
            return new Stiffness(null, false);
        }
    }
    
    private static DefaultMaterial getAsDefaultMaterial(LayerMaterial material){
        DefaultMaterial mat = new DefaultMaterial("1", "", 
                material.getEpar(),
                material.getEnor(), 
                material.getNue12(),
                material.getG(),
                0.0,
                false);
        
        mat.setRNorCom(material.getRNorCom());
        mat.setRNorTen(material.getRNorTen());
        mat.setRParCom(material.getRParCom());
        mat.setRParTen(material.getRParTen());
        mat.setRShear(material.getRShear());
        for(String key : material.getAdditionalValueKeySet()){
            mat.putAdditionalValue(key, material.getAdditionalValue(key));
        }
        return mat;
    }
    
    private static class Stiffness{

        final double[][] inverse;                       // Inverse ABD-Matrix
        final boolean regular;

        Stiffness(double[][] inverse, boolean regular){
            this.inverse = inverse;
            this.regular = regular;
        }
    }

    /** Eine Lage, unversehrt und nach Zwischenfaserbruch. */
    private static class PlyState{

        final CLT_Layer intact;
        final CLT_Layer matrixFailed;

        PlyState(CLT_Layer orig, boolean withLevels){
            intact = copy(orig, getAsDefaultMaterial(orig.getLayer().getMaterial()), withLevels);
            DefaultMaterial mat = getAsDefaultMaterial(orig.getLayer().getMaterial());
            mat.setEnor(0.0);
            mat.setNue12(0.0);
            mat.setG(0.0);
            matrixFailed = copy(orig, mat, withLevels);
        }

        private static CLT_Layer copy(CLT_Layer orig, DefaultMaterial material, boolean withLevels){
            Layer oldL = orig.getLayer();
            // Die Kopie gehört zu keinem Laminat und kann nicht selbst bestimmen, ob sie eingebettet ist
            boolean embedded = oldL.isEmbedded();
            double embeddedThickness = oldL.getEmbeddedThickness();
            DataLayer newL = new DataLayer("1", "noname", material, oldL.getAngle(), oldL.getThickness(), oldL.getCriterion()){
                @Override
                public boolean isEmbedded(){
                    return embedded;
                }

                @Override
                public double getEmbeddedThickness(){
                    return embeddedThickness;
                }
            };
            if (withLevels) {
                newL.copyExtendedCheck(oldL);
            } else {
                // Das Lastniveau gehört zum Nachweis; Schäden entstehen bei der wirklichen Last
                newL.setSecondCriterion(oldL.getSecondCriterion());
            }
            CLT_Layer layer = new CLT_Layer(newL);
            layer.setZm(orig.getZm());
            return layer;
        }

        /** Kleinster Reservefaktor der Ober- und Unterseite. */
        ReserveFactor getReserveFactor(double[] eVec, boolean failed){
            CLT_Layer layer = failed ? matrixFailed : intact;
            ReserveFactor rf_upper = getReserveFactor(layer, eVec, CLT_Layer.POSITION_UPPER);
            ReserveFactor rf_lower = getReserveFactor(layer, eVec, CLT_Layer.POSITION_LOWER);
            return rf_lower.getMinimalReserveFactor() >= rf_upper.getMinimalReserveFactor() ? rf_upper : rf_lower;
        }

        private static ReserveFactor getReserveFactor(CLT_Layer layer, double[] eVec, int position){
            StressStrainState sss = layer.getStressState(eVec, 0.0, 0.0, position, false)[0];
            Layer l = layer.getLayer();
            return l.getReserveFactor(sss);
        }
    }
    
    public static class FailureSurfaceResult{
        
        final Mesh failureBody;
        final double scaleFactor;
        final double[] axisIntersections;

        public FailureSurfaceResult(Mesh failureBody, double scaleFactor, double[] axisIntersections) {
            this.failureBody = failureBody;
            this.scaleFactor = scaleFactor;
            this.axisIntersections = axisIntersections;
        }

        public Mesh getFailureBody() {
            return failureBody;
        }

        public double getScaleFactor() {
            return scaleFactor;
        }

        public double[] getAxisIntersections() {
            return axisIntersections;
        }
        
    }
}