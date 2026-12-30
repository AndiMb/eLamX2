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
package de.elamx.clt.plate.Boundary;

/** Ansatzfunktionen, aus denen das Ritz-Verfahren die Durchbiegung zusammensetzt. */
public enum Ansatz {

    /** Abschnittsweise Legendre-Polynome, siehe {@link Boundary_Legendre}. */
    LEGENDRE(20, 30, 40),
    /** Eigenformen des Bernoulli-Balkens mit denselben Rändern. */
    BEAM(10, 20, 40);

    private static final int SC = 4;

    private final int defaultTerms;
    private final int maxInputTerms;
    private final int maxTerms;

    Ansatz(int defaultTerms, int maxInputTerms, int maxTerms) {
        this.defaultTerms = defaultTerms;
        this.maxInputTerms = maxInputTerms;
        this.maxTerms = maxTerms;
    }

    /** Vorgabe für neue Berechnungen. */
    public int getDefaultTerms() {
        return defaultTerms;
    }

    /** Größte Zahl der Terme, die sich im Fenster eingeben lässt. */
    public int getMaxInputTerms() {
        return maxInputTerms;
    }

    /**
     * Größte Zahl der Terme, mit der gerechnet wird. Für die Balken-Eigenformen
     * gibt es darüber keine Integrale.
     */
    public int getMaxTerms(int boundaryCondition) {
        return this == BEAM && boundaryCondition == SC ? 20 : maxTerms;
    }
}
