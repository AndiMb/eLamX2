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

import de.elamx.laminate.Material;
import de.elamx.laminate.failure.ReserveFactor;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

/**
 * Hält Reservefaktoren, Versagensarten und Netze aller Kriterien fest. Die Werte
 * stehen in reference.txt: Name, dann je Spannung Reservefaktor und Versagensart,
 * dann Anzahl der Netzkoordinaten und die Summen aus Koordinate mal Normale.
 */
public class ReferenceTest {

    private static final double[][] STRESSES = {
        {500.0, 20.0, 30.0}, {500.0, -40.0, -30.0}, {-400.0, 20.0, 30.0}, {-400.0, -40.0, -30.0}, {-900.0, -100.0, 10.0},
        {1500.0, 5.0, 60.0}, {10.0, 50.0, 0.0}, {-10.0, -130.0, 5.0}, {0.0, -60.0, 80.0}, {0.0, 15.0, -70.0}};

    @Test
    public void criteriaKeepTheirValues() throws Exception {
        List<String> names = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(ReferenceTest.class.getResourceAsStream("reference.txt"), StandardCharsets.UTF_8))) {
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                String[] parts = line.split(" ");
                names.add(parts[0]);
                double[] values = values(parts[0]);
                assertEquals(parts.length - 1, values.length);
                for (int ii = 0; ii < values.length; ii++) {
                    double expected = Double.parseDouble(parts[ii + 1]);
                    assertEquals(parts[0] + " " + ii, expected, values[ii], 1e-6 * Math.abs(expected));
                }
            }
        }
        assertEquals(new ArrayList<>(Criteria.names()), names);
    }

    static double[] values(String name) {
        Material m = Criteria.material(name);
        double[] values = new double[2 * STRESSES.length + 4];
        int index = 0;
        for (double[] stress : STRESSES) {
            ReserveFactor rf = Criteria.evaluate(name, m, stress);
            values[index++] = rf.getMinimalReserveFactor();
            values[index++] = rf.getFailureType();
        }
        float[] vertices = Criteria.get(name).getAsMesh(m, 1.0).getVertices();
        float[] normals = Criteria.get(name).getAsMesh(m, 1.0).getNormals();
        values[index] = vertices.length;
        for (int ii = 0; ii < vertices.length; ii++) {
            values[index + 1 + ii % 3] += Math.abs(vertices[ii] * normals[ii]);
        }
        return values;
    }
}
