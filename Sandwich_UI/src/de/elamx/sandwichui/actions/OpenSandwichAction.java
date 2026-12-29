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
package de.elamx.sandwichui.actions;

import de.elamx.core.OpenWindows;
import de.elamx.sandwichui.SandwichModuleData;
import de.elamx.sandwichui.SandwichTopComponent;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionReferences;
import org.openide.awt.ActionRegistration;

@ActionID(category = "Sandwich", id = "de.elamx.sandwichui.actions.OpenSandwichAction")
@ActionRegistration(iconBase = "de/elamx/sandwichui/resources/sandwich.png", displayName = "#CTL_OpenSandwichAction")
@ActionReferences({
    @ActionReference(path = "eLamXActions/Sandwich", position = 0)
})
public final class OpenSandwichAction implements ActionListener {

    private final SandwichModuleData context;

    public OpenSandwichAction(SandwichModuleData context) {
        this.context = context;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!OpenWindows.activate(SandwichTopComponent.class, SandwichModuleData.class, context)) {
            SandwichTopComponent window = new SandwichTopComponent(context);
            window.open();
            window.requestActive();
        }
    }
}
