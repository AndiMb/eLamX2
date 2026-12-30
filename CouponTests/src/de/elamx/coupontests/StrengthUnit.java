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
package de.elamx.coupontests;

/** Einheiten für Versuchswerte. eLamX rechnet in MPa. */
public enum StrengthUnit {
    MPA("MPa", 1.0), GPA("GPa", 1000.0), KSI("ksi", 6.894757293168361), PSI("psi", 0.006894757293168361);

    private final String text;
    private final double toMPa;

    StrengthUnit(String text, double toMPa) {
        this.text = text;
        this.toMPa = toMPa;
    }

    public double toMPa(double value) {
        return value * toMPa;
    }

    /** @return {@code null}, wenn die Einheit nicht bekannt ist */
    public static StrengthUnit find(String text) {
        for (StrengthUnit unit : values()) {
            if (unit.text.equals(text)) {
                return unit;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return text;
    }
}
