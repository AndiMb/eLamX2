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

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Material;
import de.view3d.scene.Mesh;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.function.Supplier;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

/**
 * Netze der Kriterien, deren Versagenskörper aus Flächen je Versagensart
 * besteht: Die Kanten zwischen den Flächen müssen im Netz liegen.
 */
@RunWith(Parameterized.class)
public class FailureBodyMeshTest {

    @Parameterized.Parameters(name = "{0}")
    public static Collection<String> criteria() {
        return Arrays.asList("TsaiHill", "AbaqusAzziTsaiHill", "MaxStrain", "AutodeskHashin", "LSDYNAChangChang",
                "LSDYNATsaiWu", "LSDYNADaimlerCamanho", "LSDYNADaimlerPinho");
    }

    /** Bei ausgefallenen Verhältnissen der Festigkeiten zählt nur, dass das Netz geschlossen ist und auf der Fläche liegt */
    private static final double UNUSUAL = 0.3;

    private final String name;

    public FailureBodyMeshTest(String name) {
        this.name = name;
    }

    @Test
    public void typicalMaterial() {
        check(Criteria.cfrp(), name.equals("LSDYNADaimlerPinho") ? 0.03 : 0.006);
    }

    @Test
    public void anyMaterial() {
        Random random = new Random(7);
        int checked = 0;
        for (int ii = 0; ii < 60; ii++) {
            DefaultMaterial m = random(random);
            boolean usual = ii % 2 == 0;
            if (usual) {
                m.setRParTen(600.0 + 1500.0 * random.nextDouble());
                m.setRParCom(m.getRNorCom() * (3.0 + 5.0 * random.nextDouble()));
                m.setRShear(m.getRNorCom() * (0.35 + 0.5 * random.nextDouble()));
            }
            if (Criteria.get(name).getInputError(m) == null) {
                check(m, usual ? (name.equals("LSDYNADaimlerPinho") ? 0.2 : 0.08) : UNUSUAL);
                checked++;
            }
        }
        assertTrue("" + checked, checked > 20);
    }

    /** Der Reservefaktor des Faserzugs springt für beta &gt; 1 bei Spannung 0 in Faserrichtung. */
    @Test
    public void stepAtZeroFibreStress() {
        for (double value : new double[]{0.0, 0.5, 1.0, 1.5, 4.0}) {
            DefaultMaterial m = Criteria.cfrp();
            for (String key : new ArrayList<>(m.getAdditionalValueKeySet())) {
                if (key.endsWith(".beta") || key.endsWith("AutodeskHashin.alp")) {
                    m.putAdditionalValue(key, value);
                }
            }
            check(m, 0.03);
        }
    }

    @Test
    public void qualityRefinesTheMesh() {
        Material m = Criteria.cfrp();
        int last = 0;
        for (double quality : new double[]{0.01, 0.5, 1.0, 2.0}) {
            int count = Criteria.get(name).getAsMesh(m, quality).getVertexCount();
            assertTrue(quality + ": " + count, name.equals("MaxStrain") ? count == 24 : count > last);
            last = count;
        }
    }

    @Test
    public void noMeshWithoutStrengths() {
        DefaultMaterial m = Criteria.cfrp();
        m.setRShear(0.0);
        if (Criteria.get(name).getInputError(m) != null) {
            assertEquals(0, Criteria.get(name).getAsMesh(m, 1.0).getVertexCount());
        }
    }

    private void check(Material m, double maxDeviation) {
        String text = name + " Rt||=" + m.getRParTen() + " Rc||=" + m.getRParCom() + " Rt=" + m.getRNorTen() + " Rc=" + m.getRNorCom() + " S=" + m.getRShear() + " ";
        Mesh mesh = Criteria.get(name).getAsMesh(m, 1.0);
        float[] v = mesh.getVertices();
        float[] n = mesh.getNormals();
        double[] size = new double[3];
        for (int ii = 0; ii < v.length; ii++) {
            assertTrue(Float.isFinite(v[ii]) && Float.isFinite(n[ii]));
            size[ii % 3] = Math.max(size[ii % 3], Math.abs(v[ii]));
        }
        for (int ii = 0; ii < v.length; ii += 12) {
            double[][] p = new double[4][3];
            double[] middle = new double[3];
            for (int kk = 0; kk < 12; kk++) {
                p[kk / 3][kk % 3] = v[ii + kk] / size[kk % 3];
                middle[kk % 3] += v[ii + kk] / 4.0;
            }
            // die Seiten für Zug und Druck können sehr verschieden groß sein
            double[] scale = {middle[0] > 0.0 ? m.getRParTen() : m.getRParCom(), middle[1] > 0.0 ? m.getRNorTen() : m.getRNorCom(), m.getRShear()};
            for (double[] corner : p) {
                for (int kk = 0; kk < 3; kk++) {
                    corner[kk] *= size[kk] / scale[kk];
                }
            }
            double[] normal = cross(minus(p[2], p[0]), minus(p[3], p[1]));
            double area = Math.sqrt(dot(normal, normal));
            Supplier<String> where = () -> text + Arrays.toString(middle) + " ";
            check(area > 1e-9, () -> where.get() + "Fläche " + area);
            double deviation = 1.0 - exposure(m, middle, middle[0] > 0.0 ? 1.0 : -1.0);
            boolean step = Math.abs(middle[0]) < 1e-6 * size[0];
            check(step || Math.abs(deviation) < maxDeviation, () -> where.get() + "Mitte " + deviation);
            for (int kk = 0; kk < 4; kk++) {
                double[] point = {v[ii + 3 * kk], v[ii + 3 * kk + 1], v[ii + 3 * kk + 2]};
                double plus = exposure(m, point, 1.0);
                double minus = exposure(m, point, -1.0);
                check(Math.min(plus, minus) < 1.0 + 1e-5 && Math.max(plus, minus) > 1.0 - 1e-5,
                        () -> where.get() + "Punkt " + Arrays.toString(point) + " " + plus + " " + minus);
                double[] own = {n[ii + 3 * kk], n[ii + 3 * kk + 1], n[ii + 3 * kk + 2]};
                assertEquals(1.0, Math.sqrt(dot(own, own)), 1e-5);
                double[] scaled = {own[0] * scale[0], own[1] * scale[1], own[2] * scale[2]};
                double cos = dot(scaled, normal) / area / Math.sqrt(dot(scaled, scaled));
                check(cos > 0.6 || maxDeviation == UNUSUAL, () -> where.get() + "Normale " + Arrays.toString(own) + " cos " + cos);
            }
        }
        assertClosed(text, v, size);
    }

    private static void check(boolean condition, Supplier<String> text) {
        if (!condition) {
            fail(text.get());
        }
    }

    /** Größte Anstrengung ist 1/Reservefaktor; bei Spannung 0 in Faserrichtung gilt der Wert der angegebenen Seite. */
    private double exposure(Material m, double[] stress, double side) {
        double x = Math.abs(stress[0]) < 1e-6 * m.getRParTen() ? side * 1e-6 * m.getRParTen() : stress[0];
        return 1.0 / Criteria.rf(name, m, x, stress[1], stress[2]);
    }

    /** Jede Kante gehört zu genau zwei Vierecken, sonst hat die Fläche ein Loch. */
    private static void assertClosed(String text, float[] v, double[] size) {
        List<double[]> points = new ArrayList<>();
        TreeMap<Double, List<Integer>> sorted = new TreeMap<>();                // Nummern der Punkte je Koordinate quer zur Faser
        Map<Long, Integer> edges = new HashMap<>();
        int[] number = new int[v.length / 3];
        for (int ii = 0; ii < number.length; ii++) {
            double[] p = {v[3 * ii] / size[0], v[3 * ii + 1] / size[1], v[3 * ii + 2] / size[2]};
            number[ii] = sorted.subMap(p[1] - 1e-5, p[1] + 1e-5).values().stream().flatMap(List::stream)
                    .filter(k -> Math.abs(points.get(k)[0] - p[0]) < 1e-5 && Math.abs(points.get(k)[2] - p[2]) < 1e-5).findFirst().orElse(points.size());
            if (number[ii] == points.size()) {
                points.add(p);
                sorted.computeIfAbsent(p[1], key -> new ArrayList<>()).add(number[ii]);
            }
        }
        for (int ii = 0; ii < number.length; ii++) {
            long a = number[ii];
            long b = number[ii - ii % 4 + (ii + 1) % 4];
            if (a != b) {
                edges.merge(Math.min(a, b) << 32 | Math.max(a, b), 1, Integer::sum);
            }
        }
        edges.forEach((edge, count) -> check(count % 2 == 0, () -> text + "Kante " + Arrays.toString(points.get((int) (edge >> 32))) + " "
                + Arrays.toString(points.get((int) (long) edge))));
    }

    private static DefaultMaterial random(Random random) {
        DefaultMaterial m = Criteria.cfrp();
        m.setEnor(m.getEpar() * (0.03 + 0.97 * random.nextDouble()));
        m.setG(m.getEpar() * (0.02 + 0.4 * random.nextDouble()));
        m.setRParTen(100.0 + 2000.0 * random.nextDouble());
        m.setRParCom(400.0 + 1200.0 * random.nextDouble());
        m.setRNorTen(20.0 + 100.0 * random.nextDouble());
        m.setRNorCom(40.0 + 260.0 * random.nextDouble());
        m.setRShear(20.0 + 130.0 * random.nextDouble());
        for (String key : new ArrayList<>(m.getAdditionalValueKeySet())) {
            m.putAdditionalValue(key, m.getAdditionalValue(key) == 0.0 ? 2.0 * random.nextDouble() : m.getAdditionalValue(key) * (0.7 + 0.6 * random.nextDouble()));
        }
        return m;
    }

    private static double[] minus(double[] a, double[] b) {
        return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]};
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }
}
