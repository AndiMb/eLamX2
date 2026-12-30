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

import de.elamx.clt.calculation.SecondLaminate;
import de.elamx.core.InputForm;
import de.elamx.joints.BondQuantity;
import de.elamx.joints.BondedJointInput;
import javax.swing.JTabbedPane;

/** Eingabe in zwei Reitern: Verbindung und Klebstoff. */
final class BondedInputPanel extends JTabbedPane {

    private final SecondLaminate partner;

    BondedInputPanel(BondedJointModuleData data) {
        BondedJointInput input = data.getInput();
        partner = new SecondLaminate(data.getLaminat(), input.getPartnerUuid(), input::setPartnerUuid, input::invalidate);
        partner.setEnabled(input.getType() == BondedJointInput.Type.DOUBLE);
        InputForm<BondQuantity> joint = new InputForm<>(BondedInputPanel.class, input, BondQuantity.class);
        joint.add("type", joint.choice("type", BondedJointInput.Type.values(), input.getType(), type -> {
            input.setType(type);
            partner.setEnabled(type == BondedJointInput.Type.DOUBLE);
        }));
        joint.add("laps", partner);
        joint.add(BondQuantity.LOAD, BondQuantity.OVERLAP, BondQuantity.BOND_THICKNESS);
        addTab(BoltedInputPanel.text("tab.joint"), joint.arranged());
        addTab(BoltedInputPanel.text("tab.adhesive"), new InputForm<>(BondedInputPanel.class, input, BondQuantity.class)
                .add(BondQuantity.ADHESIVE_E, BondQuantity.ADHESIVE_G, BondQuantity.ALLOW_SHEAR, BondQuantity.ALLOW_PEEL).arranged());
    }

    void cleanup() {
        partner.cleanup();
    }
}
