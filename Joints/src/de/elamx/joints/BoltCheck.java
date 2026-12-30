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

import org.openide.util.NbBundle;

/** Nachweise je Bolzen mit der Festigkeit, die sie brauchen. */
public enum BoltCheck {
    NET_TENSION(BoltQuantity.ALLOW_TENSION),
    BEARING(BoltQuantity.ALLOW_BEARING),
    SHEAROUT(BoltQuantity.ALLOW_SHEAROUT),
    BOLT_SHEAR(BoltQuantity.ALLOW_BOLT_SHEAR);

    private final BoltQuantity allowable;

    BoltCheck(BoltQuantity allowable) {
        this.allowable = allowable;
    }

    public BoltQuantity getAllowable() {
        return allowable;
    }

    /** @return ob der Nachweis auch für Druck gilt */
    public boolean isForCompression() {
        return this == BEARING || this == BOLT_SHEAR;
    }

    @Override
    public String toString() {
        return NbBundle.getMessage(BoltCheck.class, "BoltCheck." + name());
    }
}
