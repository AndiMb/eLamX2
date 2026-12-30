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
package de.elamx.micromechanicsui;

import de.elamx.core.GlobalProperties;
import de.elamx.core.InputQuantity;

/** Eingaben für die Lagendicke. Die Dichten kommen von Faser und Matrix und dürfen fehlen. */
enum PlyQuantity implements InputQuantity {

    AREAL_WEIGHT("g/m²", 134.0, Double.MIN_VALUE, Double.MAX_VALUE, GlobalProperties.FORMAT_DOUBLE),
    RESIN_CONTENT("%", 35.0, 1.0E-6, 100.0 - 1.0E-6, GlobalProperties.FORMAT_PERCENT),
    PHI("%", 60.0, 1.0E-6, 100.0 - 1.0E-6, GlobalProperties.FORMAT_PERCENT),
    // Außerhalb von 0,1 bis 100 g/cm³ liegt ein Einheitenfehler vor
    FIBRE_DENSITY("t/mm³", Double.NaN, 1.0E-10, 1.0E-7, GlobalProperties.FORMAT_DENSITY),
    MATRIX_DENSITY("t/mm³", Double.NaN, 1.0E-10, 1.0E-7, GlobalProperties.FORMAT_DENSITY);

    private final String unit;
    private final double defaultValue;
    private final double min;
    private final double max;
    private final String format;

    PlyQuantity(String unit, double defaultValue, double min, double max, String format) {
        this.unit = unit;
        this.defaultValue = defaultValue;
        this.min = min;
        this.max = max;
        this.format = format;
    }

    @Override
    public String getTag() {
        return name().toLowerCase(java.util.Locale.ROOT);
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
        return value >= min && value <= max;
    }

    @Override
    public String getFormat() {
        return format;
    }
}
