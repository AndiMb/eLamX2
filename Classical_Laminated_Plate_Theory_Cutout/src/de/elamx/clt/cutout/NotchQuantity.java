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
package de.elamx.clt.cutout;

import de.elamx.core.GlobalProperties;
import de.elamx.core.InputQuantity;

/** Eingaben zur Kerbfestigkeit. Ohne {@link #STRENGTH} wird sie nicht berechnet. */
public enum NotchQuantity implements InputQuantity {
    /** Festigkeit des Laminats ohne Loch in MPa */
    STRENGTH("notch_strength0", "MPa", GlobalProperties.FORMAT_YIELDSTRESS),
    /** Abstand d0 oder a0 vom Lochrand in mm; fehlt er, gilt die Vorgabe des Verfahrens */
    DISTANCE("notch_distance", "mm", GlobalProperties.FORMAT_THICKNESS),
    /** Plattenbreite in mm; fehlt sie, ist die Platte unendlich breit */
    WIDTH("notch_width", "mm", GlobalProperties.FORMAT_THICKNESS);

    private final String tag;
    private final String unit;
    private final String format;

    NotchQuantity(String tag, String unit, String format) {
        this.tag = tag;
        this.unit = unit;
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
        return Double.NaN;
    }

    @Override
    public boolean isAllowed(double value) {
        return Double.isFinite(value) && value > 0.0;
    }

    @Override
    public String getFormat() {
        return format;
    }
}
