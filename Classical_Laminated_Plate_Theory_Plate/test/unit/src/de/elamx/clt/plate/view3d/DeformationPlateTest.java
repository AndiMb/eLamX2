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
package de.elamx.clt.plate.view3d;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.Deformation;
import de.elamx.clt.plate.DeformationInput;
import de.elamx.clt.plate.Mechanical.SurfaceLoad_const_full;
import de.elamx.clt.plate.TestLaminates;
import de.elamx.clt.plate.dmatrix.DMatrixService;
import de.elamx.clt.plate.dmatrix.DtildeDMatrixServiceImpl;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.failure.Puck;
import java.util.Arrays;
import org.junit.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

public class DeformationPlateTest {

    private static final double A = 200.0;

    /**
     * Gelenkig gelagerte quadratische Platte unter Flächenlast, nach Timoshenko:
     * w = 0,00406*p*a^4/D und M = 0,0479*p*a^2 in der Mitte. Die Last p drückt in +z,
     * die Platte biegt sich dorthin. Oben, auf der lastabgewandten Seite, herrscht Zug.
     */
    @Test
    public void tensionOnTheSideOppositeToTheLoad() {
        double e = 70000.0, t = 2.0, p = 0.01;
        double d = e * t * t * t / 12.0 / (1.0 - 0.09);
        DeformationPlate plate = plate(TestLaminates.isotropic(e, 0.3, t, 0.0), new StandardDMatrixServiceImpl(), p);

        double w = 0.00406 * p * Math.pow(A, 4) / d;
        assertEquals(w, center(plate, DeformationPlate.DISPLACEMENT_Z), 0.005 * w);

        double stress = 6.0 * 0.0479 * p * A * A / t / t;
        for (int type : new int[]{DeformationPlate.LOCAL_STRESS_X, DeformationPlate.LOCAL_STRESS_Y}) {
            plate.setPosition(DeformationPlate.UPPER);
            assertEquals(stress, center(plate, type), 0.01 * stress);
            plate.setPosition(DeformationPlate.LOWER);
            assertEquals(-stress, center(plate, type), 0.01 * stress);
        }
        plate.setPosition(DeformationPlate.UPPER);
        assertEquals(stress * (1.0 - 0.3) / e, center(plate, DeformationPlate.LOCAL_STRAIN_X), 0.01 * stress / e);

        // Drillung: Nahe der Ecke (0, 0) ist w,xy > 0 und damit kappa_xy < 0.
        assertEquals(-1.0, Math.signum(plate.getValues(DeformationPlate.LOCAL_STRAIN_XY)[0][0]), 0.0);
    }

    /**
     * D tilde setzt verschwindende Schnittkräfte voraus. Die Spannungen müssen das erfüllen und
     * dasselbe Moment ergeben wie D tilde mal Krümmung.
     */
    @Test
    public void unsymmetricLaminateHasNoMembraneForces() {
        CLT_Laminate laminate = TestLaminates.carbon(false, 1.0, 0.0, 90.0);
        DMatrixService service = new DtildeDMatrixServiceImpl();
        DeformationPlate plate = plate(laminate, service, 0.01);

        // Spannungen in x-Richtung: längs in der oberen Lage (z = 0 bis 1), quer in der unteren
        double[] top = stress(plate, 0, DeformationPlate.LOCAL_STRESS_X);
        double[] bottom = stress(plate, 1, DeformationPlate.LOCAL_STRESS_Y);
        assertEquals(0.0, (top[0] + top[1] + bottom[0] + bottom[1]) / 2.0, 1e-9 * Math.abs(top[0]));

        double[] kappa = new double[2];
        int[] layers = {0, 1};
        for (int layer : layers) {
            // Krümmungen aus den Dehnungen an den Lagenrändern, x ist längs in Lage 0 und quer in Lage 1
            double[] strain = stress(plate, layer, DeformationPlate.LOCAL_STRAIN_X);
            kappa[layer] = strain[1] - strain[0];
        }
        double[][] d = service.getDMatrix(laminate);
        double moment = (bottom[0] * -2.0 - bottom[1]) / 6.0 + (top[0] + 2.0 * top[1]) / 6.0;
        assertEquals(d[0][0] * kappa[0] + d[0][1] * kappa[1], moment, 1e-9 * Math.abs(moment));
    }

    /** Durchsenkung, Krümmungen und Spannungen im Fenster hängen nicht vom Ansatz ab, auch nicht außerhalb der Mitte. */
    @Test
    public void bothShapeFunctionsGiveTheSameResults() {
        CLT_Laminate laminate = TestLaminates.carbon(true, 0.25, 0.0, 90.0, 30.0);
        double[][][] values = new double[2][][];
        for (int type : new int[]{DeformationPlate.DISPLACEMENT_Z, DeformationPlate.LOCAL_STRESS_X, DeformationPlate.LOCAL_STRESS_Y, DeformationPlate.LOCAL_STRAIN_XY}) {
            for (Ansatz ansatz : Ansatz.values()) {
                DeformationInput input = new DeformationInput(A, 0.8 * A, new StandardDMatrixServiceImpl(), 1, 1, 14, 14);
                input.setAnsatz(ansatz);
                input.addLoad(new SurfaceLoad_const_full("p", 0.01));
                values[ansatz.ordinal()] = new DeformationPlate(input, Deformation.calc(laminate, input)).getValues(type);
            }
            double max = 0.0;
            for (double[] row : values[0]) {
                for (double value : row) {
                    max = Math.max(max, Math.abs(value));
                }
            }
            for (int i = values[0].length / 4; i <= values[0].length / 2; i++) {
                assertArrayEquals(Arrays.copyOfRange(values[1][i], 3, values[1][i].length - 3), Arrays.copyOfRange(values[0][i], 3, values[0][i].length - 3), 0.02 * max);
            }
        }
    }

    /** Grün heißt sicher: Ohne die Festigkeiten darf die Platte nicht so aussehen. */
    @Test
    public void missingStrengthsAreNotDrawnAsSafe() throws Exception {
        CLT_Laminate laminate = TestLaminates.isotropic(70000.0, 0.3, 2.0, 0.0);
        FileObject file = FileUtil.createMemoryFileSystem().getRoot().createData("puck");
        for (String name : new String[]{"displayName", "description", "color.r", "color.g", "color.b"}) {
            file.setAttribute(name, "0");
        }
        ((DataLayer) laminate.getCLTLayers()[0].getLayer()).setCriterion(new Puck(file));
        DeformationPlate plate = plate(laminate, new StandardDMatrixServiceImpl(), 0.01);
        plate.setResultType(DeformationPlate.MIN_RESERVE_FACTOR);
        float[] colors = plate.getShapes(true).get(0).getColors();
        for (int i = 0; i < 3; i++) {
            assertEquals(0.5f, colors[i], 0.01f);
        }
    }

    /** @return Werte in Plattenmitte am unteren und am oberen Rand der Lage */
    private static double[] stress(DeformationPlate plate, int layer, int type) {
        plate.setLayerNumber(layer);
        plate.setPosition(DeformationPlate.LOWER);
        double lower = center(plate, type);
        plate.setPosition(DeformationPlate.UPPER);
        return new double[]{lower, center(plate, type)};
    }

    private static DeformationPlate plate(CLT_Laminate laminate, DMatrixService service, double p) {
        DeformationInput input = new DeformationInput(A, A, service, 0, 0, 10, 10);
        input.addLoad(new SurfaceLoad_const_full("p", p));
        return new DeformationPlate(input, Deformation.calc(laminate, input));
    }

    private static double center(DeformationPlate plate, int type) {
        double[][] values = plate.getValues(type);
        assertEquals("Knoten in der Mitte", 1, values.length % 2);
        return values[values.length / 2][values[0].length / 2];
    }
}
