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
package de.elamx.clt.pressurevessel;

import de.elamx.clt.CLT_LayerResult;
import de.elamx.core.RawResult;
import java.util.List;

/**
 * Ergebnis für das Rohr.
 *
 * @param tension Seite, auf der die Biegung zieht; ohne Biegung die einzige
 * @param compression Seite, auf der die Biegung drückt, {@code null} ohne Biegung
 * @param ea Dehnsteifigkeit in N
 * @param ei Biegesteifigkeit in Nmm²
 * @param gj Torsionssteifigkeit in Nmm²
 * @param twist Verdrehung je Länge in rad/mm
 * @param shares Anteile am Beulen, leer ohne Druckbeanspruchung oder Länge
 * @param bucklingReserveFactor {@code NaN}, wenn es nicht berechnet wurde
 * @param raw Rohdaten und Hinweise
 */
public record TubeResult(Side tension, Side compression, double ea, double ei, double gj, double twist,
        List<Share> shares, double bucklingReserveFactor, RawResult raw) {

    /**
     * Lagenergebnisse einer Seite des Rohres.
     *
     * @param reserveFactor kleinster Wert, {@code NaN}, wenn einer nicht bestimmbar ist, ohne Last unendlich
     * @param layer Nummer der maßgebenden Lage ab 1, ohne Last 0
     */
    public record Side(double nx, double ny, double nxy, double epsilonX, double epsilonY, CLT_LayerResult[] layers, double reserveFactor, int layer) {
    }

    public enum Kind {
        AXIAL, BENDING, TORSION, PRESSURE
    }

    /**
     * Eine Last, die Beulen verursacht.
     *
     * @param present vorhandener Wert in N/mm, bei Außendruck in MPa
     * @param classic klassische Beullast in derselben Einheit
     * @param knockDown Abminderungsfaktor
     * @param allowable ertragbarer Wert
     * @param axial Halbwellen über die Länge
     * @param circumferential Wellen am Umfang
     */
    public record Share(Kind kind, double present, double classic, double knockDown, double allowable, int axial, int circumferential) {

        public double ratio() {
            return present / allowable;
        }
    }

    /** @return Seite mit dem kleineren Reservefaktor */
    public Side critical() {
        return compression != null && !(compression.reserveFactor() >= tension.reserveFactor()) && !Double.isNaN(tension.reserveFactor()) ? compression : tension;
    }

    /** @return kleinster Reservefaktor aus Festigkeit und Beulen */
    public double reserveFactor() {
        double strength = critical().reserveFactor();
        return Double.isNaN(strength) || Double.isNaN(bucklingReserveFactor) ? strength : Math.min(strength, bucklingReserveFactor);
    }

    public boolean isBucklingCritical() {
        return bucklingReserveFactor < critical().reserveFactor();
    }
}
