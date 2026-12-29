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
package de.elamx.sandwich;

import java.util.Arrays;
import java.util.List;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;

/**
 * Aufgabe für den FE-Kern.
 *
 * @param x Netzlinien
 * @param y Netzlinien
 * @param layers Elementlagen von unten nach oben mit ihren Schichten, ebenfalls von unten nach oben
 * @param edges Ränder x = min, x = max, y = min, y = max
 * @param loads Flächenlasten
 * @param membrane n_x, n_y, n_xy
 * @param modes gesuchte Beulwerte, 0 ohne Beulrechnung
 * @param strip Streifen zum Knittern: in x periodisch, in y überall gleich
 */
record KernelInput(double[] x, double[] y, List<List<Ply>> layers, EdgeSupport[] edges, List<Load> loads, double[] membrane, int modes, boolean strip) {

    /**
     * Schicht mit E1, E2, E3, nu12, nu13, nu23, G12, G13, G23.
     *
     * @param angle Winkel von der x-Achse zur 1-Richtung in Grad
     */
    record Ply(double thickness, double angle, double... constants) {
        DoubleStream values() {
            return DoubleStream.concat(DoubleStream.of(thickness, angle), Arrays.stream(constants));
        }
    }

    /** Flächenlast auf den Elementen, deren Mitte im Rechteck liegt, positiv in z-Richtung */
    record Load(boolean top, double x0, double x1, double y0, double y1, double value) {
    }

    /** Reihenfolge wie beim Lesen in {@code lib.rs} */
    int[] integers() {
        IntStream.Builder i = IntStream.builder();
        i.add(strip ? 1 : 0).add(modes);
        for (EdgeSupport edge : edges) {
            i.add(edge.ordinal());
        }
        i.add(x.length).add(y.length);
        i.add(loads.size());
        for (Load load : loads) {
            i.add(load.top ? 1 : 0);
        }
        i.add(layers.size());
        for (List<Ply> layer : layers) {
            i.add(layer.size());
        }
        return i.build().toArray();
    }

    double[] doubles() {
        DoubleStream.Builder d = DoubleStream.builder();
        for (double[] part : new double[][]{x, y, membrane}) {
            for (double value : part) {
                d.add(value);
            }
        }
        for (Load load : loads) {
            d.add(load.x0).add(load.x1).add(load.y0).add(load.y1).add(load.value);
        }
        for (List<Ply> layer : layers) {
            for (Ply ply : layer) {
                ply.values().forEach(d::add);
            }
        }
        return d.build().toArray();
    }
}
