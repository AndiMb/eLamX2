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
package de.elamx.sandwichui;

import de.elamx.sandwich.SandwichResult;
import org.openide.util.NbBundle;

/** Größe, die auf der Struktur farbig dargestellt wird. */
enum ResultField {
    DEFLECTION, FACE_TOP, FACE_BOTTOM, CORE, MODE;

    boolean isReserve() {
        return this == FACE_TOP || this == FACE_BOTTOM || this == CORE;
    }

    /** Teil für {@link SandwichResult#getFieldReserve} */
    int getPart() {
        return this == FACE_TOP ? SandwichResult.TOP : this == FACE_BOTTOM ? SandwichResult.BOTTOM : SandwichResult.MIDDLE;
    }

    @Override
    public String toString() {
        return NbBundle.getMessage(ResultField.class, "ResultField." + name());
    }
}
