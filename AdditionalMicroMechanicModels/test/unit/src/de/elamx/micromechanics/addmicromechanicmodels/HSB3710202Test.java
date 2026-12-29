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
package de.elamx.micromechanics.addmicromechanicmodels;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.micromechanics.Fiber;
import de.elamx.micromechanics.Matrix;
import java.io.IOException;
import org.junit.Before;
import org.junit.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

public class HSB3710202Test {

    private HSB3710202 model;

    @Before
    public void createModel() throws IOException {
        FileObject obj = FileUtil.createMemoryFileSystem().getRoot().createData("HSB3710202", "instance");
        for (String color : new String[]{"color.r", "color.g", "color.b"}) {
            obj.setAttribute(color, "0.5");
        }
        model = new HSB3710202(obj);
    }

    private double e22(double fibre, double matrix, double phi) {
        return model.getE22(new Fiber("f", "f", 230000.0, fibre, 0.2, 50000.0, 1.8e-9, false),
                new Matrix("m", "m", matrix, 0.35, 1.2e-9, false), phi);
    }

    /**
     * Die Formel des HSB folgt aus einer runden Faser in einer quadratischen
     * Zelle der Breite 1: Quer zur Last liegen Streifen nebeneinander, in jedem
     * sind Faser und Matrix hintereinandergeschaltet. Hier wird das Integral
     * über die Streifen numerisch ausgewertet (y = s sin t).
     */
    private static double integrate(double fibre, double matrix, double phi) {
        double s = 2.0 * Math.sqrt(phi / Math.PI);
        double k = 1.0 - matrix / fibre;
        int n = 20000;
        double sum = 0.0;
        for (int ii = 0; ii < n; ii++) {
            double cos = Math.cos((ii + 0.5) / n * Math.PI / 2.0);
            sum += s * cos / (1.0 - k * s * cos);
        }
        return matrix * (1.0 - s + sum * Math.PI / 2.0 / n);
    }

    @Test
    public void agreesWithTheIntegralOverTheCell() {
        for (double fibre : new double[]{15000.0, 73000.0, 4000.0}) {
            for (double phi : new double[]{0.1, 0.3, 0.5, 0.6, 0.7}) {
                assertEquals(1.0, e22(fibre, 3500.0, phi) / integrate(fibre, 3500.0, phi), 1e-7);
            }
        }
    }

    @Test
    public void matrixStifferThanTheFibre() {
        for (double phi : new double[]{0.0, 0.1, 0.3, 0.6}) {
            assertEquals(1.0, e22(3000.0, 4500.0, phi) / integrate(3000.0, 4500.0, phi), 1e-7);
        }
    }

    @Test
    public void equalStiffnessOfFibreAndMatrix() {
        for (double phi : new double[]{0.0, 0.3, 0.6, 1.0}) {
            assertEquals(3500.0, e22(3500.0, 3500.0, phi), 1e-9);
            // auch dicht daneben ohne Auslöschung
            for (double d : new double[]{1e-13, 1e-9, 1e-7, 1e-5}) {
                assertEquals(1.0 + phi * d, e22(3500.0 * (1.0 + d), 3500.0, phi) / 3500.0, 1e-9);
            }
        }
    }

    @Test
    public void staysBetweenMatrixAndFibre() {
        for (double[] v : new double[][]{{73000.0, 3500.0}, {15000.0, 3500.0}, {3000.0, 4500.0}, {1000.0, 9000.0}}) {
            assertEquals(v[1], e22(v[0], v[1], 0.0), 1e-9 * v[1]);
            for (int ii = 0; ii <= 100; ii++) {
                double e = e22(v[0], v[1], ii / 100.0);
                assertTrue(v[0] + " " + v[1] + " " + ii + ": " + e,
                        e >= Math.min(v[0], v[1]) * (1.0 - 1e-12) && e <= Math.max(v[0], v[1]) * (1.0 + 1e-12));
            }
        }
    }
}
