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
package de.elamx.sandwich;

import org.openide.util.NbBundle;

/**
 * Der FE-Kern hat keine Lösung gefunden oder fehlt. Als {@link ArithmeticException} zeigt eLamX die Meldung an, statt einen
 * Programmfehler zu melden.
 */
public class KernelException extends ArithmeticException {

    /** Nummern wie in {@code lib.rs} */
    enum Reason {
        MISSING, INPUT, SINGULAR, CANCELLED, NOT_CONVERGED, MEMORY, INTERNAL;

        static Reason of(int code) {
            return code > 0 && code < values().length ? values()[code] : INTERNAL;
        }
    }

    private final Reason reason;

    KernelException(Reason reason) {
        super(NbBundle.getMessage(KernelException.class, "KernelException." + reason));
        this.reason = reason;
    }

    Reason getReason() {
        return reason;
    }
}
