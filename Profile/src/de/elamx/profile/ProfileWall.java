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

import org.openide.util.NbBundle;

/** Gerade Wand des Querschnitts zwischen zwei Punkten ihrer Mittellinie. */
public record ProfileWall(Part part, double y1, double z1, double y2, double z2, Support support) {

    public enum Part {
        TOP, TOP_LEFT, TOP_RIGHT, WEB, WEB_LEFT, WEB_RIGHT, BOTTOM, BOTTOM_LEFT, BOTTOM_RIGHT;

        /** @return ob das Laminat der Flansche gilt */
        public boolean isFlange() {
            return this != WEB && this != WEB_LEFT && this != WEB_RIGHT;
        }

        @Override
        public String toString() {
            return NbBundle.getMessage(ProfileWall.class, "ProfileWall." + name());
        }
    }

    /** Längsränder, die von anderen Wänden gehalten werden */
    public enum Support {
        BOTH_EDGES, ONE_EDGE, NONE
    }

    public double getWidth() {
        return Math.hypot(y2 - y1, z2 - z1);
    }

    double getCos() {
        return (y2 - y1) / getWidth();
    }

    double getSin() {
        return (z2 - z1) / getWidth();
    }

    double getY() {
        return 0.5 * (y1 + y2);
    }

    double getZ() {
        return 0.5 * (z1 + z2);
    }
}
