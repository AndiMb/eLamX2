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

import static org.junit.Assert.assertEquals;

import de.elamx.clt.plate.BucklingInput;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.view3d.scene.Mesh;
import de.view3d.scene.Node;
import java.util.List;
import org.junit.Test;

public class StiffenerShapeTest {

    private static Plate<BucklingInput> plate(int m, int n) {
        return new Plate<>(new BucklingInput(100.0, 100.0, 1.0, 0.0, 0.0, new StandardDMatrixServiceImpl(), 0, 0, m, n)) {
            @Override
            public List<Mesh> getShapes(boolean reinit) {
                return List.of();
            }

            @Override
            public List<Node> getUndeformedWithBC() {
                return List.of();
            }
        };
    }

    private static final class Stiffener extends StiffenerProperties {

        Stiffener(int direction) {
            super("Steife", direction, 50.0);
        }

        @Override
        public double getE() {
            return 1.0;
        }

        @Override
        public double getI() {
            return 1.0;
        }

        @Override
        public double getG() {
            return 1.0;
        }

        @Override
        public double getJ() {
            return 1.0;
        }

        @Override
        public double getZ() {
            return 0.0;
        }

        @Override
        public double getA() {
            return 1.0;
        }

        @Override
        public double getRho() {
            return 1.0;
        }

        @Override
        public StiffenerProperties getCopy() {
            return this;
        }
    }

    /** Größte Auslenkung der Steife, wenn nur der letzte Ansatzterm in Steifenrichtung wirkt. */
    private static double amplitude(int direction, int m, int n) {
        double[][] eigenvector = new double[m][n];
        boolean x = direction == StiffenerProperties.X_DIRECTION;
        eigenvector[x ? m - 1 : 0][x ? 0 : n - 1] = 1.0;
        Plate<BucklingInput> plate = plate(m, n);
        Mesh mesh = x
                ? Stiffenerx.getShape(plate, new Stiffener(direction), eigenvector)
                : Stiffenery.getShape(plate, new Stiffener(direction), eigenvector);
        double max = 0.0;
        for (int i = 2; i < mesh.getVertices().length; i += 3) {
            max = Math.max(max, Math.abs(mesh.getVertices()[i]));
        }
        return max;
    }

    @Test
    public void shapeDoesNotDependOnTheOtherNumberOfTerms() {
        for (int direction : new int[]{StiffenerProperties.X_DIRECTION, StiffenerProperties.Y_DIRECTION}) {
            double expected = amplitude(direction, 3, 3);
            boolean x = direction == StiffenerProperties.X_DIRECTION;
            assertEquals(expected, amplitude(direction, x ? 3 : 5, x ? 5 : 3), 1e-6);
            assertEquals(expected, amplitude(direction, x ? 3 : 2, x ? 2 : 3), 1e-6);
        }
    }
}
