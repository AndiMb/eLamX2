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
package de.elamx.micromechanicsui.actions;

import de.elamx.laminate.DataLayer;
import de.elamx.micromechanicsui.PlyThicknessDialog;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionReferences;
import org.openide.awt.ActionRegistration;

/** Berechnet die Dicke der gewählten Lagen aus dem Flächengewicht der Fasern. */
@ActionID(category = "Laminate", id = "de.elamx.micromechanicsui.actions.PlyThicknessAction")
@ActionRegistration(displayName = "#CTL_PlyThicknessAction")
@ActionReferences({
    @ActionReference(path = "eLamXActions/Layer", position = 75)
})
public final class PlyThicknessAction implements ActionListener {

    private final List<DataLayer> context;

    public PlyThicknessAction(List<DataLayer> context) {
        this.context = context;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        PlyThicknessDialog.show(context);
    }
}
