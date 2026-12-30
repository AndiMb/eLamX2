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
package de.elamx.jointsui.actions;

import de.elamx.core.OpenWindows;
import de.elamx.jointsui.BondedJointModuleData;
import de.elamx.jointsui.BondedJointTopComponent;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionRegistration;

@ActionID(category = "BondedJoint", id = "de.elamx.jointsui.actions.OpenBondedJointAction")
@ActionRegistration(iconBase = "de/elamx/jointsui/resources/bonded.png", displayName = "#CTL_OpenBondedJointAction")
@ActionReference(path = "eLamXActions/BondedJoint", position = 0)
public final class OpenBondedJointAction implements ActionListener {

    private final BondedJointModuleData context;

    public OpenBondedJointAction(BondedJointModuleData context) {
        this.context = context;
    }

    @Override
    public void actionPerformed(ActionEvent ev) {
        if (!OpenWindows.activate(BondedJointTopComponent.class, BondedJointModuleData.class, context)) {
            BondedJointTopComponent window = new BondedJointTopComponent(context);
            window.open();
            window.requestActive();
        }
    }
}
