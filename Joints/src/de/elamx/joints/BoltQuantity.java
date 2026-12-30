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
package de.elamx.joints;

import de.elamx.core.GlobalProperties;
import de.elamx.core.InputQuantity;

/** Zahlenwerte der Bolzenverbindung. Einheiten mm, N, MPa. */
public enum BoltQuantity implements InputQuantity {
    /** Last je Bolzenteilung, Zug positiv */
    LOAD("load", "N", Double.NaN, GlobalProperties.FORMAT_FORCE),
    DIAMETER("diameter", "mm", 6.0, GlobalProperties.FORMAT_THICKNESS),
    /** Teilung quer zur Last */
    PITCH_WIDTH("pitch_width", "mm", 30.0, GlobalProperties.FORMAT_THICKNESS),
    EDGE_DISTANCE("edge_distance", "mm", 18.0, GlobalProperties.FORMAT_THICKNESS),
    /** Teilung in Lastrichtung */
    PITCH_LENGTH("pitch_length", "mm", 24.0, GlobalProperties.FORMAT_THICKNESS),
    PARTNER_E("partner_e", "MPa", 70000.0, GlobalProperties.FORMAT_STIFFNESS),
    PARTNER_T("partner_t", "mm", 2.0, GlobalProperties.FORMAT_THICKNESS),
    BOLT_E("bolt_e", "MPa", 110000.0, GlobalProperties.FORMAT_STIFFNESS),
    ALLOW_BOLT_SHEAR("allow_bolt_shear", "MPa", Double.NaN, GlobalProperties.FORMAT_YIELDSTRESS),
    /** Zugfestigkeit des Laminats ohne Loch */
    ALLOW_TENSION("allow_tension", "MPa", Double.NaN, GlobalProperties.FORMAT_YIELDSTRESS),
    ALLOW_BEARING("allow_bearing", "MPa", Double.NaN, GlobalProperties.FORMAT_YIELDSTRESS),
    ALLOW_SHEAROUT("allow_shearout", "MPa", Double.NaN, GlobalProperties.FORMAT_YIELDSTRESS),
    /** Abbau der Kerbspannung beim Versagen: 0 vollständig, 1 gar nicht */
    RELIEF_C("relief_c", "", 0.27, GlobalProperties.FORMAT_DOUBLE);

    private final String tag;
    private final String unit;
    private final double defaultValue;
    private final String format;

    BoltQuantity(String tag, String unit, double defaultValue, String format) {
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
        return Double.isFinite(value) && switch (this) {
            case LOAD -> true;
            case RELIEF_C -> value >= 0.0 && value <= 1.0;
            default -> value > 0.0;
        };
    }

    @Override
    public String getFormat() {
        return format;
    }
}
