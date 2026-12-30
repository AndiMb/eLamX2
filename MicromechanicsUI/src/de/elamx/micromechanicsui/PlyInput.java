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
package de.elamx.micromechanicsui;

import de.elamx.core.QuantityInput;
import de.elamx.core.RawQuantity;
import de.elamx.core.RawResult;
import de.elamx.micromechanics.PlyThickness;
import java.util.ArrayList;
import java.util.List;
import org.openide.util.NbBundle;

/** Eingabe für die Lagendicke mit dem Ergebnis dazu. */
final class PlyInput extends QuantityInput<PlyQuantity> {

    static final String PROP_FROM_PHI = "PROP_FROM_PHI";

    private boolean fromPhi;

    PlyInput() {
        super(PlyQuantity.class);
    }

    /** @return ob der Faservolumenanteil statt des Harzmassenanteils gegeben ist */
    boolean isFromPhi() {
        return fromPhi;
    }

    void setFromPhi(boolean fromPhi) {
        boolean old = this.fromPhi;
        this.fromPhi = fromPhi;
        fire(PROP_FROM_PHI, old, fromPhi);
    }

    /** Übernimmt die Dichten von Faser und Matrix. Unbrauchbare gelten als nicht angegeben, statt eine falsche Dicke zu liefern. */
    void setDensities(double fibre, double matrix) {
        set(PlyQuantity.FIBRE_DENSITY, PlyQuantity.FIBRE_DENSITY.isAllowed(fibre) ? fibre : Double.NaN);
        set(PlyQuantity.MATRIX_DENSITY, PlyQuantity.MATRIX_DENSITY.isAllowed(matrix) ? matrix : Double.NaN);
    }

    /** @return {@code null}, solange eine Dichte fehlt */
    PlyThickness calculate() {
        if (!isGiven(PlyQuantity.FIBRE_DENSITY) || !isGiven(PlyQuantity.MATRIX_DENSITY)) {
            return null;
        }
        double weight = get(PlyQuantity.AREAL_WEIGHT);
        double fibre = get(PlyQuantity.FIBRE_DENSITY);
        double matrix = get(PlyQuantity.MATRIX_DENSITY);
        return fromPhi ? PlyThickness.fromPhi(weight, get(PlyQuantity.PHI) / 100.0, fibre, matrix)
                : PlyThickness.fromResinContent(weight, get(PlyQuantity.RESIN_CONTENT) / 100.0, fibre, matrix);
    }

    /** @return ob das Ergebnis übernommen werden darf */
    boolean isUsable() {
        PlyThickness ply = calculate();
        return ply != null && ply.isPossible();
    }

    List<String> getNotes() {
        PlyThickness ply = calculate();
        if (ply == null) {
            return List.of(text("missing"));
        }
        List<String> notes = new ArrayList<>();
        if (!ply.isPossible()) {
            notes.add(text("impossible"));
        } else if (ply.phi() > PlyThickness.PHI_HIGH) {
            notes.add(text("high"));
        }
        notes.add(text("pores"));
        return notes;
    }

    RawResult toRaw() {
        PlyThickness ply = calculate();
        List<RawQuantity> raw = new ArrayList<>();
        raw.add(RawQuantity.of("ply.areal_weight", "g/m²", get(PlyQuantity.AREAL_WEIGHT)));
        if (ply != null) {
            raw.add(RawQuantity.of("ply.fibre_density", "t/mm³", get(PlyQuantity.FIBRE_DENSITY)));
            raw.add(RawQuantity.of("ply.matrix_density", "t/mm³", get(PlyQuantity.MATRIX_DENSITY)));
            raw.add(RawQuantity.of("ply.resin_content", "", ply.resinContent()));
            raw.add(RawQuantity.of("ply.phi", "", ply.phi()));
            raw.add(RawQuantity.of("ply.thickness", "mm", ply.thickness()));
            raw.add(RawQuantity.of("ply.density", "t/mm³", ply.density()));
        }
        return new RawResult(raw, getNotes());
    }

    static String text(String key) {
        return NbBundle.getMessage(PlyInput.class, "PlyThickness." + key);
    }
}
