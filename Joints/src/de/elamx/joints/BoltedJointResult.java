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

import de.elamx.core.RawResult;
import java.util.Map;

/**
 * Ergebnis der Bolzenverbindung. Bolzen 0 liegt am belasteten Ende des Laminats, der letzte an seinem freien Rand.
 *
 * @param loads Bolzenlasten, Vorzeichen wie die Last
 * @param bypass Last, die im Laminat am Bolzen vorbei weiterläuft
 * @param stresses je Nachweis die Spannung an jedem Bolzen; Nachweise ohne Gültigkeit fehlen
 * @param reserveFactors je Nachweis mit Festigkeit der Reservefaktor an jedem Bolzen
 * @param criticalCheck maßgebender Nachweis, {@code null} ohne Festigkeiten
 * @param criticalBolt Bolzen dazu
 */
public record BoltedJointResult(double[] loads, double[] bypass, Map<BoltCheck, double[]> stresses, Map<BoltCheck, double[]> reserveFactors,
        BoltCheck criticalCheck, int criticalBolt, RawResult raw) {

    /** @return kleinster Reservefaktor; {@code NaN}, wenn alle Festigkeiten fehlen */
    public double getMinimalReserveFactor() {
        return criticalCheck == null ? Double.NaN : reserveFactors.get(criticalCheck)[criticalBolt];
    }
}
