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

/**
 * Eingabe der Drapiersimulation.
 *
 * @param surface Oberfläche
 * @param startU Startpunkt auf dem Bauteil, siehe {@link Surface#getPoint}, -1 bis 1
 * @param startV wie startU
 * @param warpAngle Winkel der Kette (UD: der Fasern) am Startpunkt gegen die
 * Bezugsrichtung in Grad, positiv um die äußere Normale
 * @param weaveAngle Winkel vom Kett- zum Schussfaden im ungescherten Gewebe in
 * Grad, meist 90; bei UD ohne Bedeutung
 * @param spacing Maschenweite in mm
 * @param fabric Halbzeug
 * @param startLine Verlauf der ersten Fäden
 */
public record DrapingInput(Surface surface, double startU, double startV, double warpAngle, double weaveAngle, double spacing, Fabric fabric, StartLine startLine) {

    /** Grenzen des Winkels zwischen Kette und Schuss */
    public static final double MIN_WEAVE_ANGLE = 30.0;
    public static final double MAX_WEAVE_ANGLE = 150.0;
    /** Grenzen für das Verhältnis von Körpergröße zu Maschenweite */
    private static final double MIN_CELLS = 8.0;
    private static final double MAX_CELLS = 200.0;

    public DrapingInput {
        if (surface == null || fabric == null || startLine == null || !Double.isFinite(warpAngle)
                || !(Math.abs(startU) <= 1.0 && Math.abs(startV) <= 1.0)
                || !(weaveAngle >= MIN_WEAVE_ANGLE && weaveAngle <= MAX_WEAVE_ANGLE)) {
            throw new IllegalArgumentException("Drapierung: " + startU + " " + startV + " " + warpAngle + " " + weaveAngle);
        }
        // Etwas Spielraum für gerundete Werte
        if (!(spacing >= 0.99 * getMinimumSpacing(surface) && spacing <= 1.01 * getMaximumSpacing(surface))) {
            throw new IllegalArgumentException("Maschenweite: " + spacing);
        }
    }

    /** @return kleinste sinnvolle Maschenweite in mm */
    public static double getMinimumSpacing(Surface surface) {
        return surface.getSize() / MAX_CELLS;
    }

    /** @return größte sinnvolle Maschenweite in mm */
    public static double getMaximumSpacing(Surface surface) {
        return Math.max(1.5 * getMinimumSpacing(surface), Math.min(surface.getSize() / MIN_CELLS, 0.5 * surface.getSmallestRadius()));
    }
}
