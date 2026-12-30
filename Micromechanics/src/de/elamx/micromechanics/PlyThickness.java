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
package de.elamx.micromechanics;

/**
 * Dicke und Faservolumenanteil einer Lage ohne Poren aus dem Flächengewicht der Fasern.
 *
 * @param arealWeight Masse der Fasern in g/m²
 * @param resinContent Massenanteil des Harzes, 0 bis 1
 * @param phi Faservolumenanteil, 0 bis 1
 * @param thickness Lagendicke in mm
 * @param density Dichte der Lage in t/mm³
 */
public record PlyThickness(double arealWeight, double resinContent, double phi, double thickness, double density) {

    /** Darüber lassen sich Lagen kaum noch fertigen. */
    public static final double PHI_HIGH = 0.75;
    /** Dichteste Packung gleicher runder Fasern, π/(2√3) */
    public static final double PHI_MAX = Math.PI / (2.0 * Math.sqrt(3.0));

    /** g/m² in t/mm² */
    private static final double TO_TONS = 1.0E-12;

    /** @param fibreDensity in t/mm³, wie {@code matrixDensity} */
    public static PlyThickness fromResinContent(double arealWeight, double resinContent, double fibreDensity, double matrixDensity) {
        check(resinContent);
        double fibre = (1.0 - resinContent) / fibreDensity;
        double phi = fibre / (fibre + resinContent / matrixDensity);
        return create(arealWeight, resinContent, phi, fibreDensity, matrixDensity);
    }

    /** @param fibreDensity in t/mm³, wie {@code matrixDensity} */
    public static PlyThickness fromPhi(double arealWeight, double phi, double fibreDensity, double matrixDensity) {
        check(phi);
        double resin = (1.0 - phi) * matrixDensity;
        return create(arealWeight, resin / (resin + phi * fibreDensity), phi, fibreDensity, matrixDensity);
    }

    private static void check(double fraction) {
        if (!(fraction > 0.0 && fraction < 1.0)) {
            throw new IllegalArgumentException("" + fraction);
        }
    }

    private static PlyThickness create(double arealWeight, double resinContent, double phi, double fibreDensity, double matrixDensity) {
        if (!(arealWeight > 0.0 && fibreDensity > 0.0 && matrixDensity > 0.0)) {
            throw new IllegalArgumentException(arealWeight + ", " + fibreDensity + ", " + matrixDensity);
        }
        return new PlyThickness(arealWeight, resinContent, phi, arealWeight * TO_TONS / (fibreDensity * phi),
                phi * fibreDensity + (1.0 - phi) * matrixDensity);
    }

    /** @return ob runde Fasern so dicht liegen können */
    public boolean isPossible() {
        return phi < PHI_MAX;
    }
}
