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
import de.elamx.jointsui.BoltedJointModuleData;
import de.elamx.jointsui.BoltedJointTopComponent;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionRegistration;

@ActionID(category = "BoltedJoint", id = "de.elamx.jointsui.actions.OpenBoltedJointAction")
@ActionRegistration(iconBase = "de/elamx/jointsui/resources/bolted.png", displayName = "#CTL_OpenBoltedJointAction")
@ActionReference(path = "eLamXActions/BoltedJoint", position = 0)
public final class OpenBoltedJointAction implements ActionListener {

    private final BoltedJointModuleData context;

    public OpenBoltedJointAction(BoltedJointModuleData context) {
        this.context = context;
    }

    @Override
    public void actionPerformed(ActionEvent ev) {
        if (!OpenWindows.activate(BoltedJointTopComponent.class, BoltedJointModuleData.class, context)) {
            BoltedJointTopComponent window = new BoltedJointTopComponent(context);
            window.open();
            window.requestActive();
        }
    }
}
