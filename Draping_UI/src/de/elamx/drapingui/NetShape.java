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
package de.elamx.drapingui;

import de.elamx.draping.DrapedNet;
import de.elamx.draping.Fabric;
import de.elamx.draping.Surface;
import de.view3d.scene.ColorRGBA;
import de.view3d.scene.Line;
import de.view3d.scene.Mesh;
import de.view3d.scene.Point;
import de.view3d.scene.Spatial;
import de.view3d.scene.Vector3;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Netz und Körper für die 3D-Ansicht. Die Geometrie entsteht im Hintergrund,
 * eingefärbt wird erst mit der gemeinsamen Skala.
 */
final class NetShape {

    /** Unterteilung des Körpers je Richtung */
    private static final int BODY_STEPS = 48;
    /** Gezeichnete Fäden je Richtung, etwa; bei feinen Netzen nur jeder zweite, dritte ... */
    private static final int YARNS = 30;
    /** Der Körper liegt um diesen Teil seiner Größe unter dem Netz, sonst schiene er stellenweise durch. */
    private static final double SINK = 0.006;
    private static final double LIFT = 0.02;
    private static final ColorRGBA BODY = new ColorRGBA(0.72f, 0.74f, 0.76f, 1.0f);
    private static final ColorRGBA YARN = new ColorRGBA(0.1f, 0.15f, 0.2f, 0.45f);
    private static final ColorRGBA START_YARN = new ColorRGBA(0.05f, 0.05f, 0.05f, 1.0f);
    private static final ColorRGBA START = new ColorRGBA(0.05f, 0.05f, 0.05f, 1.0f);
    /** Kräftiges Violett, kommt in keiner Farbskala vor */
    static final Color SPOT = new Color(0xB0179B);

    private final DrapedNet net;
    private final double scale;
    private final float[] vertices;
    /** Zahl der Vierecke bis einschließlich dieser Masche */
    private final int[] ends;
    private final List<Spatial> fixed = new ArrayList<>();

    /** @param scale Maßstab der Ansicht je mm */
    NetShape(DrapedNet net, double scale) {
        this.net = net;
        this.scale = scale;
        int cells = net.getCellCount();
        ends = new int[cells];
        float[] v = new float[12 * (cells + 16)];
        int quads = 0;
        for (int c = 0; c < cells; c++) {
            double[] o = net.getOutline(c);
            // Vieleck am Rand als Fächer aus Vierecken, das letzte darf ein Dreieck sein
            for (int k = 2; k < o.length / 2; k += 2) {
                if (12 * (quads + 1) > v.length) {
                    v = Arrays.copyOf(v, 2 * v.length);
                }
                int[] corners = {0, k - 1, k, Math.min(k + 1, o.length / 2 - 1)};
                for (int q = 0; q < 4; q++) {
                    double[] p = net.getPoint(c, o[2 * corners[q]], o[2 * corners[q] + 1]);
                    for (int d = 0; d < 3; d++) {
                        v[12 * quads + 3 * q + d] = (float) (scale * p[d]);
                    }
                }
                quads++;
            }
            ends[c] = quads;
        }
        vertices = Arrays.copyOf(v, 12 * quads);
        fixed.add(createBody());
        addYarns();
    }

    private Mesh createBody() {
        Surface s = net.getInput().surface();
        int n = BODY_STEPS;
        double sink = SINK * s.getSize();
        Vector3[] p = new Vector3[(n + 1) * (n + 1)];
        Vector3[] m = new Vector3[p.length];
        for (int i = 0; i <= n; i++) {
            for (int j = 0; j <= n; j++) {
                double[] x = s.getPoint(2.0 * i / n - 1.0, 2.0 * j / n - 1.0);
                double[] normal = s.getNormal(x);
                p[i * (n + 1) + j] = new Vector3(scale * (x[0] - sink * normal[0]), scale * (x[1] - sink * normal[1]), scale * (x[2] - sink * normal[2]));
                m[i * (n + 1) + j] = new Vector3(normal[0], normal[1], normal[2]);
            }
        }
        Vector3[] points = new Vector3[4 * n * n];
        Vector3[] directions = new Vector3[points.length];
        int k = 0;
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                int a = i * (n + 1) + j;
                for (int q : new int[]{a, a + n + 1, a + n + 2, a + 1}) {
                    points[k] = p[q];
                    directions[k++] = m[q];
                }
            }
        }
        Mesh mesh = new Mesh(points);
        mesh.setNormals(directions);
        mesh.setColor(BODY);
        return mesh;
    }

    private void addYarns() {
        int imin = 0, imax = 0, jmin = 0, jmax = 0;
        for (int c = 0; c < net.getCellCount(); c++) {
            imin = Math.min(imin, net.getWarpIndex(c));
            imax = Math.max(imax, net.getWarpIndex(c) + 1);
            jmin = Math.min(jmin, net.getWeftIndex(c));
            jmax = Math.max(jmax, net.getWeftIndex(c) + 1);
        }
        int step = Math.max(1, (int) Math.round(Math.max(imax - imin, jmax - jmin) / (double) YARNS));
        for (int j = -(-jmin / step) * step; j <= jmax; j += step) {
            addYarn(imin, imax, j, true);
        }
        // Quer zu UD-Fasern gibt es keine Fäden, nur die Querlinie durch den Startpunkt
        if (net.getInput().fabric() == Fabric.UNIDIRECTIONAL) {
            addYarn(jmin, jmax, 0, false);
        } else {
            for (int i = -(-imin / step) * step; i <= imax; i += step) {
                addYarn(jmin, jmax, i, false);
            }
        }
    }

    /** Ein Faden, unterbrochen, wo er das Bauteil verlässt */
    private void addYarn(int from, int to, int number, boolean warp) {
        List<Vector3> points = new ArrayList<>();
        ColorRGBA color = number == 0 ? START_YARN : YARN;
        float width = number == 0 ? 2.0f : 1.0f;
        for (int k = from; k < to; k++) {
            int cell = warp ? net.getCell(k, number) : net.getCell(number, k);
            double side = 0.0;
            if (cell < 0 || !net.isComplete(cell)) {
                int other = warp ? net.getCell(k, number - 1) : net.getCell(number - 1, k);
                if (other >= 0 && net.isComplete(other)) {
                    cell = other;
                    side = 1.0;
                } else {
                    cell = -1;
                }
            }
            if (cell < 0) {
                addLine(points, color, width);
                points.clear();
                continue;
            }
            if (points.isEmpty()) {
                points.add(vector(warp ? net.getPoint(cell, 0.0, side) : net.getPoint(cell, side, 0.0)));
            }
            points.add(vector(warp ? net.getPoint(cell, 1.0, side) : net.getPoint(cell, side, 1.0)));
        }
        addLine(points, color, width);
    }

    private void addLine(List<Vector3> points, ColorRGBA color, float width) {
        if (points.size() > 1) {
            fixed.add(new Line(points, color, width));
        }
    }

    private Vector3 vector(double[] p) {
        return new Vector3(scale * p[0], scale * p[1], scale * p[2]);
    }

    /** Hebt eine Markierung an, sonst verdeckte die geneigte Fläche einen Teil davon. */
    private Vector3 raise(double[] p, double[] normal) {
        double d = LIFT * net.getInput().surface().getSize();
        return vector(new double[]{p[0] + d * normal[0], p[1] + d * normal[1], p[2] + d * normal[2]});
    }

    /**
     * @param limit wie in {@link Quantity#getColor}
     * @param spot markierte Masche oder -1
     */
    List<Spatial> getShapes(Quantity quantity, double limit, int spot) {
        int quad = 0;
        ColorRGBA[] colors = new ColorRGBA[vertices.length / 3];
        for (int cell = 0; cell < ends.length; cell++) {
            ColorRGBA color = ColorRGBA.of(quantity.getColor(quantity.get(net, cell), limit), 1.0f);
            for (; quad < ends[cell]; quad++) {
                Arrays.fill(colors, 4 * quad, 4 * quad + 4, color);
            }
        }
        Mesh mesh = new Mesh(vertices);
        // Ohne Normalen und damit unbeleuchtet: Schatten sähen aus wie größere Scherwinkel
        mesh.setColors(colors);
        List<Spatial> shapes = new ArrayList<>(fixed);
        shapes.add(mesh);
        Surface s = net.getInput().surface();
        double[] start = s.getPoint(net.getInput().startU(), net.getInput().startV());
        shapes.add(new Point(raise(start, s.getNormal(start)), START, 9.0f));
        if (spot >= 0) {
            shapes.add(new Point(raise(net.getPoint(spot, 0.5, 0.5), net.getNormal(spot, 0.5, 0.5)), ColorRGBA.of(SPOT, 1.0f), 11.0f));
        }
        return shapes;
    }
}
