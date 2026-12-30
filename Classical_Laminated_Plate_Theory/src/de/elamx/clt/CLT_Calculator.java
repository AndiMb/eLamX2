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
package de.elamx.clt;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import de.elamx.laminate.LayerMaterial;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.ReserveFactor;
import de.elamx.mathtools.MatrixTools;
import java.util.ArrayList;
import java.util.List;
import org.openide.util.NbBundle;

/**
 *
 * @author Andreas Hauffe
 */
public class CLT_Calculator {

    /** Kleinster Faktor, mit dem die Steifigkeit einer versagten Lage abgemindert wird. */
    private static final double MIN_REDUCTION_FACTOR = 1.0e-9;

    /** Bezogener Abstand, bis zu dem zwei Reservefaktoren beim Lagenversagen als gleich gelten. */
    private static final double TIE_TOLERANCE = 1.0e-9;

    /**
     * Wie {@link #calculate}, schreibt die berechneten Größen aber in die
     * übergebenen Lasten und Verzerrungen.
     *
     * @param lam Laminat
     * @param loads Lasten
     * @param strains Verzerrungen
     * @param useStrain Boolean-Vektor der Länge 6
     */
    public static void determineValues(CLT_Laminate lam, Loads loads, Strains strains, boolean[] useStrain) {
        if (lam == null || loads == null || strains == null) {
            return;
        }

        CLT_LaminateResult result = calculate(lam, loads, strains, useStrain);
        double[] formom = result.getLoads().getForceMomentAsVector();
        double[] epskappa = result.getStrains().getEpsilonKappaAsVector();

        // Speichern der Ergebnisse
        if (useStrain[0]) {
            loads.setN_x(formom[0]);
        } else {
            strains.setEpsilon_x(epskappa[0]);
        }
        if (useStrain[1]) {
            loads.setN_y(formom[1]);
        } else {
            strains.setEpsilon_y(epskappa[1]);
        }
        if (useStrain[2]) {
            loads.setN_xy(formom[2]);
        } else {
            strains.setGamma_xy(epskappa[2]);
        }
        if (useStrain[3]) {
            loads.setM_x(formom[3]);
        } else {
            strains.setKappa_x(epskappa[3]);
        }
        if (useStrain[4]) {
            loads.setM_y(formom[4]);
        } else {
            strains.setKappa_y(epskappa[4]);
        }
        if (useStrain[5]) {
            loads.setM_xy(formom[5]);
        } else {
            strains.setKappa_xy(epskappa[5]);
        }

        // Setzen der hygrothermalen Kräfte
        Loads all = result.getLoads();
        loads.setHygrothermalForcesAsVector(new double[]{all.getnT_x(), all.getnT_y(), all.getnT_xy(), all.getmT_x(), all.getmT_y(), all.getmT_xy()});
    }

    /**
     * Berechnet die nicht vorgegebenen Größen (Kräfte oder Verzerrungen) nach
     * der klassischen Laminattheorie. Über den Boolean-Vektor useStrain wird
     * dabei ausgesagt, ob die entsprechende Kraft (false) vorgegeben ist oder
     * die Dehnung (true). Die übergebenen Objekte bleiben unverändert.
     *
     * @param lam Laminat
     * @param loads Lasten
     * @param strains Verzerrungen
     * @param useStrain Boolean-Vektor der Länge 6
     * @return vorgegebene und berechnete Lasten und Verzerrungen
     */
    public static CLT_LaminateResult calculate(CLT_Laminate lam, Loads loads, Strains strains, boolean[] useStrain) {
        lam.checkInput();

        double[] formom = loads.getForceMomentAsVector();
        double[] epskappa = strains.getEpsilonKappaAsVector();

        // Berechnen der rechten-Hand-Seite des Gleichungssystems
        // (je nachdem was gewählt pro Zeile Schnittlasten oder Verzerrungen, gespeichert in "werte")
        // hygrothermale Schnittlasten berechnen
        double[] tForce = getHygroThermalForces(lam, loads);

        /*
         * Aufstellen der rechten Seite des Gleichungssystems. Dabei muss das
         * vertauschen von linker und rechter Seite berücksichtigt werden.
         * Im Falle von Lasten, werden die thermischen Lasten dazuaddiert.
         */
        double[] rhs = new double[6];
        for (int i = 0; i < 6; i++) {
            if (useStrain[i]) {
                rhs[i] = epskappa[i];
            } else {
                rhs[i] = formom[i] + tForce[i];
            }
        }

        /*
         * Lösen des Gleichungssystems inklusive vertauschen der linken und
         * rechten Seite des Gleichungssystems.
         */
        double[] results = MatrixTools.solveAbWithExchange(lam.getABDMatrix(), rhs, useStrain);

        for (int i = 0; i < 6; i++) {
            if (useStrain[i]) {
                results[i] -= tForce[i];
            }
        }

        for (int i = 0; i < 6; i++) {
            if (useStrain[i]) {
                formom[i] = results[i];
            } else {
                epskappa[i] = results[i];
            }
        }

        for (int i = 0; i < 6 && lam.getCLTLayers().length > 0; i++) {
            if (!Double.isFinite(formom[i]) || !Double.isFinite(epskappa[i])) {
                throw new ArithmeticException(NbBundle.getMessage(CLT_Calculator.class, "CLT_Calculator.error.notFinite"));
            }
        }

        Loads allLoads = new Loads();
        allLoads.setN_x(formom[0]);
        allLoads.setN_y(formom[1]);
        allLoads.setN_xy(formom[2]);
        allLoads.setM_x(formom[3]);
        allLoads.setM_y(formom[4]);
        allLoads.setM_xy(formom[5]);
        allLoads.setDeltaT(loads.getDeltaT());
        allLoads.setDeltaH(loads.getDeltaH());
        allLoads.setHygrothermalForcesAsVector(tForce);

        Strains allStrains = new Strains();
        allStrains.setEpsilon_x(epskappa[0]);
        allStrains.setEpsilon_y(epskappa[1]);
        allStrains.setGamma_xy(epskappa[2]);
        allStrains.setKappa_x(epskappa[3]);
        allStrains.setKappa_y(epskappa[4]);
        allStrains.setKappa_xy(epskappa[5]);

        return new CLT_LaminateResult(allLoads, allStrains);
    }

    /**
     * Ersatz für die Ergebnisse, wenn {@link #determineValues} an den Eingaben
     * scheitert: Die gesuchten Kräfte und Verzerrungen und alle Lagenergebnisse
     * werden NaN, damit keine Werte zu früheren Eingaben stehen bleiben.
     *
     * @param message steht als Versagensart in den Lagenergebnissen
     */
    public static CLT_LayerResult[] getUnsolvedLayerResults(CLT_Laminate laminat, Loads loads, Strains strains, boolean[] useStrain, String message) {
        double[] formom = loads.getForceMomentAsVector();
        double[] epskappa = strains.getEpsilonKappaAsVector();
        for (int i = 0; i < 6; i++) {
            if (useStrain[i]) {
                formom[i] = Double.NaN;
            } else {
                epskappa[i] = Double.NaN;
            }
        }
        loads.setN_x(formom[0]);
        loads.setN_y(formom[1]);
        loads.setN_xy(formom[2]);
        loads.setM_x(formom[3]);
        loads.setM_y(formom[4]);
        loads.setM_xy(formom[5]);
        strains.setEpsilon_x(epskappa[0]);
        strains.setEpsilon_y(epskappa[1]);
        strains.setGamma_xy(epskappa[2]);
        strains.setKappa_x(epskappa[3]);
        strains.setKappa_y(epskappa[4]);
        strains.setKappa_xy(epskappa[5]);

        double[] unknown = new double[]{Double.NaN, Double.NaN, Double.NaN};
        CLT_Layer[] layers = laminat.getCLTLayers();
        CLT_LayerResult[] results = new CLT_LayerResult[layers.length];
        for (int i = 0; i < layers.length; i++) {
            StressStrainState[] states = new StressStrainState[]{new StressStrainState(unknown, unknown), new StressStrainState(unknown, unknown)};
            ReserveFactor rf = new ReserveFactor(message, Double.NaN);
            results[i] = new CLT_LayerResult(layers[i].getLayer(), layers[i], states, states, rf, rf, false, states, rf);
        }
        return results;
    }

    /**
     * Lagenergebnisse zu den mit {@link #calculate} berechneten Lasten und
     * Verzerrungen. Der Reservefaktor gilt für alle Lasten einschließlich
     * &Delta;T und &Delta;H.
     */
    public static CLT_LayerResult[] getLayerResults(CLT_Laminate laminat, Loads load, Strains strain) {
        return getLayerResults(laminat, load, strain, (StrainParts) null, false);
    }

    /**
     * Wie {@link #getLayerResults(CLT_Laminate, Loads, Strains)}. Auf Wunsch gilt
     * der Reservefaktor nur für die vorgegebenen Kräfte und Verzerrungen, während
     * &Delta;T und &Delta;H konstant bleiben.
     *
     * @param useStrain Boolean-Vektor der Länge 6 wie bei {@link #calculate}
     */
    public static CLT_LayerResult[] getLayerResults(CLT_Laminate laminat, Loads load, Strains strain, boolean[] useStrain, boolean keepHygrothermalConstant) {
        return getLayerResults(laminat, load, strain, useStrain, keepHygrothermalConstant, false);
    }

    /** @param withMiddle ob auch die Schichtmitte ausgewertet wird */
    public static CLT_LayerResult[] getLayerResults(CLT_Laminate laminat, Loads load, Strains strain, boolean[] useStrain, boolean keepHygrothermalConstant,
            boolean withMiddle) {
        return getLayerResults(laminat, load, strain, keepHygrothermalConstant ? StrainParts.of(laminat, load, strain, useStrain) : null, withMiddle);
    }

    /**
     * Verzerrungen des Laminats, zerlegt in den Anteil aus &Delta;T und &Delta;H
     * und den Anteil aus den vorgegebenen Kräften und Verzerrungen.
     */
    private record StrainParts(double[] constant, double[] variable) {

        /** @return die Zerlegung oder {@code null}, wenn es keinen konstanten Anteil gibt */
        static StrainParts of(CLT_Laminate lam, Loads loads, Strains strains, boolean[] useStrain) {
            if (loads.getDeltaT() == 0.0 && loads.getDeltaH() == 0.0) {
                return null;
            }
            Loads hygrothermal = new Loads();
            hygrothermal.setDeltaT(loads.getDeltaT());
            hygrothermal.setDeltaH(loads.getDeltaH());

            Loads mechanical = new Loads();
            mechanical.setN_x(loads.getN_x());
            mechanical.setN_y(loads.getN_y());
            mechanical.setN_xy(loads.getN_xy());
            mechanical.setM_x(loads.getM_x());
            mechanical.setM_y(loads.getM_y());
            mechanical.setM_xy(loads.getM_xy());

            return new StrainParts(
                    calculate(lam, hygrothermal, new Strains(), useStrain).getStrains().getEpsilonKappaAsVector(),
                    calculate(lam, mechanical, strains, useStrain).getStrains().getEpsilonKappaAsVector());
        }

        StressStrainState getConstantState(CLT_Layer layer, Loads loads, int position) {
            return layer.getStressState(constant, loads.getDeltaT(), loads.getDeltaH(), position, false)[0];
        }

        StressStrainState getVariableState(CLT_Layer layer, int position) {
            return layer.getStressState(variable, 0.0, 0.0, position, false)[0];
        }

        ReserveFactor getReserveFactor(CLT_Layer layer, Loads loads, int position) {
            Layer l = layer.getLayer();
            return l.getReserveFactor(getConstantState(layer, loads, position), getVariableState(layer, position));
        }

        /** Kleinster Faktor auf die veränderliche Last, bei dem eine Faserdehnung den Betrag limit erreicht. */
        double getStrainReserveFactor(CLT_Laminate lam, Loads loads, double limit) {
            double min = Double.POSITIVE_INFINITY;
            for (CLT_Layer layer : lam.getCLTLayers()) {
                for (int position : new int[]{CLT_Layer.POSITION_LOWER, CLT_Layer.POSITION_UPPER}) {
                    double c = getConstantState(layer, loads, position).getStrain()[0];
                    double v = getVariableState(layer, position).getStrain()[0];
                    if (Math.abs(c) >= limit) {
                        return 0.0;
                    }
                    if (v != 0.0) {
                        min = Math.min(min, (limit - Math.signum(v) * c) / Math.abs(v));
                    }
                }
            }
            return min;
        }
    }

    /** @param parts Zerlegung der Verzerrungen; {@code null}, wenn der Reservefaktor für alle Lasten gilt */
    private static CLT_LayerResult[] getLayerResults(CLT_Laminate laminat, Loads load, Strains strain, StrainParts parts, boolean withMiddle) {
        CLT_Layer[] clt_layers = laminat.getCLTLayers();

        CLT_LayerResult[] results = new CLT_LayerResult[clt_layers.length];

        double[] epskappa = strain.getEpsilonKappaAsVector();
        double deltaTemp = load.getDeltaT();
        double deltaHygro = load.getDeltaH();

        int ii = 0;
        for (CLT_Layer cl : clt_layers) {
            Layer l = cl.getLayer();

            StressStrainState[] sss_lower = cl.getStressState(epskappa, deltaTemp, deltaHygro, CLT_Layer.POSITION_LOWER, true);
            StressStrainState[] sss_upper = cl.getStressState(epskappa, deltaTemp, deltaHygro, CLT_Layer.POSITION_UPPER, true);

            ReserveFactor rr_lower = parts != null ? parts.getReserveFactor(cl, load, CLT_Layer.POSITION_LOWER)
                    : l.getReserveFactor(sss_lower[0]);
            ReserveFactor rr_upper = parts != null ? parts.getReserveFactor(cl, load, CLT_Layer.POSITION_UPPER)
                    : l.getReserveFactor(sss_upper[0]);

            boolean failed = rr_lower.getMinimalReserveFactor() < 1.0 || rr_upper.getMinimalReserveFactor() < 1.0;

            if (withMiddle) {
                StressStrainState[] middle = cl.getStressState(epskappa, deltaTemp, deltaHygro, CLT_Layer.POSITION_MIDDLE, true);
                ReserveFactor rrMiddle = parts != null ? parts.getReserveFactor(cl, load, CLT_Layer.POSITION_MIDDLE) : l.getReserveFactor(middle[0]);
                results[ii++] = new CLT_LayerResult(l, cl, sss_lower, sss_upper, rr_lower, rr_upper, failed || rrMiddle.getMinimalReserveFactor() < 1.0,
                        middle, rrMiddle);
            } else {
                results[ii++] = new CLT_LayerResult(l, cl, sss_lower, sss_upper, rr_lower, rr_upper, failed);
            }
        }

        return results;
    }

    public static CLT_LayerResult[] getLayerResults_radial(CLT_Laminate laminat, Loads load, Strains strain, double meanRadius) {
        CLT_Layer[] clt_layers = laminat.getCLTLayers();

        CLT_LayerResult[] results = new CLT_LayerResult[clt_layers.length];

        double[] epskappa = strain.getEpsilonKappaAsVector();
        double deltaTemp = load.getDeltaT();
        double deltaHygro = load.getDeltaH();

        int ii = 0;
        for (CLT_Layer cl : clt_layers) {
            Layer l = cl.getLayer();

            StressStrainState[] sss_lower = cl.getStressState_radial(epskappa, deltaTemp, deltaHygro, CLT_Layer.POSITION_LOWER, meanRadius, true);
            StressStrainState[] sss_upper = cl.getStressState_radial(epskappa, deltaTemp, deltaHygro, CLT_Layer.POSITION_UPPER, meanRadius, true);

            ReserveFactor rr_lower = l.getReserveFactor(sss_lower[0]);
            ReserveFactor rr_upper = l.getReserveFactor(sss_upper[0]);

            boolean failed = rr_lower.getMinimalReserveFactor() < 1.0 || rr_upper.getMinimalReserveFactor() < 1.0;

            results[ii++] = new CLT_LayerResult(l, cl, sss_lower, sss_upper, rr_lower, rr_upper, failed);
        }

        return results;
    }

    public static double[] getHygroThermalForces(CLT_Laminate lam, Loads loads) {
        double[] forces = new double[6];

        if (loads.getDeltaH() == 0.0 && loads.getDeltaT() == 0.0) {
            return forces;
        }

        double[] nt = new double[]{0.0, 0.0, 0.0};
        double[] mt = new double[]{0.0, 0.0, 0.0};
        for (CLT_Layer layer : lam.getCLTLayers()) {

            // Winkel
            double angle = layer.getLayer().getAngle() * Math.PI / 180.0;
            // globale Q-Matrix
            double[][] qMatrix = layer.getQMatGlobal();
            //
            Material mat = layer.getLayer().getMaterial();

            // calculate alpha_i and beta_i values
            double[] alpha_i = calc_angle_i(mat.getAlphaTPar(), mat.getAlphaTNor(), angle);
            double[] beta_i = calc_angle_i(mat.getBetaPar(), mat.getBetaNor(), angle);

            double[] hygroCoeff = calcHygroCoeff(alpha_i, beta_i, loads.getDeltaT(), loads.getDeltaH());

            double[] qalpha = MatrixTools.MatVecMult(qMatrix, hygroCoeff);

            double[] qalpha_t = MatrixTools.multiply(qalpha, layer.getLayer().getThickness());
            nt = MatrixTools.add(nt, qalpha_t);

            double[] qalpha_tz = MatrixTools.multiply(qalpha_t, layer.getZm());
            mt = MatrixTools.add(mt, qalpha_tz);
        }

        forces[0] = nt[0];
        forces[1] = nt[1];
        forces[2] = nt[2];
        forces[3] = mt[0];
        forces[4] = mt[1];
        forces[5] = mt[2];

        return forces;
    }

    /**
     * interne hilfsmethode zur berechnung von winkel alpha i
     *
     * @param angleTparallel als {@link double} value
     * @param angleTvertical als {@link double} value
     * @param angle als {@link double} value
     * @return double array with alphaX on position 0, alphaY o position 1,
     * alphaXY on position 2
     */
    private static double[] calc_angle_i(double angleTparallel, double angleTvertical, double angle) {

        double[] rs = new double[3];

        double c = Math.cos(angle);
        double c2 = c * c;

        double s = Math.sin(angle);
        double s2 = s * s;

        rs[0] = angleTparallel * c2 + angleTvertical * s2;
        rs[1] = angleTparallel * s2 + angleTvertical * c2;
        rs[2] = 2.0 * (angleTparallel - angleTvertical) * s * c;

        return rs;
    }

    /**
     * interne hilfsmethode zur Berechnung des Hygro Koffizienten
     *
     * @param alpha_i {@link double} array mit Werten von alpha i
     * @param beta_i {@link double} array mit Werten von beta i
     * @param deltaT Wert fuer delta t
     * @param deltaC Wert fuer delta c
     * @return {@link double} array mit Werten fuer hygro koeffizienten
     */
    private static double[] calcHygroCoeff(double[] alpha_i, double[] beta_i, double deltaT, double deltaC) {
        double[] rs = new double[3];

        for (int i = 0; i < 3; i++) {
            rs[i] = alpha_i[i] * deltaT + beta_i[i] * deltaC;
        }

        return rs;
    }

    public static CLT_LastPlyFailureResult determineValuesLastPlyFailure(CLT_Laminate lam, Loads loads, Strains strains, boolean[] useStrain,
            double matReductionFactor, double epsilon_crit, double j_A, boolean degradeAllOnFibreFailure) {
        return determineValuesLastPlyFailure(lam, loads, strains, useStrain, matReductionFactor, epsilon_crit, j_A, degradeAllOnFibreFailure, false);
    }

    /**
     * @param keepHygrothermalConstant ob alle Reservefaktoren nur für die
     * vorgegebenen Kräfte und Verzerrungen gelten, während &Delta;T und &Delta;H
     * konstant bleiben
     */
    public static CLT_LastPlyFailureResult determineValuesLastPlyFailure(CLT_Laminate lam, Loads loads, Strains strains, boolean[] useStrain,
            double matReductionFactor, double epsilon_crit, double j_A, boolean degradeAllOnFibreFailure, boolean keepHygrothermalConstant) {

        if (!(matReductionFactor >= 0.0 && matReductionFactor <= 1.0)) {
            throw new ArithmeticException(NbBundle.getMessage(CLT_Calculator.class, "CLT_Calculator.error.reductionFactor", matReductionFactor));
        }
        // Mit genau 0 wäre nue21 = nue12 * E2 / E1 nach einem Faserbruch 0/0
        matReductionFactor = Math.max(matReductionFactor, MIN_REDUCTION_FACTOR);

        int numLayers = lam.getCLTLayers().length;   // Anzahl der Lagen

        // Kopieren des Laminats
        Laminat tempLam = new Laminat("", "", false);
        for (Layer lay : lam.getLaminat().getAllLayers()) {
            // Jede Lage bekommt ein eigenes Material, das Laminat erkennt die Blöcke gleicher Lagen daher nicht
            double embeddedThickness = lay.getEmbeddedThickness();
            DataLayer layer = new DataLayer(
                    "",
                    "",
                    getAsDefaultMaterial(lay.getMaterial()),
                    lay.getAngle(),
                    lay.getThickness(),
                    lay.getCriterion()
            ) {
                @Override
                public double getEmbeddedThickness() {
                    return embeddedThickness;
                }
            };
            // Das Lastniveau gehört zum Nachweis; Schäden entstehen bei der wirklichen Last
            layer.setSecondCriterion(lay.getSecondCriterion());
            tempLam.addLayer(layer);
        }
        tempLam.setOffset(lam.getLaminat().getOffset());
        CLT_Laminate clt_lam = new CLT_Laminate(tempLam);

        boolean[] zfw_fail = new boolean[numLayers];
        boolean[] fb_fail = new boolean[numLayers];

        Double rf_first_ff = null;
        Double rf_first_iff = null;
        Double rf_first_epsilon = null;
        Double exceedance_factor = null;
        Integer iter_first_ff = -1;
        Integer iter_first_iff = -1;
        Integer iter_first_epsilon = -1;
        Integer iter_exceedance_factor = -1;
        Boolean ff_before_iff = false;

        for (int ii = 0; ii < numLayers; ii++) {
            zfw_fail[ii] = false;
            fb_fail[ii] = false;
        }

        List<CLT_LayerResult[]> layerResultList = new ArrayList<>(2 * numLayers);
        List<boolean[]> zfw_failList = new ArrayList<>(2 * numLayers);
        List<boolean[]> fb_failList = new ArrayList<>(2 * numLayers);
        List<Integer> layerNumberList = new ArrayList<>(2 * numLayers);
        List<Double> rf_minList = new ArrayList<>(2 * numLayers);
        List<String> failureNameList = new ArrayList<>(2 * numLayers);
        List<Integer> failureTypeList = new ArrayList<>(2 * numLayers);

        boolean lastIteration = false;
        for (int iter = 0; iter < 2 * numLayers; iter++) {
            // Trägt der Rest des Laminats nicht mehr alle Lasten, gibt es keine weitere Laststufe
            if (iter > 0 && clt_lam.getInputError() != null) {
                break;
            }
            determineValues(clt_lam, loads, strains, useStrain);

            StrainParts parts = keepHygrothermalConstant ? StrainParts.of(clt_lam, loads, strains, useStrain) : null;
            CLT_LayerResult[] layerResults = getLayerResults(clt_lam, loads, strains, parts, false);

            ReserveFactor rf_min = null;
            int minLayerIndex = -1;
            for (int ii = 0; ii < layerResults.length; ii++) {
                ReserveFactor rf_lower_min = layerResults[ii].getRr_lower();
                ReserveFactor rf_upper_min = layerResults[ii].getRr_upper();

                if (rf_min == null || isMoreCritical(rf_lower_min, rf_min)) {
                    rf_min = rf_lower_min;
                    minLayerIndex = ii;
                }
                if (isMoreCritical(rf_upper_min, rf_min)) {
                    rf_min = rf_upper_min;
                    minLayerIndex = ii;
                }
            }

            double j_A_set = 1.0;

            DefaultMaterial mat = (DefaultMaterial) layerResults[minLayerIndex].getLayer().getMaterial();
            if (rf_min.getFailureType() == ReserveFactor.MATRIX_FAILURE) {
                if (!zfw_fail[minLayerIndex]) {
                    mat.setEnor(matReductionFactor * mat.getEnor());
                    mat.setG(matReductionFactor * mat.getG());
                    zfw_fail[minLayerIndex] = true;
                    j_A_set = j_A;
                } else {
                    lastIteration = true;
                }
            }

            if (rf_min.getFailureType() == ReserveFactor.FIBER_FAILURE) {
                if (!fb_fail[minLayerIndex]) {
                    mat.setEpar(matReductionFactor * mat.getEpar());
                    fb_fail[minLayerIndex] = true;
                    if (degradeAllOnFibreFailure) {
                        mat.setEnor(matReductionFactor * mat.getEnor());
                        mat.setG(matReductionFactor * mat.getG());
                        zfw_fail[minLayerIndex] = true;
                    } else {
                        // Hält nue21 konstant. Sonst wird 1 - nue12*nue21 und damit die Steifigkeit negativ.
                        mat.setNue12(matReductionFactor * mat.getNue12());
                    }
                } else {
                    lastIteration = true;
                }
            }

            if (rf_min.getFailureType() == ReserveFactor.GENERAL_MATERIAL_FAILURE) {
                if (!fb_fail[minLayerIndex] && !zfw_fail[minLayerIndex]) {
                    mat.setEpar(matReductionFactor * mat.getEpar());
                    mat.setEnor(matReductionFactor * mat.getEnor());
                    mat.setG(matReductionFactor * mat.getG());
                    zfw_fail[minLayerIndex] = true;
                    fb_fail[minLayerIndex] = true;
                } else {
                    lastIteration = true;
                }
            }

            if (lastIteration) {
                break;
            }

            if ((rf_first_epsilon == null) && (rf_min.getMinimalReserveFactor() >= 1.)) {
                if (parts != null) {
                    rf_first_epsilon = parts.getStrainReserveFactor(clt_lam, loads, epsilon_crit);
                } else {
                    double maxAbsStrain = -Double.MAX_VALUE;
                    for (CLT_LayerResult layerResult : layerResults) {
                        maxAbsStrain = Math.max(maxAbsStrain, Math.max(Math.abs(layerResult.getSss_upper().getStrain()[0]), Math.abs(layerResult.getSss_lower().getStrain()[0])));
                    }
                    rf_first_epsilon = epsilon_crit / maxAbsStrain;
                }
                iter_first_epsilon = iter;
            }

            if ((exceedance_factor == null) || (rf_min.getMinimalReserveFactor() > exceedance_factor)) {
                exceedance_factor = rf_min.getMinimalReserveFactor();
                iter_exceedance_factor = iter;
            }

            layerResultList.add(layerResults);
            boolean[] zfw_failTemp = new boolean[numLayers];
            System.arraycopy(zfw_fail, 0, zfw_failTemp, 0, numLayers);
            zfw_failList.add(zfw_failTemp);
            boolean[] fb_failTemp = new boolean[numLayers];
            System.arraycopy(fb_fail, 0, fb_failTemp, 0, numLayers);
            fb_failList.add(fb_failTemp);
            layerNumberList.add(layerResults[minLayerIndex].getLayer().getNumber());
            rf_minList.add(rf_min.getMinimalReserveFactor() * j_A_set);
            failureNameList.add(rf_min.getFailureName());
            failureTypeList.add(rf_min.getFailureType());

            // Ohne vollständige Festigkeiten lässt sich keine weitere Lage bestimmen
            if (Double.isNaN(rf_min.getMinimalReserveFactor())) {
                break;
            }

            if ((rf_first_iff == null) && (rf_min.getFailureType() == ReserveFactor.MATRIX_FAILURE)) {
                rf_first_iff = rf_min.getMinimalReserveFactor() * j_A_set;
                iter_first_iff = iter;
            }

            if ((rf_first_ff == null) && (rf_min.getFailureType() == ReserveFactor.FIBER_FAILURE)) {
                rf_first_ff = rf_min.getMinimalReserveFactor() * j_A_set;
                iter_first_ff = iter;
                if (rf_first_iff == null) {
                    ff_before_iff = true;
                }
            }

            clt_lam.getCLTLayers()[minLayerIndex].refresh();
            clt_lam.refresh();
        }

        CLT_LastPlyFailureResult lpfResult = new CLT_LastPlyFailureResult(
                layerResultList.toArray(CLT_LayerResult[][]::new),
                zfw_failList.toArray(boolean[][]::new),
                fb_failList.toArray(boolean[][]::new),
                layerNumberList.toArray(Integer[]::new),
                rf_minList.toArray(Double[]::new),
                failureNameList.toArray(String[]::new),
                failureTypeList.toArray(Integer[]::new),
                rf_first_ff,
                rf_first_iff,
                rf_first_epsilon,
                exceedance_factor,
                iter_first_ff,
                iter_first_iff,
                iter_first_epsilon,
                iter_exceedance_factor,
                ff_before_iff
        );

        return lpfResult;
    }

    /**
     * Ein nicht bestimmbarer Reservefaktor (NaN) darf nicht untergehen und hat daher Vorrang.
     * Bei gleich hoch ausgelasteten Lagen gilt die erste. Ohne die Toleranz entscheiden
     * Rundungsfehler, und der weitere Verlauf hängt z.&nbsp;B. von der Höhe der Last ab.
     */
    private static boolean isMoreCritical(ReserveFactor rf, ReserveFactor min) {
        if (Double.isNaN(min.getMinimalReserveFactor())) {
            return false;
        }
        return Double.isNaN(rf.getMinimalReserveFactor()) || rf.getMinimalReserveFactor() < min.getMinimalReserveFactor() * (1.0 - TIE_TOLERANCE);
    }

    private static DefaultMaterial getAsDefaultMaterial(LayerMaterial material) {
        DefaultMaterial mat = new DefaultMaterial("1", "",
                material.getEpar(),
                material.getEnor(),
                material.getNue12(),
                material.getG(),
                material.getRho(),
                false);

        mat.setG13(material.getG13());
        mat.setG23(material.getG23());
        mat.setAlphaTPar(material.getAlphaTPar());
        mat.setAlphaTNor(material.getAlphaTNor());
        mat.setBetaPar(material.getBetaPar());
        mat.setBetaNor(material.getBetaNor());
        mat.setRNorCom(material.getRNorCom());
        mat.setRNorTen(material.getRNorTen());
        mat.setRParCom(material.getRParCom());
        mat.setRParTen(material.getRParTen());
        mat.setRShear(material.getRShear());
        for (String key : material.getAdditionalValueKeySet()) {
            mat.putAdditionalValue(key, material.getAdditionalValue(key));
        }
        return mat;
    }
}
