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
package de.elamx.sandwichui;

import de.elamx.core.GlobalProperties;
import de.elamx.sandwich.Quantity;
import de.elamx.sandwich.SandwichInput;
import de.elamx.sandwich.SandwichResult;
import de.elamx.sandwich.Structure;
import de.view3d.Arrow;
import de.view3d.ArrowData;
import de.view3d.scene.ColorRGBA;
import de.view3d.scene.Label;
import de.view3d.scene.Mesh;
import de.view3d.scene.Node;
import de.view3d.scene.Vector3;
import java.awt.Color;
import java.awt.Font;
import java.awt.font.TextAttribute;
import java.text.AttributedString;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Dreidimensionale Struktur, verformt und gefärbt. Die Seiten zeigen Deckschichten und Kern. */
final class SandwichShape {

    private static final ColorRGBA FACE = new ColorRGBA(0.33f, 0.40f, 0.44f, 1.0f);
    private static final ColorRGBA CORE = new ColorRGBA(0.93f, 0.82f, 0.60f, 1.0f);
    private static final ColorRGBA UNDEFINED = new ColorRGBA(0.6f, 0.6f, 0.6f, 1.0f);
    /** Größte dargestellte Verschiebung im Verhältnis zur längeren Seite */
    private static final double DEFORMATION = 0.08;

    /** Verschiebung einer Stelle: Ebene, Gitterpunkt, Richtung */
    private interface Displacement {
        double get(int surface, int i, int j, int direction);
    }

    private interface Coloring {
        ColorRGBA get(int i, int j);
    }

    private final double[] x;
    private final double[] y;
    /** Höhen der Schichtgrenzen von unten nach oben, in der Mitte die Kernmitte */
    private final double[] z;
    private final double size;
    private final Displacement displacement;
    private final double scale;
    private final List<Vector3> vertices = new ArrayList<>();
    private final List<ColorRGBA> colors = new ArrayList<>();
    private double minimum = Double.NaN;
    private double maximum = Double.NaN;

    private SandwichShape(double[] x, double[] y, double[] thickness, Displacement displacement, double factor) {
        this.x = x;
        this.y = y;
        double half = thickness[1] / 2.0;
        z = new double[]{-half - thickness[0], -half, 0.0, half, half + thickness[2]};
        size = Math.max(x[x.length - 1] - x[0], y[y.length - 1] - y[0]);
        this.displacement = displacement;
        double largest = 0.0;
        for (int surface = 0; surface < 3; surface++) {
            for (int i = 0; i < x.length; i++) {
                for (int j = 0; j < y.length; j++) {
                    for (int d = 0; d < 3; d++) {
                        largest = Math.max(largest, Math.abs(displacement.get(surface, i, j, d)));
                    }
                }
            }
        }
        scale = largest > 0.0 ? factor * DEFORMATION * size / largest : 0.0;
    }

    /** Struktur ohne Ergebnis */
    static SandwichShape undeformed(SandwichInput input, double lower, double upper) {
        double l = input.get(Quantity.LENGTH) / 2.0;
        double w = input.get(Quantity.WIDTH) / 2.0;
        double[] thickness = {lower, input.get(Quantity.CORE_THICKNESS), upper};
        SandwichShape shape = new SandwichShape(new double[]{-l, 0.0, l}, new double[]{-w, 0.0, w}, thickness, (s, i, j, d) -> 0.0, 1.0);
        shape.build((i, j) -> FACE);
        return shape;
    }

    /**
     * @param mode Nummer der Beulform bei {@link ResultField#MODE}
     * @param factor Faktor auf die Überhöhung
     */
    static SandwichShape of(SandwichResult result, ResultField field, int mode, double factor) {
        Displacement displacement = field == ResultField.MODE ? (s, i, j, d) -> result.getModeDisplacement(mode, s, i, j, d) : result::getDisplacement;
        SandwichShape shape = new SandwichShape(result.getX(), result.getY(), result.getThickness(), displacement, factor);
        shape.build(field.isReserve() ? shape.reserveColors(result, field.getPart()) : null);
        return shape;
    }

    List<Mesh> getMeshes() {
        Mesh mesh = new Mesh(vertices.toArray(new Vector3[0]));
        mesh.setColors(colors.toArray(new ColorRGBA[0]));
        return new ArrayList<>(List.of(mesh));
    }

    /**
     * Auflagerkräfte und Lasten der Biegeprobe als Pfeile an der verformten Probe, wie bei den Platten.
     *
     * @return {@code null}, wenn es keine gibt
     */
    Node getForces(SandwichInput input) {
        double force = input.get(Quantity.FORCE);
        if (input.getStructure() != Structure.BENDING || force == 0.0) {
            return null;
        }
        Node group = new Node();
        double support = input.get(Quantity.SUPPORT_SPAN) / 2.0;
        double load = input.get(Quantity.LOAD_SPAN) / 2.0;
        addForce(group, -support, 0, force / 2.0);
        addForce(group, support, 0, force / 2.0);
        if (load > 0.0) {
            addForce(group, -load, z.length - 1, -force / 2.0);
            addForce(group, load, z.length - 1, -force / 2.0);
        } else {
            addForce(group, 0.0, z.length - 1, -force);
        }
        return group;
    }

    /** Eine Linienlast über die Breite: je ein Pfeil an den Rändern, dazwischen der Betrag der ganzen Linie. */
    private void addForce(Node group, double position, int level, double force) {
        int column = 0;
        for (int i = 1; i < x.length; i++) {
            column = Math.abs(x[i] - position) < Math.abs(x[column] - position) ? i : column;
        }
        // Ohne Ergebnis ist das Gitter grob, die Stelle stimmt trotzdem
        double shift = (position - x[column]) / size;
        float direction = (float) Math.signum(force);
        // Der Pfeil liegt immer außerhalb der Probe
        int reference = (level == 0) == (force > 0.0) ? ArrowData.POSREF_TIP : ArrowData.POSREF_TAIL;
        for (int j : new int[]{0, y.length - 1}) {
            Vector3 point = point(column, j, level);
            group.attachChild(new Arrow(new ArrowData(new float[]{(float) (point.x() + shift), (float) point.y(), (float) point.z()},
                    new float[]{0.0f, 0.0f, direction}, 1.0f, reference, 1)));
        }
        Vector3 point = point(column, y.length / 2, level);
        AttributedString caption = new AttributedString(GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_FORCE).format(Math.abs(force)));
        caption.addAttribute(TextAttribute.SIZE, 16);
        caption.addAttribute(TextAttribute.FAMILY, Font.SANS_SERIF);
        double outside = (level == 0 ? -1.0 : 1.0) * (Arrow.getLength() + 0.01);
        group.attachChild(new Label(caption, Color.BLACK, new Vector3(point.x() + shift, point.y(), point.z() + outside)));
    }

    /** @return kleinster dargestellter Wert, {@code NaN} ohne Werte */
    double getMinimum() {
        return minimum;
    }

    double getMaximum() {
        return maximum;
    }

    /** Farbe nach der Ausnutzung: rot ist die am höchsten beanspruchte Stelle, spätestens beim Reservefaktor 1 */
    private Coloring reserveColors(SandwichResult result, int part) {
        double smallest = Double.POSITIVE_INFINITY;
        double largest = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < x.length - 1; i++) {
            for (int j = 0; j < y.length - 1; j++) {
                double value = result.getFieldReserve(part, i, j);
                if (!Double.isNaN(value)) {
                    smallest = Math.min(smallest, value);
                    largest = Math.max(largest, value);
                }
            }
        }
        if (largest > Double.NEGATIVE_INFINITY) {
            minimum = smallest;
            maximum = largest;
        }
        double full = Math.max(1.0, smallest);
        return (i, j) -> {
            double value = result.getFieldReserve(part, i, j);
            return Double.isNaN(value) ? UNDEFINED : rainbow(Double.isInfinite(value) ? 0.0 : Math.min(1.0, full / value));
        };
    }

    /** @param fieldColors Farbe je Feld oder {@code null} für die Durchbiegung an den Punkten */
    private void build(Coloring fieldColors) {
        int nx = x.length - 1;
        int ny = y.length - 1;
        for (int level : new int[]{0, z.length - 1}) {
            int surface = level == 0 ? SandwichResult.BOTTOM : SandwichResult.TOP;
            Coloring points = fieldColors == null ? deflectionColors(surface) : null;
            for (int i = 0; i < nx; i++) {
                for (int j = 0; j < ny; j++) {
                    int[][] corners = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
                    for (int[] c : corners) {
                        vertices.add(point(c[0], c[1], level));
                        colors.add(points == null ? fieldColors.get(i, j) : points.get(c[0], c[1]));
                    }
                }
            }
        }
        for (int i = 0; i < nx; i++) {
            addSide(i, 0, i + 1, 0);
            addSide(i, ny, i + 1, ny);
        }
        for (int j = 0; j < ny; j++) {
            addSide(0, j, 0, j + 1);
            addSide(nx, j, nx, j + 1);
        }
    }

    private Coloring deflectionColors(int surface) {
        double[] w = new double[x.length * y.length];
        for (int i = 0; i < x.length; i++) {
            for (int j = 0; j < y.length; j++) {
                w[i * y.length + j] = displacement.get(surface, i, j, 2);
            }
        }
        minimum = Arrays.stream(w).min().orElse(0.0);
        maximum = Arrays.stream(w).max().orElse(0.0);
        double range = maximum - minimum;
        double low = minimum;
        return (i, j) -> rainbow(range > 0.0 ? (w[i * y.length + j] - low) / range : 0.0);
    }

    private void addSide(int i0, int j0, int i1, int j1) {
        for (int level = 0; level < z.length - 1; level++) {
            ColorRGBA color = level == 0 || level == z.length - 2 ? FACE : CORE;
            vertices.addAll(List.of(point(i0, j0, level), point(i1, j1, level), point(i1, j1, level + 1), point(i0, j0, level + 1)));
            colors.addAll(List.of(color, color, color, color));
        }
    }

    private Vector3 point(int i, int j, int level) {
        int surface = level < 2 ? SandwichResult.BOTTOM : level == 2 ? SandwichResult.MIDDLE : SandwichResult.TOP;
        return new Vector3((x[i] + scale * displacement.get(surface, i, j, 0)) / size, (y[j] + scale * displacement.get(surface, i, j, 1)) / size,
                (z[level] + scale * displacement.get(surface, i, j, 2)) / size);
    }

    /** @param value 0 = blau, 1 = rot; wie in den Plattenmodulen */
    static ColorRGBA rainbow(double value) {
        double v = 4.0 * Math.clamp(value, 0.0, 1.0);
        return new ColorRGBA((float) Math.clamp(v - 2.0, 0.0, 1.0), (float) Math.clamp(v < 2.0 ? v : 4.0 - v, 0.0, 1.0), (float) Math.clamp(2.0 - v, 0.0, 1.0), 1.0f);
    }
}
