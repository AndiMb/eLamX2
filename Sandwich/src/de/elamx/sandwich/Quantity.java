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

/**
 * Zahlenwerte der Eingabe. Der Name ist zugleich das Kennzeichen in der Datei. Einheiten wie überall in eLamX: mm, N, MPa,
 * Dichte in t/mm³.
 */
public enum Quantity {
    LENGTH(500.0, Range.POSITIVE),
    WIDTH(300.0, Range.POSITIVE),
    CORE_THICKNESS(20.0, Range.POSITIVE),
    /** Winkel von der x-Achse zur L-Richtung des Kerns in Grad */
    CORE_ANGLE(0.0, Range.ANY),

    /** Flächenlast auf der Oberseite, positiv in z-Richtung */
    PRESSURE(0.01, Range.ANY),
    NX(0.0, Range.ANY),
    NY(0.0, Range.ANY),
    NXY(0.0, Range.ANY),

    SUPPORT_SPAN(400.0, Range.POSITIVE),
    /** Abstand der beiden Druckstempel, 0 für nur einen in der Mitte */
    LOAD_SPAN(0.0, Range.NOT_NEGATIVE),
    /** Gesamte Kraft, positiv nach unten */
    FORCE(1000.0, Range.ANY),
    PAD_WIDTH(10.0, Range.POSITIVE),

    CORE_EL(70.0, Range.POSITIVE),
    CORE_EW(70.0, Range.POSITIVE),
    CORE_ET(70.0, Range.POSITIVE),
    CORE_NULW(0.3, Range.ANY),
    CORE_GLW(20.0, Range.POSITIVE),
    CORE_GLT(20.0, Range.POSITIVE),
    CORE_GWT(20.0, Range.POSITIVE),
    CORE_TENSION(1.8, Range.NOT_NEGATIVE),
    CORE_COMPRESSION(0.9, Range.NOT_NEGATIVE),
    CORE_SHEAR_L(0.76, Range.NOT_NEGATIVE),
    CORE_SHEAR_W(0.76, Range.NOT_NEGATIVE),
    CORE_DENSITY(6.0E-11, Range.NOT_NEGATIVE),
    /** Zellweite einer Wabe, 0 ohne Zellen */
    CORE_CELL(0.0, Range.NOT_NEGATIVE);

    private enum Range {
        ANY, NOT_NEGATIVE, POSITIVE
    }

    private final double defaultValue;
    private final Range range;

    Quantity(double defaultValue, Range range) {
        this.defaultValue = defaultValue;
        this.range = range;
    }

    public double getDefault() {
        return defaultValue;
    }

    public boolean isAllowed(double value) {
        return Double.isFinite(value) && switch (range) {
            case ANY -> true;
            case NOT_NEGATIVE -> value >= 0.0;
            case POSITIVE -> value > 0.0;
        };
    }

    /** @return ob der Wert zum Kernwerkstoff gehört */
    public boolean isCoreProperty() {
        return ordinal() >= CORE_EL.ordinal();
    }
}
