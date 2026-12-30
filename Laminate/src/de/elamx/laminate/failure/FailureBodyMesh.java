/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.laminate.failure;

import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.view3d.scene.Vector3;
import de.view3d.scene.Mesh;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * Netz eines Versagenskörpers, dessen Flächen und Kanten nur über den
 * Reservefaktor bekannt sind. Die Spalten laufen von den Spitzen auf der Achse
 * der Faserspannung bis zur Ebene ohne Faserspannung. In jeder Spalte liegt ein
 * Punkt genau dort, wo die Versagensart wechselt, und an jedem Knick quer dazu
 * liegt eine Spalte. Jede so begrenzte Fläche hat eigene Punkte und Normalen,
 * Kanten bleiben dadurch scharf und gewölbte Flächen glatt.
 */
final class FailureBodyMesh {

    /** Abstand zur Ebene ohne Faserspannung, bei dem noch die Formeln der jeweiligen Seite gelten */
    private static final double SIDE = 1.0e-6;
    /** Ab dieser Änderung der Steigung, bezogen auf den Wert, ist es ein Knick */
    private static final double KINK = 0.05;
    /** Kleinste Breite einer Fläche in beiden Richtungen des Netzes */
    private static final double MIN_WIDTH = 1.0e-3;

    /** Kleinster Abstand der Winkel, an denen Flächen enden; dichter beieinander fallen sie nicht auf */
    private static final double MIN_DISTANCE = 0.02;

    private final Criterion criterion;
    private final Material material;
    private final int rows;
    private final int columns;
    private final int tensionType;                          // Versagensarten an den Spitzen
    private final int compressionType;
    private final List<Vector3> vertices = new ArrayList<>();
    private final List<Vector3> normals = new ArrayList<>();

    FailureBodyMesh(Criterion criterion, Material material, double quality) {
        this.criterion = criterion;
        this.material = material;
        rows = Math.max(1, (int) (quality * 8));            // je Fläche von der Spitze bis zur Ebene ohne Faserspannung
        columns = Math.max(2, (int) (quality * 30));        // auf dem halben Umfang
        tensionType = getType(1.0, 0.0, 0.0);
        compressionType = getType(-1.0, 0.0, 0.0);
    }

    Mesh create() {
        Double[] ends = getEnds().toArray(new Double[0]);
        int tensionRows = getRows(1.0, ends);
        int compressionRows = getRows(-1.0, ends);
        for (int ii = 1; ii < ends.length; ii++) {
            int count = Math.max(1, (int) Math.round(columns * (ends[ii] - ends[ii - 1]) / Math.PI));
            double[] v = new double[count + 1];
            // Läuft eine Kante am Ende aus, ist sie dort steil und braucht dichtere Spalten
            double start = isTip(ends[ii - 1], ends[ii]) ? 0.0 : 0.5;
            double end = isTip(ends[ii], ends[ii - 1]) ? 1.0 : 0.5;
            for (int jj = 0; jj <= count; jj++) {
                double t = (double) jj / count;
                if (start < end) {
                    double first = Math.cos(start * Math.PI);
                    double last = Math.cos(end * Math.PI);
                    t = (first - Math.cos((start + t * (end - start)) * Math.PI)) / (first - last);
                }
                v[jj] = ends[ii - 1] + (ends[ii] - ends[ii - 1]) * t;
            }
            addStep(addFaces(1.0, v, tensionRows), addFaces(-1.0, v, compressionRows));
        }
        Mesh mesh = new Mesh(vertices.toArray(new Vector3[0]));
        mesh.setNormals(normals.toArray(new Vector3[0]));
        return mesh;
    }

    /** Ob die Kante zwischen den Versagensarten auf dem Weg von other nach v bei v die Ebene ohne Faserspannung erreicht. */
    private boolean isTip(double v, double other) {
        double middle = 0.5 * (v + other);
        return changes(1.0, middle) && !changes(1.0, v) || changes(-1.0, middle) && !changes(-1.0, v);
    }

    /** @return Reihen je Fläche; hat die Seite nur eine Versagensart, reicht eine Fläche von der Spitze bis zur Ebene */
    private int getRows(double side, Double[] ends) {
        for (int ii = 1; ii < ends.length; ii++) {
            if (changes(side, 0.5 * (ends[ii - 1] + ends[ii]))) {
                return rows;
            }
        }
        return 2 * rows;
    }

    /**
     * Richtung zu einem Punkt des Körpers.
     *
     * @param side Vorzeichen der Faserspannung
     * @param v Winkel um die Achse der Faserspannung, 0 bei Zug und Pi bei Druck quer zur Faser
     * @param u 0 an der Spitze, 1 in der Ebene ohne Faserspannung
     */
    private double[] direction(double side, double v, double u) {
        double sin = Math.sin(u * Math.PI / 2.0);
        double normal = Math.cos(v);
        return new double[]{
            side * Math.cos(u * Math.PI / 2.0) * (side > 0.0 ? material.getRParTen() : material.getRParCom()),
            sin * normal * (normal > 0.0 ? material.getRNorTen() : material.getRNorCom()),
            sin * Math.sin(v) * material.getRShear()};
    }

    private ReserveFactor evaluate(double[] stress) {
        double[] strain = {
            stress[0] / material.getEpar() - material.getNue12() * stress[1] / material.getEpar(),
            stress[1] / material.getEnor() - material.getNue12() * stress[0] / material.getEpar(),
            stress[2] / material.getG()};
        return criterion.getCheckedReserveFactor(material, null, new StressStrainState(stress, strain));
    }

    /** @return Kehrwert des Reservefaktors */
    private double exposure(double[] stress) {
        return 1.0 / evaluate(stress).getMinimalReserveFactor();
    }

    private double exposure(double side, double v) {
        return exposure(direction(side, v, 1.0 - SIDE));
    }

    private int getType(double side, double v, double u) {
        return evaluate(direction(side, v, u)).getFailureType();
    }

    private int getTipType(double side) {
        return side > 0.0 ? tensionType : compressionType;
    }

    /** Ob die Versagensart der Spitze vor der Ebene ohne Faserspannung endet. */
    private boolean changes(double side, double v) {
        return getType(side, v, 1.0 - MIN_WIDTH) != getTipType(side);
    }

    /** @return u, bei dem die Versagensart der Spitze endet, 1 ohne Wechsel */
    private double findChange(double side, double v) {
        if (!changes(side, v)) {
            return 1.0;
        }
        double low = 0.0;
        double high = 1.0 - MIN_WIDTH;
        while (high - low > 1.0e-6) {
            double middle = 0.5 * (low + high);
            if (getType(side, v, middle) == getTipType(side)) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return low;
    }

    /** @return Winkel v, an denen Flächen enden */
    private TreeSet<Double> getEnds() {
        TreeSet<Double> ends = new TreeSet<>(List.of(0.0, Math.PI / 2.0, Math.PI));
        int steps = 20;
        double width = (Math.PI / 2.0 - 2.0 * MIN_WIDTH) / steps;
        for (boolean kinks : new boolean[]{false, true}) {
            for (int ii = 0; ii < 4 * steps; ii++) {
                double side = ii < 2 * steps ? 1.0 : -1.0;
                double low = ii / steps % 2 * Math.PI / 2.0 + MIN_WIDTH + ii % steps * width;
                if (kinks) {
                    addEnd(ends, findKink(side, low, low + width));
                } else {
                    addEnd(ends, findEndOfChange(side, low, low + width));
                }
            }
        }
        return ends;
    }

    private static void addEnd(TreeSet<Double> ends, double v) {
        if (!Double.isNaN(v) && ends.subSet(v - MIN_DISTANCE, v + MIN_DISTANCE).isEmpty()) {
            ends.add(v);
        }
    }

    /** Sucht die Stelle, an der die Kante zwischen zwei Versagensarten die Ebene ohne Faserspannung erreicht. */
    private double findEndOfChange(double side, double low, double high) {
        boolean changes = changes(side, low);
        if (changes == changes(side, high)) {
            return Double.NaN;
        }
        while (high - low > 1.0e-7) {
            double middle = 0.5 * (low + high);
            if (changes(side, middle) == changes) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return changes ? high : low;                        // die Fläche läuft hier in einer Spitze aus
    }

    /** Sucht einen Knick des Randes in der Ebene ohne Faserspannung, dort ändert sich die Steigung sprunghaft. */
    private double findKink(double side, double low, double high) {
        double slopeLow = slope(side, low);
        double slopeHigh = slope(side, high);
        while (Math.abs(slopeHigh - slopeLow) > KINK) {
            if (high - low < 1.0e-6) {
                return 0.5 * (low + high);
            }
            double middle = 0.5 * (low + high);
            double slope = slope(side, middle);
            if (Math.abs(slope - slopeLow) > Math.abs(slopeHigh - slope)) {
                high = middle;
                slopeHigh = slope;
            } else {
                low = middle;
                slopeLow = slope;
            }
        }
        return Double.NaN;
    }

    private double slope(double side, double v) {
        double h = 1.0e-7;
        double value = exposure(side, v);
        return (exposure(side, v + h) - value) / (h * value);
    }

    /**
     * Fügt die beiden Flächen einer Seite zwischen den Winkeln v hinzu.
     *
     * @return Punkte in der Ebene ohne Faserspannung
     */
    private double[][] addFaces(double side, double[] v, int rows) {
        // Die Normalen am Rand gelten nur für diese Fläche und werden daher ein wenig weiter innen gebildet
        double[] inner = v.clone();
        inner[0] += 0.02 * (v[1] - v[0]);
        inner[v.length - 1] -= 0.02 * (v[v.length - 1] - v[v.length - 2]);
        // u am Anfang der ersten, zwischen den Flächen und am Ende der zweiten
        double[][] limits = new double[3][v.length];
        double[][] innerLimits = new double[3][v.length];
        for (int jj = 0; jj < v.length; jj++) {
            limits[1][jj] = findChange(side, v[jj]);
            limits[2][jj] = 1.0;
            innerLimits[1][jj] = inner[jj] == v[jj] ? limits[1][jj] : findChange(side, inner[jj]);
            innerLimits[2][jj] = 1.0;
        }
        double[][] last = null;
        for (int face = 0; face < 2; face++) {
            double[][][] points = new double[rows + 1][v.length][];
            Vector3[][] normal = new Vector3[rows + 1][v.length];
            for (int ii = 0; ii <= rows; ii++) {
                for (int jj = 0; jj < v.length; jj++) {
                    double t = (double) ii / rows;
                    double u = limits[face][jj] + t * (limits[face + 1][jj] - limits[face][jj]);
                    double exposure = exposure(direction(side, v[jj], Math.min(u, 1.0 - SIDE)));
                    double[] point = direction(side, v[jj], u);
                    points[ii][jj] = new double[]{u == 1.0 ? 0.0 : point[0] / exposure, point[1] / exposure, point[2] / exposure};
                    double innerT = Math.max(0.1 / rows, Math.min(1.0 - 0.1 / rows, t));
                    double width = innerLimits[face + 1][jj] - innerLimits[face][jj];
                    if (width > 0.0) {
                        normal[ii][jj] = getNormal(direction(side, inner[jj], innerLimits[face][jj] + innerT * width));
                    }
                }
            }
            for (int ii = 0; ii < rows; ii++) {
                for (int jj = 0; jj < v.length - 1; jj++) {
                    add(new double[][]{points[ii][jj], points[ii + 1][jj], points[ii + 1][jj + 1], points[ii][jj + 1]},
                            new Vector3[]{normal[ii][jj], normal[ii + 1][jj], normal[ii + 1][jj + 1], normal[ii][jj + 1]});
                }
            }
            last = points[rows];
        }
        return last;
    }

    /** @return Normale aus der Ableitung der Anstrengung */
    private Vector3 getNormal(double[] stress) {
        double value = exposure(stress);
        double[] size = {material.getRParCom(), material.getRNorCom(), material.getRShear()};
        // Die Anstrengung wächst proportional zur Spannung, die Ableitung zur größten folgt daraus aus den beiden anderen
        int largest = 0;
        for (int ii = 1; ii < 3; ii++) {
            if (Math.abs(stress[ii]) / size[ii] > Math.abs(stress[largest]) / size[largest]) {
                largest = ii;
            }
        }
        double[] gradient = new double[3];
        gradient[largest] = value / stress[largest];
        for (int ii = 0; ii < 3; ii++) {
            if (ii != largest) {
                double[] moved = stress.clone();
                moved[ii] += 1.0e-7 * size[ii];
                gradient[ii] = (exposure(moved) - value) / (moved[ii] - stress[ii]);
                gradient[largest] -= gradient[ii] * stress[ii] / stress[largest];
            }
        }
        return new Vector3(gradient[0], gradient[1], gradient[2]).normalize();
    }

    /** Schließt den Körper, wenn die Formeln für Zug und Druck in Faserrichtung bei Spannung 0 verschiedene Werte haben. */
    private void addStep(double[][] tension, double[][] compression) {
        for (int jj = 0; jj < tension.length - 1; jj++) {
            double difference = 0.0;
            for (int kk = jj; kk < jj + 2; kk++) {
                difference += Math.hypot(tension[kk][1], tension[kk][2]) / Math.hypot(compression[kk][1], compression[kk][2]) - 1.0;
            }
            if (Math.abs(difference) > 1.0e-5) {
                Vector3 normal = new Vector3(difference > 0.0 ? -1.0 : 1.0, 0.0, 0.0);
                add(new double[][]{tension[jj], tension[jj + 1], compression[jj + 1], compression[jj]}, new Vector3[]{normal, normal, normal, normal});
            }
        }
    }

    /** Fügt ein Viereck und sein Spiegelbild für Schub in Gegenrichtung hinzu, sofern es eine Fläche hat. */
    private void add(double[][] points, Vector3[] normal) {
        Vector3[] p = new Vector3[4];
        for (int ii = 0; ii < 4; ii++) {
            p[ii] = new Vector3(points[ii][0], points[ii][1], points[ii][2]);
        }
        Vector3 cross = p[2].add(p[0].multiply(-1.0)).cross(p[3].add(p[1].multiply(-1.0)));
        double area = Math.sqrt(dot(cross, cross));
        if (!(area > 1.0e-9 * material.getRShear() * material.getRShear())) {
            return;
        }
        double direction = 0.0;
        for (Vector3 n : normal) {
            direction += n == null ? 0.0 : dot(cross, n);
        }
        boolean outside = direction > 0.0;
        for (int mirror = 1; mirror >= -1; mirror -= 2) {
            for (int ii = 0; ii < 4; ii++) {
                int index = outside == mirror > 0 ? ii : 3 - ii;        // Umlaufsinn von außen gesehen gegen den Uhrzeiger
                vertices.add(new Vector3(p[index].x(), p[index].y(), mirror * p[index].z()));
                Vector3 n = normal[index];                              // fehlt, wo die Fläche keine Breite hat
                normals.add(n == null ? null : new Vector3(n.x(), n.y(), mirror * n.z()));
            }
        }
    }

    private static double dot(Vector3 a, Vector3 b) {
        return a.x() * b.x() + a.y() * b.y() + a.z() * b.z();
    }
}
