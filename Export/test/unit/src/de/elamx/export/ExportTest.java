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
package de.elamx.export;

import static org.junit.Assert.assertEquals;

import de.elamx.export.Nastran.NastranExport;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import java.util.ArrayList;
import java.util.List;
import org.junit.Test;

public class ExportTest {

    private static final double[] ANGLES = {0.0, 30.0, 80.0};

    private static Laminat createLaminate(boolean symmetric, boolean middleLayer, boolean invertZ, double offset) {
        Laminat laminate = new Laminat("1", "Laminat", false);
        DefaultMaterial cfk = new DefaultMaterial("2", "CFK", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        DefaultMaterial gfk = new DefaultMaterial("3", "GFK", 45000.0, 12000.0, 0.28, 5000.0, 2.0E-9, false);
        double[] thicknesses = {0.125, 0.25, 0.5};
        for (int ii = 0; ii < ANGLES.length; ii++) {
            laminate.addLayer(new DataLayer("L" + ii, "Lage", ii == 1 ? gfk : cfk, ANGLES[ii], thicknesses[ii]));
        }
        laminate.setSymmetric(symmetric);
        laminate.setWithMiddleLayer(middleLayer);
        laminate.setInvertZ(invertZ);
        laminate.setOffset(offset);
        return laminate;
    }

    private static List<Double> getAngles(boolean symmetric, boolean middleLayer, boolean invertZ) {
        List<Double> angles = new ArrayList<>();
        for (Layer layer : new NastranExport(createLaminate(symmetric, middleLayer, invertZ, 0.0)).getAllLayers()) {
            angles.add(layer.getAngle());
        }
        return angles;
    }

    @Test
    public void invertedLaminatesAreInvertedOnce() {
        assertEquals(List.of(0.0, 30.0, 80.0, 80.0, 30.0, 0.0), getAngles(true, false, true));
        assertEquals(List.of(0.0, 30.0, 80.0, 30.0, 0.0), getAngles(true, true, true));
        assertEquals(List.of(80.0, 30.0, 0.0), getAngles(false, false, true));
        assertEquals(List.of(0.0, 30.0, 80.0), getAngles(false, false, false));
    }
}
