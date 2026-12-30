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
package de.elamx.core;

/**
 * Zahlenwert einer Eingabe, als enum umgesetzt. Der Name kennzeichnet ihn in der Oberfläche, der Tag in der Projektdatei.
 * Ist die Vorgabe {@code NaN}, darf der Wert fehlen; {@code NaN} heißt überall „nicht angegeben“.
 */
public interface InputQuantity {

    String name();

    /** @return Element in der Projektdatei */
    String getTag();

    /** @return Einheit, leer ohne */
    String getUnit();

    double getDefault();

    /** @return ob der angegebene Wert für sich genommen zulässig ist */
    boolean isAllowed(double value);

    /** @return Zahlenformat aus {@link GlobalProperties} */
    String getFormat();

    default boolean isOptional() {
        return Double.isNaN(getDefault());
    }
}
