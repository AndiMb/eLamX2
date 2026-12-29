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
package de.elamx.draping;

/** Abmessungen der Körper, in mm oder Grad */
public enum Dimension {
    LENGTH, WIDTH, HEIGHT,
    RADIUS, RADIUS_START, RADIUS_END,
    SEMI_AXIS_X, SEMI_AXIS_Y, SEMI_AXIS_Z,
    CURVATURE_RADIUS_X, CURVATURE_RADIUS_Y,
    AXIS_RADIUS, PIPE_RADIUS,
    AMPLITUDE, WAVE_LENGTH_X, WAVE_LENGTH_Y,
    FILLET, DISTANCE, BLEND, FLANGE,
    SECTOR, WALL_ANGLE;

    public boolean isAngle() {
        return this == SECTOR || this == WALL_ANGLE;
    }
}
