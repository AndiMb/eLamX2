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

import de.elamx.core.GlobalProperties;
import de.elamx.core.InputQuantity;

/** Zusätzliche Lasten und Länge, mit denen aus dem Drucktank ein Rohr wird. */
public enum TubeQuantity implements InputQuantity {
    /** Axialkraft, Zug positiv */
    AXIAL_FORCE("axial_force", "N", 0.0, GlobalProperties.FORMAT_FORCE),
    BENDING_MOMENT("bending_moment", "Nmm", 0.0, GlobalProperties.FORMAT_FORCE),
    TORQUE("torque", "Nmm", 0.0, GlobalProperties.FORMAT_FORCE),
    /** Länge zwischen den gelenkigen Rändern; ohne sie wird das Beulen nicht berechnet */
    LENGTH("length", "mm", Double.NaN, GlobalProperties.FORMAT_THICKNESS);

    private final String tag;
    private final String unit;
    private final double defaultValue;
    private final String format;

    TubeQuantity(String tag, String unit, double defaultValue, String format) {
        this.tag = tag;
        this.unit = unit;
        this.defaultValue = defaultValue;
        this.format = format;
    }

    @Override
    public String getTag() {
        return tag;
    }

    @Override
    public String getUnit() {
        return unit;
    }

    @Override
    public double getDefault() {
        return defaultValue;
    }

    @Override
    public boolean isAllowed(double value) {
        return Double.isFinite(value) && (this != LENGTH || value > 0.0);
    }

    @Override
    public String getFormat() {
        return format;
    }
}
