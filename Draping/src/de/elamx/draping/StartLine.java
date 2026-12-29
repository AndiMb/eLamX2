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
package de.elamx.draping;

/** Verlauf der ersten Kett- und Schussfäden durch den Startpunkt; er legt das ganze Netz fest. */
public enum StartLine {
    /** Geodätische Linie: Der Faden bleibt auf der Fläche gerade, wie er sich ohne seitlichen Zug legt. */
    GEODESIC,
    /** Schnitt der Fläche mit der Ebene durch die Normale im Startpunkt, etwa eine Markierung mit dem Laser von oben */
    SECTION
}
