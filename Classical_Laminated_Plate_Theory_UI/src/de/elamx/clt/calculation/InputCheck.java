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
package de.elamx.clt.calculation;

import de.elamx.clt.CLT_Laminate;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.util.NbBundle;

/**
 * Prüfungen vor dem Rechnen. Verhindert ein Befund die Rechnung, ist er ein
 * Fehler; wird trotzdem gerechnet, ist er eine Warnung.
 */
public final class InputCheck {

    private InputCheck() {
    }

    /**
     * @param needsSymmetricLaminate ob die Rechnung nur für symmetrische Laminate gilt
     * @return {@code false}, wenn nicht gerechnet werden kann
     */
    public static boolean checkLaminate(CLT_Laminate laminate, boolean needsSymmetricLaminate) {
        if (laminate.getCLTLayers().length == 0) {
            return reject(NbBundle.getMessage(InputCheck.class, "Warning.nolaminate"));
        }
        if (laminate.getInputError() != null) {
            return reject(laminate.getInputError());
        }
        if (needsSymmetricLaminate && !laminate.isSymmetric()) {
            warn(NbBundle.getMessage(InputCheck.class, "Warning.unsymmetriclaminate"));
        }
        return true;
    }

    /**
     * Meldet einen Fehler.
     *
     * @return immer {@code false}: es wird nicht gerechnet
     */
    public static boolean reject(String message) {
        show(message, NotifyDescriptor.ERROR_MESSAGE);
        return false;
    }

    /** Meldet eine Warnung, die Rechnung läuft trotzdem. */
    public static void warn(String message) {
        show(message, NotifyDescriptor.WARNING_MESSAGE);
    }

    private static void show(String message, int type) {
        DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(message, type));
    }
}
