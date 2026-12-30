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
package de.elamx.clt.pressurevessel;

import de.elamx.core.QuantityInput;

/** Weitere Lasten des Rohres. Auf Vorgabe bleibt es der Drucktank, den auch ältere Versionen kennen. */
public final class TubeInput extends QuantityInput<TubeQuantity> {

    public static final String PROP_ENDCAPS = "EndCaps";

    private boolean endCaps = true;

    public TubeInput() {
        super(TubeQuantity.class);
    }

    /** @return ob Deckel den Druck in die Wand leiten */
    public boolean isEndCaps() {
        return endCaps;
    }

    public void setEndCaps(boolean endCaps) {
        boolean old = this.endCaps;
        this.endCaps = endCaps;
        fire(PROP_ENDCAPS, old, endCaps);
    }

    /** @return ob etwas von der Vorgabe abweicht */
    public boolean isUsed() {
        return !endCaps || getQuantities().stream().anyMatch(q -> Double.compare(get(q), q.getDefault()) != 0);
    }

    void copyTo(TubeInput copy) {
        copyValuesTo(copy);
        copy.endCaps = endCaps;
    }
}
