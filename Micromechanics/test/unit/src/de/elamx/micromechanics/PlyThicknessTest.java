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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** Prüfwerte mit Dichten aus Datenblättern, unabhängig nachgerechnet. */
public class PlyThicknessTest {

    @Test
    public void thicknessFromResinContent() {
        // AS4 in 8552: Datenblatt 0,130 mm, φ 57,42 %, ρ 1,58 g/cm³
        PlyThickness as4 = PlyThickness.fromResinContent(134.0, 0.35, 1.79E-9, 1.30E-9);
        assertEquals(0.574244, as4.phi(), 1.0E-6);
        assertEquals(0.130363, as4.thickness(), 1.0E-6);
        assertEquals(1.581380E-9, as4.density(), 1.0E-15);
        // IM7 in 8552: Datenblatt 0,131 mm, φ 57,70 %, ρ 1,57 g/cm³
        PlyThickness im7 = PlyThickness.fromResinContent(134.0, 0.35, 1.77E-9, 1.30E-9);
        assertEquals(0.576989, im7.phi(), 1.0E-6);
        assertEquals(0.131209, im7.thickness(), 1.0E-6);
        assertEquals(1.571185E-9, im7.density(), 1.0E-15);
        // Gewebe 193 g/m² mit 37 %: Datenblatt 0,195 mm
        assertEquals(0.195013, PlyThickness.fromResinContent(193.0, 0.37, 1.79E-9, 1.30E-9).thickness(), 1.0E-6);
    }

    @Test
    public void bothDirectionsFitTogetherAndKeepTheMass() {
        for (double resin = 0.05; resin < 1.0; resin += 0.1) {
            PlyThickness ply = PlyThickness.fromResinContent(200.0, resin, 1.8E-9, 1.2E-9);
            PlyThickness back = PlyThickness.fromPhi(200.0, ply.phi(), 1.8E-9, 1.2E-9);
            assertEquals(resin, back.resinContent(), 1.0E-12);
            assertEquals(ply.thickness(), back.thickness(), 1.0E-12);
            // Gesamtmasse je Fläche: Fasern durch ihren Massenanteil
            assertEquals(200.0E-12 / (1.0 - resin), ply.density() * ply.thickness(), 1.0E-22);
        }
    }

    @Test
    public void limits() {
        assertTrue(PlyThickness.fromPhi(134.0, 0.9068, 1.79E-9, 1.3E-9).isPossible());
        assertFalse(PlyThickness.fromPhi(134.0, 0.907, 1.79E-9, 1.3E-9).isPossible());
        assertThrows(IllegalArgumentException.class, () -> PlyThickness.fromResinContent(134.0, 0.0, 1.79E-9, 1.3E-9));
        assertThrows(IllegalArgumentException.class, () -> PlyThickness.fromResinContent(134.0, 1.0, 1.79E-9, 1.3E-9));
        assertThrows(IllegalArgumentException.class, () -> PlyThickness.fromResinContent(134.0, 0.35, 0.0, 1.3E-9));
        assertThrows(IllegalArgumentException.class, () -> PlyThickness.fromPhi(134.0, 0.6, 1.79E-9, Double.NaN));
    }
}
