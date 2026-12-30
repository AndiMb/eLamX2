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
package de.elamx.clt;

import static de.elamx.clt.TestLaminates.E_NOR;
import static de.elamx.clt.TestLaminates.E_PAR;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import de.elamx.clt.reservefactor.MinimalReserveFactorImplementation;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

/** Temperatur- und Feuchtelasten, vorgegebene Dehnungen und Reservefaktoren. */
public class LaminateCalculationTest {

    private static final boolean[] LOADS = new boolean[6];
    private static final boolean[] STRAINS = new boolean[]{true, true, true, true, true, true};

    private final DefaultMaterial material = TestLaminates.material();
    private final Loads loads = new Loads();
    private final Strains strains = new Strains();

    public LaminateCalculationTest() {
        material.setAlphaTPar(-0.5e-6);
        material.setAlphaTNor(30.0e-6);
        material.setBetaPar(1.0e-4);
        material.setBetaNor(4.0e-3);
    }

    /** Ein einachsiges Laminat dehnt sich frei, unter 90° mit vertauschten Richtungen, und bleibt spannungsfrei. */
    @Test
    public void unidirectionalLaminateExpandsFreely() {
        loads.setDeltaT(-100.0);
        loads.setDeltaH(0.5);
        double par = -0.5e-6 * -100.0 + 1.0e-4 * 0.5;
        double nor = 30.0e-6 * -100.0 + 4.0e-3 * 0.5;

        CLT_Laminate laminate = laminate(0.0, 0.0);
        CLT_LaminateResult result = CLT_Calculator.calculate(laminate, loads, strains, LOADS);
        assertArrayEquals(new double[]{par, nor, 0.0, 0.0, 0.0, 0.0}, result.getStrains().getEpsilonKappaAsVector(), 1e-15);
        for (CLT_LayerResult layer : CLT_Calculator.getLayerResults(laminate, result.getLoads(), result.getStrains())) {
            assertArrayEquals(new double[3], layer.getSss_upper().getStress(), 1e-9);
        }

        result = CLT_Calculator.calculate(laminate(90.0, 90.0), loads, strains, LOADS);
        assertArrayEquals(new double[]{nor, par, 0.0, 0.0, 0.0, 0.0}, result.getStrains().getEpsilonKappaAsVector(), 1e-15);
    }

    /** Eigenspannungen im symmetrischen Kreuzverbund: Kräftegleichgewicht der Lagen und gleiche Dehnung in x und y. */
    @Test
    public void residualStressesOfCrossPly() {
        loads.setDeltaT(-100.0);
        CLT_Laminate laminate = laminate(0.0, 90.0, 90.0, 0.0);
        CLT_LaminateResult result = CLT_Calculator.calculate(laminate, loads, strains, LOADS);

        double nue21 = 0.35 * E_NOR / E_PAR;
        double q11 = E_PAR / (1.0 - 0.35 * nue21), q22 = E_NOR / (1.0 - 0.35 * nue21), q12 = 0.35 * q22;
        double alpha = ((q11 + q12) * -0.5e-6 + (q22 + q12) * 30.0e-6) / (q11 + q22 + 2.0 * q12);
        assertArrayEquals(new double[]{-100.0 * alpha, -100.0 * alpha, 0.0, 0.0, 0.0, 0.0}, result.getStrains().getEpsilonKappaAsVector(), 1e-15);

        double[] stress = CLT_Calculator.getLayerResults(laminate, result.getLoads(), result.getStrains())[0].getSss_upper().getStress();
        double transverse = q12 * (alpha + 0.5e-6) * -100.0 + q22 * (alpha - 30.0e-6) * -100.0;
        assertEquals(transverse, stress[1], 1e-9);
        assertEquals("Gleichgewicht", -transverse, stress[0], 1e-9);
    }

    /** Verhinderte Wärmedehnung ergibt N = -N_T. */
    @Test
    public void constrainedLaminate() {
        loads.setDeltaT(-100.0);
        Loads all = CLT_Calculator.calculate(laminate(0.0, 90.0, 45.0), loads, strains, STRAINS).getLoads();
        assertArrayEquals(new double[]{-all.getnT_x(), -all.getnT_y(), -all.getnT_xy(), -all.getmT_x(), -all.getmT_y(), -all.getmT_xy()},
                all.getForceMomentAsVector(), 1e-9);
        assertEquals("behinderte Schrumpfung ergibt Zug", 1.0, Math.signum(all.getN_y()), 0.0);
    }

    /** Aus den berechneten Dehnungen müssen wieder die vorgegebenen Lasten entstehen, auch bei gemischter Vorgabe. */
    @Test
    public void prescribedStrainsAreTheInverse() {
        CLT_Laminate laminate = laminate(0.0, 90.0, 45.0);
        loads.setN_x(100.0);
        loads.setN_xy(-20.0);
        loads.setM_y(5.0);
        loads.setDeltaT(-50.0);
        CLT_LaminateResult expected = CLT_Calculator.calculate(laminate, loads, strains, LOADS);

        for (boolean[] useStrain : new boolean[][]{STRAINS, {true, false, false, true, false, true}}) {
            Loads givenLoads = new Loads();
            givenLoads.setN_xy(-20.0);
            givenLoads.setM_y(5.0);
            givenLoads.setDeltaT(-50.0);
            CLT_LaminateResult actual = CLT_Calculator.calculate(laminate, givenLoads, expected.getStrains(), useStrain);
            assertArrayEquals(loads.getForceMomentAsVector(), actual.getLoads().getForceMomentAsVector(), 1e-8);
            assertArrayEquals(expected.getStrains().getEpsilonKappaAsVector(), actual.getStrains().getEpsilonKappaAsVector(), 1e-14);
        }
    }

    @Test
    public void calculateDoesNotChangeItsArguments() {
        loads.setN_x(100.0);
        loads.setDeltaT(-50.0);
        strains.setKappa_x(0.001);
        CLT_Laminate laminate = laminate(0.0, 90.0);
        boolean[] useStrain = {false, false, false, true, false, false};
        CLT_LaminateResult result = CLT_Calculator.calculate(laminate, loads, strains, useStrain);
        assertArrayEquals(new double[]{100.0, 0.0, 0.0, 0.0, 0.0, 0.0}, loads.getForceMomentAsVector(), 0.0);
        assertArrayEquals(new double[]{0.0, 0.0, 0.0, 0.001, 0.0, 0.0}, strains.getEpsilonKappaAsVector(), 0.0);
        assertEquals(0.0, loads.getnT_x(), 0.0);

        CLT_Calculator.determineValues(laminate, loads, strains, useStrain);
        assertArrayEquals(result.getLoads().getForceMomentAsVector(), loads.getForceMomentAsVector(), 0.0);
        assertArrayEquals(result.getStrains().getEpsilonKappaAsVector(), strains.getEpsilonKappaAsVector(), 0.0);
        assertEquals(result.getLoads().getnT_x(), loads.getnT_x(), 0.0);
    }

    /** Puck, reiner Längszug: Festigkeit durch Spannung. Quer: Zwischenfaserbruch Modus A. */
    @Test
    public void reserveFactorsOfUnidirectionalLaminate() {
        loads.setN_x(100.0);
        assertEquals(20.0, reserveFactor(0.0, 0.0), 1e-9);
        assertEquals(0.5, reserveFactor(90.0, 90.0), 1e-9);
        loads.setN_x(-100.0);
        assertEquals(15.0, reserveFactor(0.0, 0.0), 1e-9);
        assertEquals(2.0, reserveFactor(90.0, 90.0), 1e-9);
    }

    /** Die Optimierung ändert ihre Eingabe nicht und meldet nichts. */
    @Test
    public void optimizationLeavesItsInputAlone() {
        CLT_Input input = new CLT_Input();
        input.getLoad().setN_x(100.0);
        List<String> events = new ArrayList<>();
        input.addPropertyChangeListener(evt -> events.add(evt.getPropertyName()));
        assertEquals(20.0, new MinimalReserveFactorImplementation(input).getMinimalReserveFactor(laminat(0.0, 0.0)), 1e-9);
        assertEquals(List.of(), events);
        assertArrayEquals(new double[6], input.getStrains().getEpsilonKappaAsVector(), 0.0);
        input.getLoad().setN_x(1.0);
        assertEquals(List.of(CLT_Input.PROP_N_X), events);
    }

    /** Vertauschte E-Moduln und Ähnliches ergaben früher endliche, aber sinnlose Dehnungen ohne Meldung. */
    @Test
    public void inadmissibleInputIsReported() {
        loads.setN_x(100.0);
        assertNull(laminate(0.0, 90.0).getInputError());
        checkRejected(new DefaultMaterial("m", "vertauscht", 9000.0, 141000.0, 0.35, 4500.0, 1.0, false), 0.125, "vertauscht");
        checkRejected(new DefaultMaterial("m", "negativ", 141000.0, -9000.0, 0.35, 4500.0, 1.0, false), 0.125, "negativ");
        checkRejected(new DefaultMaterial("m", "Schub", 141000.0, 9000.0, 0.35, -4500.0, 1.0, false), 0.125, "Schub");
        checkRejected(new DefaultMaterial("m", "null", 0.0, 9000.0, 0.35, 4500.0, 1.0, false), 0.125, "null");
        checkRejected(new DefaultMaterial("m", "gut", 141000.0, 9000.0, 0.35, 4500.0, 1.0, false), -0.125, "Lage");
        // Eine Richtung ohne Steifigkeit: früher NaN ohne Meldung
        checkRejected(new DefaultMaterial("m", "Netz", 141000.0, 0.0, 0.35, 0.0, 1.0, false), 0.125, "");
        loads.setN_x(Double.POSITIVE_INFINITY);
        checkRejected(material, 0.125, "");
    }

    /** Ohne Quersteifigkeit rechnet die Netztheorie, solange die Fasern alle Lasten tragen. */
    @Test
    public void nettingAnalysisIsAllowed() {
        DefaultMaterial net = new DefaultMaterial("m", "Netz", 141000.0, 0.0, 0.0, 0.0, 1.0, false);
        loads.setN_x(100.0);
        CLT_Laminate laminate = new CLT_Laminate(TestLaminates.laminat(net, 0.0, 90.0, 45.0, -45.0, 0.0, 90.0));
        assertNull(laminate.getInputError());
        assertTrue(CLT_Calculator.calculate(laminate, loads, strains, LOADS).getStrains().getEpsilon_x() > 0.0);
    }

    private void checkRejected(DefaultMaterial m, double thickness, String expected) {
        CLT_Laminate laminate = new CLT_Laminate(withThickness(TestLaminates.laminat(m, 0.0, 0.0), thickness));
        try {
            CLT_Calculator.determineValues(laminate, loads, strains, LOADS);
        } catch (ArithmeticException ex) {
            assertTrue(ex.getMessage(), ex.getMessage().contains(expected) && !ex.getMessage().contains("{"));
            for (CLT_LayerResult result : CLT_Calculator.getUnsolvedLayerResults(laminate, loads, strains, LOADS, ex.getMessage())) {
                assertTrue(Double.isNaN(result.getRr_upper().getMinimalReserveFactor()));
                assertEquals(ex.getMessage(), result.getRr_upper().getFailureName());
            }
            assertTrue(Double.isNaN(strains.getEpsilon_x()));
            return;
        }
        fail("Keine Meldung bei " + m.getName());
    }

    /** Ob ein Laminat symmetrisch ist, hängt weder von seiner Dicke noch von der Längeneinheit ab. */
    @Test
    public void symmetryDoesNotDependOnThickness() {
        for (double thickness : new double[]{1.0e-6, 1.0e-3, 0.125, 10.0, 1.0e3}) {
            double[] symmetric = new double[100];
            double[] unsymmetric = new double[100];
            unsymmetric[0] = 1.0e-6;
            for (int i = 0; i < 100; i++) {
                symmetric[i] = 17.0 * Math.min(i, 99 - i);
            }
            assertTrue("t = " + thickness, new CLT_Laminate(withThickness(laminat(symmetric), thickness)).isSymmetric());
            assertFalse("t = " + thickness, new CLT_Laminate(withThickness(laminat(unsymmetric), thickness)).isSymmetric());
        }
    }

    private static Laminat withThickness(Laminat laminat, double thickness) {
        for (Layer layer : laminat.getLayers()) {
            ((DataLayer) layer).setThickness(thickness);
        }
        return laminat;
    }

    private Laminat laminat(double... angles) {
        return TestLaminates.laminat(material, angles);
    }

    private CLT_Laminate laminate(double... angles) {
        return new CLT_Laminate(laminat(angles));
    }

    private double reserveFactor(double... angles) {
        CLT_Laminate laminate = laminate(angles);
        CLT_LaminateResult result = CLT_Calculator.calculate(laminate, loads, strains, LOADS);
        double min = Double.MAX_VALUE;
        for (CLT_LayerResult layer : CLT_Calculator.getLayerResults(laminate, result.getLoads(), result.getStrains())) {
            min = Math.min(min, Math.min(layer.getRr_lower().getMinimalReserveFactor(), layer.getRr_upper().getMinimalReserveFactor()));
        }
        return min;
    }
}
