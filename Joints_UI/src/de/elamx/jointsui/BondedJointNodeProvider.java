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
package de.elamx.jointsui;

import de.elamx.clt.calculation.QuantityModuleNode;
import de.elamx.fileview.eLamXModuleDataNodeProvider;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.modules.eLamXModuleData;
import org.openide.nodes.Node;
import org.openide.util.lookup.ServiceProvider;

/** Einträge im Projektbaum. */
@ServiceProvider(service = eLamXModuleDataNodeProvider.class)
public final class BondedJointNodeProvider implements eLamXModuleDataNodeProvider {

    @Override
    public eLamXModuleData[] geteLamXModuleData(Laminat laminate) {
        return laminate.getLookup().lookupAll(BondedJointModuleData.class).toArray(eLamXModuleData[]::new);
    }

    @Override
    public Node getNodes(eLamXModuleData data) {
        return data instanceof BondedJointModuleData
                ? new QuantityModuleNode(data, "BondedJoint", "de.elamx.jointsui.actions.OpenBondedJointAction", "de/elamx/jointsui/resources/bonded.png") : null;
    }
}
