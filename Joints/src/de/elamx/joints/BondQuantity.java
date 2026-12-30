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

/** Zahlenwerte der Klebverbindung. Einheiten mm, N, MPa. */
public enum BondQuantity implements InputQuantity {
    /** Last je Breite, Zug positiv */
    LOAD("load", "N/mm", Double.NaN, GlobalProperties.FORMAT_FORCE),
    OVERLAP("overlap", "mm", 25.0, GlobalProperties.FORMAT_THICKNESS),
    BOND_THICKNESS("bond_thickness", "mm", 0.2, GlobalProperties.FORMAT_THICKNESS),
    ADHESIVE_E("adhesive_e", "MPa", Double.NaN, GlobalProperties.FORMAT_STIFFNESS),
    ADHESIVE_G("adhesive_g", "MPa", Double.NaN, GlobalProperties.FORMAT_STIFFNESS),
    ALLOW_SHEAR("allow_shear", "MPa", Double.NaN, GlobalProperties.FORMAT_YIELDSTRESS),
    ALLOW_PEEL("allow_peel", "MPa", Double.NaN, GlobalProperties.FORMAT_YIELDSTRESS);

    private final String tag;
    private final String unit;
    private final double defaultValue;
    private final String format;

    BondQuantity(String tag, String unit, double defaultValue, String format) {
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
            case BOND_THICKNESS -> value >= 0.01 && value <= 5.0;
            default -> value > 0.0;
        };
    }

    @Override
    public String getFormat() {
        return format;
    }
}
