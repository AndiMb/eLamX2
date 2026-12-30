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

import de.elamx.core.RawResult;

/**
 * Kerbfestigkeit.
 *
 * @param problem Grund, warum sie für diese Aufgabe nicht gilt, sonst {@code null}; dann fehlen alle Werte
 * @param kt Spannung am Lochrand, bezogen auf die Spannung weit weg vom Loch
 * @param widthFactor Beiwert für die endliche Breite
 * @param ratio Festigkeit der unendlich breiten Platte mit Loch, bezogen auf die ohne Loch
 * @param strength ertragbare Spannung weit weg vom Loch
 * @param stress vorhandene Spannung weit weg vom Loch
 * @param reserveFactor {@code NaN} ohne Last
 * @param radii Lochradien für den Verlauf von {@code ratios}
 * @param positions Abstände vom Lochrand für den Verlauf von {@code stresses}
 */
public record NotchResult(String problem, double kt, double widthFactor, double ratio, double strength, double stress, double reserveFactor,
        double[] radii, double[] ratios, double[] positions, double[] stresses, RawResult raw) {
}
