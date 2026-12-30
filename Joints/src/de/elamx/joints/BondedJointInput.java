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

import de.elamx.core.QuantityInput;
import java.util.Locale;

/** Eingabe der Klebverbindung. */
public final class BondedJointInput extends QuantityInput<BondQuantity> {

    public static final String PROP_TYPE = "TYPE";
    public static final String PROP_PARTNER = "PARTNER";

    public enum Type {
        /** einfach überlappt, zwei gleiche Fügeteile */
        SINGLE,
        /** doppelt überlappt: dieses Laminat in der Mitte, das zweite auf beiden Seiten */
        DOUBLE;

        /** @return Kennzeichen in der Projektdatei */
        public String getKey() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private Type type = Type.SINGLE;
    private String partnerUuid;

    public BondedJointInput() {
        super(BondQuantity.class);
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        Type old = this.type;
        this.type = type;
        fire(PROP_TYPE, old, type);
    }

    /** @return UUID des Laminats der Laschen, {@code null} für dasselbe; gilt nur für {@link Type#DOUBLE} */
    public String getPartnerUuid() {
        return partnerUuid;
    }

    public void setPartnerUuid(String uuid) {
        String old = partnerUuid;
        partnerUuid = uuid;
        fire(PROP_PARTNER, old, uuid);
    }

    public BondedJointInput copy() {
        BondedJointInput copy = new BondedJointInput();
        copyValuesTo(copy);
        copy.type = type;
        copy.partnerUuid = partnerUuid;
        return copy;
    }
}
