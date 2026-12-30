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

import de.elamx.core.QuantityInput;

/** Eingabe zur Kerbfestigkeit eines Laminats mit Kreisloch. */
public final class NotchInput extends QuantityInput<NotchQuantity> {

    public static final String PROP_METHOD = "NOTCH_METHOD";

    /** Verfahren nach Whitney und Nuismer mit dem üblichen Abstand; er ist kein Werkstoffkennwert. */
    public enum Method {
        /** Spannung im Abstand d0 vom Rand */
        PSC("psc", 1.0),
        /** Mittelwert der Spannung bis zum Abstand a0 */
        ASC("asc", 3.8);

        private final String key;
        private final double defaultDistance;

        Method(String key, double defaultDistance) {
            this.key = key;
            this.defaultDistance = defaultDistance;
        }

        /** @return Kennzeichen in der Projektdatei */
        public String getKey() {
            return key;
        }

        public double getDefaultDistance() {
            return defaultDistance;
        }
    }

    private Method method = Method.PSC;

    public NotchInput() {
        super(NotchQuantity.class);
    }

    public Method getMethod() {
        return method;
    }

    public void setMethod(Method method) {
        Method old = this.method;
        this.method = method;
        fire(PROP_METHOD, old, method);
    }

    /** @return angegebener Abstand, sonst die Vorgabe des Verfahrens */
    public double getDistance() {
        return isGiven(NotchQuantity.DISTANCE) ? get(NotchQuantity.DISTANCE) : method.getDefaultDistance();
    }

    /** @return ob die Kerbfestigkeit berechnet werden soll */
    public boolean isUsed() {
        return isGiven(NotchQuantity.STRENGTH);
    }

    public NotchInput copy() {
        NotchInput copy = new NotchInput();
        copyValuesTo(copy);
        copy.method = method;
        return copy;
    }
}
