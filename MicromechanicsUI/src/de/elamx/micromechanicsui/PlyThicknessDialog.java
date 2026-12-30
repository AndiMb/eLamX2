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

import de.elamx.laminate.DataLayer;
import de.elamx.micromechanics.MicroMechanicMaterial;
import java.beans.PropertyChangeListener;
import java.util.List;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;

/** Lagendicke für ausgewählte Lagen eines Laminats. */
public final class PlyThicknessDialog {

    private PlyThicknessDialog() {
    }

    public static void show(List<? extends DataLayer> layers) {
        PlyInput input = createInput(layers);
        DialogDescriptor dialog = new DialogDescriptor(new PlyThicknessPanel(input, 300), PlyInput.text("title"));
        PropertyChangeListener listener = evt -> dialog.setValid(input.isUsable());
        input.addPropertyChangeListener(listener);
        dialog.setValid(input.isUsable());
        if (DialogDisplayer.getDefault().notify(dialog) == NotifyDescriptor.OK_OPTION) {
            PlyTakeOver.setThickness(layers, input.calculate().thickness());
        }
    }

    /** Ein mikromechanisches Material kennt Dichten und Faservolumenanteil; bei verschiedenen Materialien gibt es keine Vorgabe. */
    static PlyInput createInput(List<? extends DataLayer> layers) {
        PlyInput input = new PlyInput();
        List<Object> materials = layers.stream().<Object>map(DataLayer::getMaterial).distinct().toList();
        if (materials.size() == 1 && materials.get(0) instanceof MicroMechanicMaterial material
                && material.getFibre() != null && material.getMatrix() != null) {
            input.setDensities(material.getFibre().getRho(), material.getMatrix().getRho());
            double phi = 100.0 * material.getPhi();
            if (PlyQuantity.PHI.isAllowed(phi)) {
                input.set(PlyQuantity.PHI, phi);
                // Die Steifigkeiten gehören zu diesem Anteil, die Dicke soll dazu passen
                input.setFromPhi(true);
            }
        }
        return input;
    }
}
