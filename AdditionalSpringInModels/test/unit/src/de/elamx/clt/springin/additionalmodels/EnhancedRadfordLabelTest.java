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
package de.elamx.clt.springin.additionalmodels;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertThrows;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import org.junit.Test;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.springin.SpringInInput;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;

/** In der Formel ist eps_cr die Dehnung in Dickenrichtung, eps_cu die in Umfangsrichtung. */
public class EnhancedRadfordLabelTest {

    private static final String KEY = "EnhancedRadfordSpringInModel.";

    private static Properties bundle(String name) throws IOException {
        Properties properties = new Properties();
        try (InputStream in = EnhancedRadfordSpringInModel.class.getResourceAsStream(name)) {
            properties.load(in);
        }
        return properties;
    }

    @Test
    public void english() throws IOException {
        Properties p = bundle("Bundle.properties");
        assertEquals("<html>&epsilon;<sub>C,T</sub></html>", p.getProperty(KEY + "eps_cr"));
        assertTrue(p.getProperty(KEY + "eps_cr.shortDescription").startsWith("through-thickness"));
        assertEquals("<html>&epsilon;<sub>C,I</sub></html>", p.getProperty(KEY + "eps_cu"));
        assertTrue(p.getProperty(KEY + "eps_cu.shortDescription").startsWith("in-plane"));
    }

    @Test
    public void german() throws IOException {
        Properties p = bundle("Bundle_de.properties");
        assertEquals("<html>&epsilon;<sub>C,r</sub></html>", p.getProperty(KEY + "eps_cr"));
        assertTrue(p.getProperty(KEY + "eps_cr.shortDescription").contains("in radialer Richtung"));
        assertEquals("<html>&epsilon;<sub>C,u</sub></html>", p.getProperty(KEY + "eps_cu"));
        assertTrue(p.getProperty(KEY + "eps_cu.shortDescription").contains("in Umfangsrichtung"));
    }

    @Test
    public void shrinkageOfTheWholeThicknessIsReported() {
        Laminat laminat = new Laminat("1", "Laminat", false);
        DefaultMaterial material = new DefaultMaterial("2", "CFK", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        material.setAlphaTNor(3.0E-5);
        laminat.addLayer(new DataLayer("3", "Lage", material, 0.0, 0.125));
        for (double shrinkage : new double[]{-1.0, -2.0}) {
            EnhancedRadfordSpringInModel model = new EnhancedRadfordSpringInModel("Modell", shrinkage, 0.0);
            assertThrows(ArithmeticException.class, () -> model.getResult(new CLT_Laminate(laminat), new SpringInInput(model, 90.0, 10.0, 4.0E-5, 25.0, 175.0, false, true)));
        }
    }
}
