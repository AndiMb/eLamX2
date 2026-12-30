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

/** Eingabe der Bolzenverbindung. */
public final class BoltedJointInput extends QuantityInput<BoltQuantity> {

    public static final String PROP_BOLTS = "BOLTS";
    public static final String PROP_SHEAR_PLANES = "SHEAR_PLANES";
    public static final String PROP_FASTENER = "FASTENER";
    public static final String PROP_PARTNER = "PARTNER";
    public static final int MAX_BOLTS = 10;

    /** Beiwerte der Nachgiebigkeit nach Huth, ASTM STP 927 (1986) */
    public enum Fastener {
        COMPOSITE_BOLTED(2.0 / 3.0, 4.2),
        METAL_BOLTED(2.0 / 3.0, 3.0),
        METAL_RIVETED(2.0 / 5.0, 2.2);

        private final double a;
        private final double b;

        Fastener(double a, double b) {
            this.a = a;
            this.b = b;
        }

        double getA() {
            return a;
        }

        double getB() {
            return b;
        }

        /** @return Kennzeichen in der Projektdatei */
        public String getKey() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private int bolts = 1;
    private int shearPlanes = 1;
    private Fastener fastener = Fastener.COMPOSITE_BOLTED;
    private boolean partnerPlate;
    private String partnerUuid;

    public BoltedJointInput() {
        super(BoltQuantity.class);
    }

    public int getBolts() {
        return bolts;
    }

    /** @param bolts Bolzen hintereinander, 1 bis {@link #MAX_BOLTS} */
    public void setBolts(int bolts) {
        if (bolts < 1 || bolts > MAX_BOLTS) {
            throw new IllegalArgumentException("bolts = " + bolts);
        }
        int old = this.bolts;
        this.bolts = bolts;
        fire(PROP_BOLTS, old, bolts);
    }

    public int getShearPlanes() {
        return shearPlanes;
    }

    /** @param shearPlanes 1 einschnittig, 2 zweischnittig; dann liegt das zweite Teil auf beiden Seiten */
    public void setShearPlanes(int shearPlanes) {
        if (shearPlanes < 1 || shearPlanes > 2) {
            throw new IllegalArgumentException("shear_planes = " + shearPlanes);
        }
        int old = this.shearPlanes;
        this.shearPlanes = shearPlanes;
        fire(PROP_SHEAR_PLANES, old, shearPlanes);
    }

    public Fastener getFastener() {
        return fastener;
    }

    public void setFastener(Fastener fastener) {
        Fastener old = this.fastener;
        this.fastener = fastener;
        fire(PROP_FASTENER, old, fastener);
    }

    /** @return ob das zweite Teil mit E und t statt mit einem Laminat beschrieben ist */
    public boolean isPartnerPlate() {
        return partnerPlate;
    }

    /** @return UUID des zweiten Laminats, {@code null} für dasselbe */
    public String getPartnerUuid() {
        return partnerUuid;
    }

    /** @param plate ob E und t gelten; das Laminat bleibt dabei gemerkt, wird aber nicht gespeichert */
    public void setPartnerPlate(boolean plate) {
        boolean old = partnerPlate;
        partnerPlate = plate;
        fire(PROP_PARTNER, old, plate);
    }

    public void setPartnerUuid(String uuid) {
        String old = partnerUuid;
        partnerUuid = uuid;
        fire(PROP_PARTNER, old, uuid);
    }

    public BoltedJointInput copy() {
        BoltedJointInput copy = new BoltedJointInput();
        copyValuesTo(copy);
        copy.bolts = bolts;
        copy.shearPlanes = shearPlanes;
        copy.fastener = fastener;
        copy.partnerPlate = partnerPlate;
        copy.partnerUuid = partnerUuid;
        return copy;
    }
}
