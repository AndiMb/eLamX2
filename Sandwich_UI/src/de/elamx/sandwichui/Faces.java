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

import de.elamx.clt.calculation.LaminateSnapshot;
import de.elamx.laminate.Laminat;
import de.elamx.sandwich.SandwichCalculator;
import de.elamx.sandwich.SandwichInput;
import de.elamx.sandwich.SandwichResult;

/**
 * Stand der Deckschichten zu Beginn einer Rechnung. Spätere Änderungen an den Laminaten wirken nicht auf sie zurück.
 *
 * @param lower {@code null} für die gespiegelte obere Deckschicht
 */
record Faces(LaminateSnapshot upper, LaminateSnapshot lower) {

    static Faces of(SandwichModuleData data) {
        Laminat lower = data.getLowerLaminate();
        return new Faces(new LaminateSnapshot(data.getUpperLaminate()), data.isMirrored() ? null : new LaminateSnapshot(lower));
    }

    boolean matches(SandwichModuleData data) {
        return data.isComplete() && upper.matches(data.getUpperLaminate()) && (lower == null) == data.isMirrored()
                && (lower == null || lower.matches(data.getLowerLaminate()));
    }

    SandwichResult calculate(SandwichInput input) {
        return SandwichCalculator.calculate(input, upper.getLaminate(), lower == null ? null : lower.getLaminate());
    }
}
