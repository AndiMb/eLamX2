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
package de.elamx.profile;

import de.elamx.core.QuantityInput;
import java.util.List;

/** Eingabe des Profils. */
public final class ProfileInput extends QuantityInput<ProfileQuantity> {

    public static final String PROP_SHAPE = "SHAPE";
    public static final String PROP_FLANGE = "FLANGE";

    private ProfileShape shape = ProfileShape.I;
    private String flangeUuid;

    public ProfileInput() {
        super(ProfileQuantity.class);
    }

    public ProfileShape getShape() {
        return shape;
    }

    public void setShape(ProfileShape shape) {
        ProfileShape old = this.shape;
        this.shape = shape;
        fire(PROP_SHAPE, old, shape);
    }

    /** @return UUID des Laminats der Flansche, {@code null} für das des Stegs */
    public String getFlangeUuid() {
        return flangeUuid;
    }

    public void setFlangeUuid(String uuid) {
        String old = flangeUuid;
        flangeUuid = uuid;
        fire(PROP_FLANGE, old, uuid);
    }

    public List<ProfileWall> getWalls() {
        return shape.getWalls(get(ProfileQuantity.WEB_HEIGHT), get(ProfileQuantity.FLANGE_WIDTH_TOP), get(ProfileQuantity.FLANGE_WIDTH_BOTTOM));
    }

    public ProfileInput copy() {
        ProfileInput copy = new ProfileInput();
        copyValuesTo(copy);
        copy.shape = shape;
        copy.flangeUuid = flangeUuid;
        return copy;
    }
}
