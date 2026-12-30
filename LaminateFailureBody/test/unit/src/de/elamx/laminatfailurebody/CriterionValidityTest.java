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
package de.elamx.laminatfailurebody;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.Random;
import org.junit.Test;

/**
 * Grenzen der Versagenskriterien: Mit Werkstoffwerten, für die ein Kriterium
 * nicht definiert ist, muss eine Meldung kommen statt NaN, eines negativen oder
 * eines unendlichen Reservefaktors.
 */
public class CriterionValidityTest {

    private static final String PACKAGE = "de.elamx.laminate.addFailureCriteria";

    /** Ohne Knickwinkel hielt die Lage früher jeden Längsdruck aus: RF = unendlich. */
    @Test
    public void missingKinkAngleIsReported() {
        DefaultMaterial m = material(1901.4, 411.47, 20.686, 186.10, 131.24);
        checkRejected("LSDYNADaimlerCamanho", m, -411.47, 0.0, 0.0);
        m = material(2600.2, 408.22, 54.599, 94.150, 135.63);
        checkRejected("LSDYNADaimlerPinho", m, -408.22, 0.0, 0.0);
    }

    /**
     * Wo es den Knickwinkel gibt, versagt die Lage bei reinem Längsdruck genau bei der Druckfestigkeit. Pinho prüft
     * auch schräge Bruchebenen, bei großen Knickwinkeln versagt die Lage damit etwas früher, aber nie später.
     */
    @Test
    public void compressiveStrengthIsReached() {
        Random random = new Random(1);
        for (String name : new String[]{"LSDYNADaimlerCamanho", "LSDYNADaimlerPinho"}) {
            int checked = 0;
            for (int i = 0; i < 1000; i++) {
                double xc = 300.0 + 1500.0 * random.nextDouble();
                DefaultMaterial m = material(2000.0, xc, 60.0, 80.0 + 200.0 * random.nextDouble(), 20.0 + 150.0 * random.nextDouble());
                if (Criteria.get(name).getInputError(m) == null) {
                    double rf = rf(name, m, -xc, 0.0, 0.0);
                    assertTrue(name + ": " + rf, rf <= 1.0 + 1.0e-9 && rf > (name.endsWith("Pinho") ? 0.8 : 1.0 - 1.0e-9));
                    checked++;
                }
            }
            assertTrue(name + ": " + checked, checked > 800);
        }
    }

    /** Nach einem Zwischenfaserbruch (Schubmodul fast null) darf die Lage bei Längsdruck nicht unzerstörbar werden. */
    @Test
    public void pinhoWithDegradedShearModulus() {
        double previous = 1.0;
        for (double g : new double[]{4500.0, 1300.0, 1250.0, 1000.0, 450.0, 45.0, 4.5e-3}) {
            DefaultMaterial m = Criteria.cfrp();
            m.setG(g);
            double rf = rf("LSDYNADaimlerPinho", m, -1250.0, 0.0, 0.0);
            assertTrue("G = " + g + ": " + rf, rf <= previous * (1.0 + 1.0e-6));
            previous = rf;
        }
    }

    /** Ein offener Versagenskörper ergab NaN oder negative Reservefaktoren. */
    @Test
    public void openFailureBodyIsReported() {
        DefaultMaterial m = material(17.146, 57.695, 77.257, 137.31, 25.679);
        checkRejected("Hoffman", m, -2.805, -11.886, 1.907);
        checkRejected("TsaiHill", m, 10.0, 25.0, 0.0);
        checkRejected("AbaqusAzziTsaiHill", m, 10.0, -25.0, 0.0);
        m = Criteria.cfrp();
        m.putAdditionalValue(PACKAGE + ".TsaiWu.f12star", -1.2);
        checkRejected("TsaiWu", m, 1000.0, 100.0, 0.0);
        m.putAdditionalValue(PACKAGE + ".ZTL.f12star", -1.2);
        checkRejected("ZTL", m, 1000.0, 100.0, 0.0);
    }

    @Test
    public void invalidParametersAreReported() {
        checkParameter("MaxStrain", PACKAGE + ".MaxStrain.eps_x", 0.0);
        checkParameter("MaxStrain", PACKAGE + ".MaxStrain.gamma_xy", -0.001);
        checkParameter("Rotem", PACKAGE + ".Rotem.rmt", 0.0);
        checkParameter("Rotem", PACKAGE + ".Rotem.rmc", 0.0);
        checkParameter("FMC", PACKAGE + ".FMC.m", 0.0);
        checkParameter("LSDYNADaimlerCamanho", PACKAGE + "LSDYNA.LSDYNADaimlerCamanho.g2c", 0.0);
        checkParameter("LSDYNADaimlerPinho", PACKAGE + "LSDYNA.LSDYNADaimlerPinho.alp0", 0.0);
        checkParameter("LSDYNADaimlerPinho", PACKAGE + "LSDYNA.LSDYNADaimlerPinho.alp0", 120.0);
        checkParameter("LSDYNAChangChang", PACKAGE + "LSDYNA.LSDYNAChangChang.beta", -1.0);
        checkParameter("LSDYNATsaiWu", PACKAGE + "LSDYNA.LSDYNATsaiWu.beta", Double.NaN);
        checkParameter("AutodeskHashin", PACKAGE + "Autodesk.AutodeskHashin.R23", 0.0);
    }

    /**
     * Puck gilt nicht für Gewebe: Mit p*Yt/S über 1 versagt die Lage quer vor der
     * Festigkeit. Der Wert liegt auf der sicheren Seite, vorhandene Projekte
     * rechnen damit und bekommen ihn weiter.
     */
    @Test
    public void puckForFabricsStaysOnTheSafeSide() {
        DefaultMaterial m = material(600.0, 550.0, 580.0, 540.0, 90.0);
        double slope = m.getAdditionalValue(de.elamx.laminate.failure.Puck.PSPZ) * 580.0 / 90.0;
        assertTrue(slope > 1.0);
        assertEquals(1.0 / (2.0 * slope - 1.0), rf("Puck", m, 0.0, 580.0, 0.0), 1.0e-9);
    }

    /** Mit G1c = 0 blieb von der Zugbedingung quer 0/0 übrig, die Matrix versagte nie. */
    @Test
    public void camanhoWithoutFractureToughnessModeOne() {
        DefaultMaterial m = Criteria.cfrp();
        m.putAdditionalValue(PACKAGE + "LSDYNA.LSDYNADaimlerCamanho.g1c", 0.0);
        assertEquals(2.0, rf("LSDYNADaimlerCamanho", m, 0.0, 30.0, 0.0), 1.0e-12);
    }

    /** Übliche Werkstoffe dürfen die Prüfungen nicht treffen. */
    @Test
    public void usualMaterialsAreAccepted() {
        for (String name : Criteria.names()) {
            assertNull(name, Criteria.get(name).getInputError(Criteria.material(name)));
            if (!name.contains("Daimler")) {
                assertNull(name, Criteria.get(name).getInputError(Criteria.isotropic()));
            }
        }
    }

    private static DefaultMaterial material(double xt, double xc, double yt, double yc, double s) {
        DefaultMaterial m = Criteria.cfrp();
        m.setRParTen(xt);
        m.setRParCom(xc);
        m.setRNorTen(yt);
        m.setRNorCom(yc);
        m.setRShear(s);
        return m;
    }

    private static void checkParameter(String name, String key, double value) {
        DefaultMaterial m = Criteria.cfrp();
        assertNotNull(key, m.getAdditionalValue(key));
        m.putAdditionalValue(key, value);
        checkRejected(name, m, -100.0, 10.0, 20.0);
    }

    private static void checkRejected(String name, DefaultMaterial m, double... stress) {
        ReserveFactor rf = Criteria.get(name).getCheckedReserveFactor(m, null, Criteria.state(m, stress));
        assertTrue(name + ": RF = " + rf.getMinimalReserveFactor(), Double.isNaN(rf.getMinimalReserveFactor()));
        assertTrue(name + ": " + rf.getFailureName(), rf.getFailureName().length() > 20 && !rf.getFailureName().contains("{"));
    }

    private static double rf(String name, DefaultMaterial m, double... stress) {
        return Criteria.get(name).getCheckedReserveFactor(m, null, Criteria.state(m, stress)).getMinimalReserveFactor();
    }
}
