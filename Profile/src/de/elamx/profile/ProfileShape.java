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

import static de.elamx.profile.ProfileWall.Part.BOTTOM;
import static de.elamx.profile.ProfileWall.Part.BOTTOM_LEFT;
import static de.elamx.profile.ProfileWall.Part.BOTTOM_RIGHT;
import static de.elamx.profile.ProfileWall.Part.TOP;
import static de.elamx.profile.ProfileWall.Part.TOP_LEFT;
import static de.elamx.profile.ProfileWall.Part.TOP_RIGHT;
import static de.elamx.profile.ProfileWall.Part.WEB;
import static de.elamx.profile.ProfileWall.Part.WEB_LEFT;
import static de.elamx.profile.ProfileWall.Part.WEB_RIGHT;
import static de.elamx.profile.ProfileWall.Support.BOTH_EDGES;
import static de.elamx.profile.ProfileWall.Support.NONE;
import static de.elamx.profile.ProfileWall.Support.ONE_EDGE;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Querschnittsformen aus geraden Wänden. y zeigt nach rechts, z nach oben, der Nullpunkt liegt auf halber Steghöhe, bei C und L in der
 * Mittellinie des Stegs.
 */
public enum ProfileShape {
    I(ProfileQuantity.FLANGE_WIDTH_TOP, ProfileQuantity.FLANGE_WIDTH_BOTTOM),
    /** Beide Flansche zeigen nach rechts. */
    C(ProfileQuantity.FLANGE_WIDTH_TOP, ProfileQuantity.FLANGE_WIDTH_BOTTOM),
    /** Der Flansch liegt unten. */
    T(ProfileQuantity.FLANGE_WIDTH_BOTTOM),
    /** Der Flansch liegt unten und zeigt nach rechts. */
    L(ProfileQuantity.FLANGE_WIDTH_BOTTOM),
    /** Zwei senkrechte Stege, der Rücken oben, die beiden Füße unten zeigen nach außen. */
    HAT(ProfileQuantity.FLANGE_WIDTH_TOP, ProfileQuantity.FLANGE_WIDTH_BOTTOM),
    BOX(ProfileQuantity.FLANGE_WIDTH_TOP),
    /** nur ein Steg */
    RECT;

    private final Set<ProfileQuantity> flanges = EnumSet.noneOf(ProfileQuantity.class);

    ProfileShape(ProfileQuantity... flanges) {
        this.flanges.addAll(List.of(flanges));
    }

    /** @return Kennzeichen in der Projektdatei */
    public String getKey() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return ob die Form diese Größe braucht */
    public boolean isUsed(ProfileQuantity quantity) {
        return quantity != ProfileQuantity.FLANGE_WIDTH_TOP && quantity != ProfileQuantity.FLANGE_WIDTH_BOTTOM || flanges.contains(quantity);
    }

    public boolean hasFlanges() {
        return !flanges.isEmpty();
    }

    public boolean isClosed() {
        return this == BOX;
    }

    /** @return die Wände für diese Maße */
    public List<ProfileWall> getWalls(double height, double top, double bottom) {
        double h = height / 2.0;
        double t = top / 2.0;
        double b = bottom / 2.0;
        // Flansche von I und T bestehen aus zwei Hälften, weil jede für sich beult
        return switch (this) {
            case I -> List.of(new ProfileWall(TOP_LEFT, 0.0, h, -t, h, ONE_EDGE), new ProfileWall(TOP_RIGHT, 0.0, h, t, h, ONE_EDGE),
                    new ProfileWall(WEB, 0.0, -h, 0.0, h, BOTH_EDGES),
                    new ProfileWall(BOTTOM_LEFT, 0.0, -h, -b, -h, ONE_EDGE), new ProfileWall(BOTTOM_RIGHT, 0.0, -h, b, -h, ONE_EDGE));
            case C -> List.of(new ProfileWall(TOP, 0.0, h, top, h, ONE_EDGE), new ProfileWall(WEB, 0.0, -h, 0.0, h, BOTH_EDGES),
                    new ProfileWall(BOTTOM, 0.0, -h, bottom, -h, ONE_EDGE));
            case T -> List.of(new ProfileWall(WEB, 0.0, -h, 0.0, h, ONE_EDGE),
                    new ProfileWall(BOTTOM_LEFT, 0.0, -h, -b, -h, ONE_EDGE), new ProfileWall(BOTTOM_RIGHT, 0.0, -h, b, -h, ONE_EDGE));
            case L -> List.of(new ProfileWall(WEB, 0.0, -h, 0.0, h, ONE_EDGE), new ProfileWall(BOTTOM, 0.0, -h, bottom, -h, ONE_EDGE));
            case HAT -> List.of(new ProfileWall(TOP, -t, h, t, h, BOTH_EDGES),
                    new ProfileWall(WEB_LEFT, -t, -h, -t, h, BOTH_EDGES), new ProfileWall(WEB_RIGHT, t, -h, t, h, BOTH_EDGES),
                    new ProfileWall(BOTTOM_LEFT, -t, -h, -t - bottom, -h, ONE_EDGE), new ProfileWall(BOTTOM_RIGHT, t, -h, t + bottom, -h, ONE_EDGE));
            case BOX -> List.of(new ProfileWall(TOP, -t, h, t, h, BOTH_EDGES),
                    new ProfileWall(WEB_LEFT, -t, -h, -t, h, BOTH_EDGES), new ProfileWall(WEB_RIGHT, t, -h, t, h, BOTH_EDGES),
                    new ProfileWall(BOTTOM, -t, -h, t, -h, BOTH_EDGES));
            case RECT -> List.of(new ProfileWall(WEB, 0.0, -h, 0.0, h, NONE));
        };
    }
}
