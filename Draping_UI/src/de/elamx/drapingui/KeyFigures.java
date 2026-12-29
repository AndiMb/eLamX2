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
package de.elamx.drapingui;

import de.elamx.draping.DrapedNet;
import de.elamx.draping.Fabric;

/** Kennzahlen eines Netzes für den Vergleich; hält das Netz selbst nicht fest. */
record KeyFigures(Variant variant, double maximumShear, double meanShear, double[] sharesAbove, double maximumDeviation, double meanDeviation,
        double thickness, double coverage, double patternArea) {

    /** @param variant wird kopiert */
    static KeyFigures of(Variant variant, DrapedNet net) {
        double[] shares = new double[91];
        for (int angle = 0; angle < shares.length; angle++) {
            shares[angle] = net.getShareAbove(angle);
        }
        return new KeyFigures(new Variant(variant), net.getMaximumShear(), net.getMeanShear(), shares, net.getMaximumDeviation(), net.getMeanDeviation(),
                net.getMaximumThicknessFactor(), net.getCoverage(), net.getPatternArea());
    }

    /** Kurze Bezeichnung: Körper, Kettwinkel und was vom Üblichen abweicht */
    String getName() {
        StringBuilder s = new StringBuilder(Variant.getName(variant.getBody()));
        s.append(", ").append(Texts.angle(variant.warpAngle));
        if (variant.fabric == Fabric.UNIDIRECTIONAL) {
            s.append(", UD");
        }
        return s.toString();
    }
}
