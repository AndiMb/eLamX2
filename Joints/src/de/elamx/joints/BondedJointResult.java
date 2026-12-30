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

/**
 * Ergebnis der Klebverbindung.
 *
 * @param positions Stellen von -L/2 bis L/2, an den Enden dichter; doppelt überlappt liegt links das Ende, an dem das mittlere
 * Teil belastet ist
 * @param shear Schubspannung an diesen Stellen
 * @param peel Schälspannung an diesen Stellen, {@code null}, wenn sie nicht berechnet wird
 * @param momentFactor Momentenfaktor k, {@code NaN} bei doppelter Überlappung
 * @param meanShear mittlere Schubspannung
 * @param maxPeel größte Schälspannung, {@code NaN}, wenn sie nicht berechnet wird
 * @param shearReserve Reservefaktor, {@code NaN}, wenn der Kennwert fehlt
 * @param peelReserve Reservefaktor, {@code NaN}, wenn der Kennwert oder die Schälspannung fehlt
 */
public record BondedJointResult(double[] positions, double[] shear, double[] peel, double momentFactor, double meanShear, double maxShear, double maxPeel,
        double shearReserve, double peelReserve, RawResult raw) {

    /** @return kleinster Reservefaktor, {@code NaN} ohne Kennwerte */
    public double getMinimalReserveFactor() {
        return Double.isNaN(shearReserve) ? peelReserve : Double.isNaN(peelReserve) ? shearReserve : Math.min(shearReserve, peelReserve);
    }
}
