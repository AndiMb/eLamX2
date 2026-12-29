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
package de.elamx.sandwich;

import org.openide.util.NbBundle;

/** Nachweise, jeder liefert einen Reservefaktor. */
public enum Check {
    /** Bruchkriterium der Einzelschichten, obere und untere Deckschicht */
    FACE_TOP, FACE_BOTTOM,
    /** Schub im Kern mit den Festigkeiten in L- und W-Richtung */
    CORE_SHEAR,
    /** Zug oder Druck im Kern in Dickenrichtung */
    CORE_NORMAL,
    /** Beulen der ganzen Platte einschließlich Schubknittern des Kerns */
    BUCKLING,
    /** Knittern am FE-Streifen */
    WRINKLING_TOP, WRINKLING_BOTTOM,
    /** Knittern nach Handformel mit üblichem Abzug für Vorverformungen: Schaum nach Hoff, Wabe mit steifem Kern in Dickenrichtung */
    WRINKLING_FORMULA_TOP, WRINKLING_FORMULA_BOTTOM,
    /** Beulen der Deckschicht über einer Wabenzelle */
    DIMPLING_TOP, DIMPLING_BOTTOM;

    @Override
    public String toString() {
        return NbBundle.getMessage(Check.class, "Check." + name());
    }
}
