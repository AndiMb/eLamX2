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
package de.elamx.clt.plateui;

import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.Boundary.PlateBoundaries;
import de.elamx.clt.plate.VibrationInput;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.calculation.InputCheck;
import de.elamx.clt.plate.DeformationInput;
import de.elamx.clt.plate.Input;
import de.elamx.clt.plate.Mechanical.PointLoad;
import de.elamx.clt.plate.Mechanical.TransverseLoad;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import org.openide.util.NbBundle;

/** Gemeinsame Prüfung vor allen Plattenrechnungen. */
public final class PlateInputCheck {

    private static final int FREE = 3;

    private PlateInputCheck() {
    }

    /**
     * @return {@code false}, wenn nicht gerechnet werden kann
     */
    public static boolean check(Input input, CLT_Laminate laminate) {
        // Eine bewegliche Platte schwingt trotzdem, die Legendre-Polynome bilden die Bewegungen genau ab
        boolean rigidModes = input instanceof VibrationInput && input.getAnsatz() == Ansatz.LEGENDRE;
        if (!rigidModes && input.getBcx() == FREE && input.getBcy() == FREE) {
            return InputCheck.reject(NbBundle.getMessage(PlateInputCheck.class, "Warning.ffff-boundaryconditions"));
        }
        if (!rigidModes && input.getAnsatz() == Ansatz.LEGENDRE && PlateBoundaries.isMovable(input.getBcx(), input.getBcy())) {
            return InputCheck.reject(NbBundle.getMessage(PlateInputCheck.class, "Warning.movable"));
        }
        if (!InputCheck.checkLaminate(laminate, input.getDMatrixService().needsSymmetricLaminate())) {
            return false;
        }
        // Auf der längeren Seite entstehen mehr Halbwellen, dort zählen die Terme
        double ratio = input.getLength() / input.getWidth();
        if (ratio > input.getM() || 1.0 / ratio > input.getN()) {
            InputCheck.warn(NbBundle.getMessage(PlateInputCheck.class, "Warning.aspectratio"));
        }
        if (hasPartsOutside(input)) {
            InputCheck.warn(NbBundle.getMessage(PlateInputCheck.class, "Warning.outside"));
        }
        return true;
    }

    /** Die Lage von Steifen und Einzelkräften zählt von der Plattenmitte. */
    private static boolean hasPartsOutside(Input input) {
        for (StiffenerProperties stiffener : input.getStiffenerProperties()) {
            boolean alongX = stiffener.getDirection() == StiffenerProperties.X_DIRECTION;
            if (isOutside(stiffener.getPosition(), alongX ? input.getWidth() : input.getLength())) {
                return true;
            }
        }
        if (input instanceof DeformationInput deformation) {
            for (TransverseLoad load : deformation.getLoads()) {
                if (load instanceof PointLoad point
                        && (isOutside(point.getX(), input.getLength()) || isOutside(point.getY(), input.getWidth()))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isOutside(double position, double size) {
        return Math.abs(position) > size / 2.0 * (1.0 + 1.0e-9);
    }
}
