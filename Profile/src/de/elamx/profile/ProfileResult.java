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
package de.elamx.profile;

import de.elamx.core.RawResult;
import java.util.List;

/**
 * Ergebnis des Profils.
 *
 * @param y Schwerpunkt
 * @param z Schwerpunkt
 * @param eiMin kleinere Hauptsteifigkeit, maßgebend für das Knicken
 * @param mass Masse je Länge
 * @param columnLoad Knicklast
 * @param walls Ergebnis je Wand
 * @param columnReserve {@code NaN} ohne Druckkraft
 * @param stiffener Ersatzwerte für eine Steife
 */
public record ProfileResult(double ea, double y, double z, double eiY, double eiZ, double eiYZ, double eiMin, double gj, double mass, double columnLoad,
        List<Wall> walls, double columnReserve, Stiffener stiffener, RawResult raw) {

    /**
     * Ergebnis einer Wand.
     *
     * @param n1 Kraft je Breite am ersten Punkt
     * @param n2 Kraft je Breite am zweiten Punkt
     * @param shear Schubfluss, nur bei geschlossenen Profilen
     * @param bucklingLoad Beullast als Druckkraft je Breite, {@code NaN}, wenn die Wand nicht für sich beult
     * @param bucklingReserve {@code NaN} ohne Druck
     * @param strengthReserve kleinster Reservefaktor der Lagen, {@code NaN} ohne Last oder Festigkeiten
     */
    public record Wall(ProfileWall wall, double n1, double n2, double shear, double bucklingLoad, double bucklingReserve, double strengthReserve) {
    }

    /**
     * Ersatzwerte für eine Steife im Plattenfenster. Die Platte rechnet mit E I, G J und E A.
     *
     * @param ownI Flächenmoment um die eigene Schwerachse
     * @param lower Abstand des Schwerpunkts von der Unterseite
     * @param upper Abstand des Schwerpunkts von der Oberseite
     */
    public record Stiffener(double e, double g, double area, double ownI, double j, double density, double lower, double upper) {

        /** @return Flächenmoment um die Anschlussfläche, wie bei den vorhandenen I- und T-Steifen */
        public double getI(boolean atLowerSide) {
            double distance = getDistance(atLowerSide);
            return ownI + area * distance * distance;
        }

        /** @return Abstand des Schwerpunkts von der Anschlussfläche */
        public double getDistance(boolean atLowerSide) {
            return atLowerSide ? lower : upper;
        }
    }

    /** @return kleinster Reservefaktor, {@code NaN}, wenn es keinen gibt */
    public double getMinimalReserveFactor() {
        double min = Double.isNaN(columnReserve) ? Double.POSITIVE_INFINITY : columnReserve;
        for (Wall wall : walls) {
            for (double reserve : new double[]{wall.bucklingReserve(), wall.strengthReserve()}) {
                if (!Double.isNaN(reserve)) {
                    min = Math.min(min, reserve);
                }
            }
        }
        return min == Double.POSITIVE_INFINITY ? Double.NaN : min;
    }
}
