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
package de.elamx.laminate;

import java.util.Set;

/** Festigkeiten zwischen den Lagen. Sie gehören zu keinem Versagenskriterium; 0 bedeutet nicht angegeben. */
public final class Interlaminar {

    /** Schubfestigkeit 1-3 */
    public static final String R13 = "de.elamx.laminate.Interlaminar.r13";
    /** Schubfestigkeit 2-3 */
    public static final String R23 = "de.elamx.laminate.Interlaminar.r23";
    /** Zugfestigkeit in Dickenrichtung */
    public static final String R33T = "de.elamx.laminate.Interlaminar.r33t";

    static final Set<String> KEYS = Set.of(R13, R23, R33T);

    private Interlaminar() {
    }
}
