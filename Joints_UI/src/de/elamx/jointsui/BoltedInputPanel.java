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
import de.elamx.joints.BoltQuantity;
import de.elamx.joints.BoltedJointInput;
import java.util.stream.IntStream;
import javax.swing.JComboBox;
import javax.swing.JTabbedPane;
import org.openide.util.NbBundle;

/** Eingabe in drei Reitern: Verbindung, zweites Teil und Bolzen, Festigkeiten. */
final class BoltedInputPanel extends JTabbedPane {

    private final SecondLaminate partner;

    BoltedInputPanel(BoltedJointModuleData data) {
        BoltedJointInput input = data.getInput();
        InputForm<BoltQuantity> joint = form(input);
        joint.add("shearPlanes", InputForm.choice(new Integer[]{1, 2}, input.getShearPlanes(), n -> text("shearPlanes." + n), input::setShearPlanes));
        joint.add("bolts", InputForm.choice(IntStream.rangeClosed(1, BoltedJointInput.MAX_BOLTS).boxed().toArray(Integer[]::new), input.getBolts(),
                n -> Integer.toString(n), n -> {
                    input.setBolts(n);
                    joint.setUsed(BoltQuantity.PITCH_LENGTH, n > 1);
                }));
        joint.add(BoltQuantity.LOAD, BoltQuantity.DIAMETER, BoltQuantity.PITCH_WIDTH, BoltQuantity.PITCH_LENGTH, BoltQuantity.EDGE_DISTANCE);
        joint.setUsed(BoltQuantity.PITCH_LENGTH, input.getBolts() > 1);
        addTab(text("tab.joint"), joint.arranged());

        InputForm<BoltQuantity> parts = form(input);
        partner = new SecondLaminate(data.getLaminat(), input.getPartnerUuid(), input::setPartnerUuid, input::invalidate);
        JComboBox<Boolean> type = InputForm.choice(new Boolean[]{false, true}, input.isPartnerPlate(), plate -> text("partnerType." + plate), plate -> {
            input.setPartnerPlate(plate);
            enablePartner(parts, plate);
        });
        parts.add("partnerType", type);
        parts.add("partner", partner);
        parts.add(BoltQuantity.PARTNER_E, BoltQuantity.PARTNER_T, BoltQuantity.BOLT_E);
        parts.add("fastener", parts.choice("fastener", BoltedJointInput.Fastener.values(), input.getFastener(), input::setFastener));
        enablePartner(parts, input.isPartnerPlate());
        addTab(text("tab.parts"), parts.arranged());

        addTab(text("tab.strength"), form(input).add(BoltQuantity.ALLOW_TENSION, BoltQuantity.ALLOW_BEARING, BoltQuantity.ALLOW_SHEAROUT, BoltQuantity.ALLOW_BOLT_SHEAR,
                BoltQuantity.RELIEF_C).arranged());
    }

    private static InputForm<BoltQuantity> form(BoltedJointInput input) {
        return new InputForm<>(BoltedInputPanel.class, input, BoltQuantity.class);
    }

    private void enablePartner(InputForm<BoltQuantity> form, boolean plate) {
        partner.setEnabled(!plate);
        form.setUsed(BoltQuantity.PARTNER_E, plate);
        form.setUsed(BoltQuantity.PARTNER_T, plate);
    }

    static String text(String key) {
        return NbBundle.getMessage(BoltedInputPanel.class, "InputPanel." + key);
    }

    void cleanup() {
        partner.cleanup();
    }
}
