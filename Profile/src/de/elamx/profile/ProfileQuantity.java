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

import de.elamx.core.GlobalProperties;
import de.elamx.core.InputQuantity;

/** Zahlenwerte des Profils. Maße an den Mittellinien, Einheiten mm und N. */
public enum ProfileQuantity implements InputQuantity {
    /** Höhe zwischen den Mittellinien der Flansche */
    WEB_HEIGHT("web_height", "mm", 50.0, GlobalProperties.FORMAT_THICKNESS),
    /** Oberer Flansch; beim Hut der Rücken, beim Kasten die Breite */
    FLANGE_WIDTH_TOP("flange_width_top", "mm", 30.0, GlobalProperties.FORMAT_THICKNESS),
    /** Unterer Flansch; beim Hut jeder der beiden Füße */
    FLANGE_WIDTH_BOTTOM("flange_width_bottom", "mm", 30.0, GlobalProperties.FORMAT_THICKNESS),
    LENGTH("length", "mm", 500.0, GlobalProperties.FORMAT_THICKNESS),
    /** Beiwert C der Knicklast */
    FIXITY("fixity", "", 1.0, GlobalProperties.FORMAT_DOUBLE),
    /** Normalkraft, Zug positiv */
    FORCE_N("force_n", "N", 0.0, GlobalProperties.FORMAT_FORCE),
    /** Moment um die y-Achse, positiv bei Zug oben */
    MOMENT_Y("moment_y", "Nmm", 0.0, GlobalProperties.FORMAT_FORCE),
    /** Moment um die z-Achse, positiv bei Zug auf der Seite positiver y */
    MOMENT_Z("moment_z", "Nmm", 0.0, GlobalProperties.FORMAT_FORCE),
    TORQUE("torque", "Nmm", 0.0, GlobalProperties.FORMAT_FORCE);

    private final String tag;
    private final String unit;
    private final double defaultValue;
    private final String format;

    ProfileQuantity(String tag, String unit, double defaultValue, String format) {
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
            case FORCE_N, MOMENT_Y, MOMENT_Z, TORQUE -> true;
            default -> value > 0.0;
        };
    }

    @Override
    public String getFormat() {
        return format;
    }
}
