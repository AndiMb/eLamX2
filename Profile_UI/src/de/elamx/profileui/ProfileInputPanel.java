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
package de.elamx.profileui;

import de.elamx.clt.calculation.SecondLaminate;
import de.elamx.core.GlobalProperties;
import de.elamx.core.InputForm;
import de.elamx.profile.ProfileInput;
import de.elamx.profile.ProfileQuantity;
import de.elamx.profile.ProfileShape;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JTabbedPane;
import org.openide.util.NbBundle;

/** Eingabe in zwei Reitern: Querschnitt, Länge und Lasten. */
final class ProfileInputPanel extends JTabbedPane {

    /** Lagerung und Beiwert der Knicklast */
    private static final List<Double> FIXITIES = List.of(1.0, 2.046, 4.0, 0.25);

    private final SecondLaminate flange;
    private final InputForm<ProfileQuantity> section;

    ProfileInputPanel(ProfileModuleData data) {
        ProfileInput input = data.getInput();
        flange = new SecondLaminate(data.getLaminat(), input.getFlangeUuid(), input::setFlangeUuid, input::invalidate);
        section = new InputForm<>(ProfileInputPanel.class, input, ProfileQuantity.class);
        section.add("shape", section.choice("shape", ProfileShape.values(), input.getShape(), shape -> {
            input.setShape(shape);
            enable(shape);
        }));
        section.add(ProfileQuantity.WEB_HEIGHT, ProfileQuantity.FLANGE_WIDTH_TOP, ProfileQuantity.FLANGE_WIDTH_BOTTOM);
        section.add("flange", flange);
        enable(input.getShape());
        addTab(text("tab.section"), section.arranged());

        InputForm<ProfileQuantity> loads = new InputForm<>(ProfileInputPanel.class, input, ProfileQuantity.class);
        loads.add(ProfileQuantity.LENGTH);
        List<Double> fixities = new ArrayList<>(FIXITIES);
        double fixity = input.get(ProfileQuantity.FIXITY);
        if (!fixities.contains(fixity)) {
            // Ein anderer Wert aus der Projektdatei bleibt erhalten
            fixities.add(fixity);
        }
        loads.add("FIXITY", InputForm.choice(fixities.toArray(Double[]::new), fixity, ProfileInputPanel::getFixityName, c -> input.set(ProfileQuantity.FIXITY, c)));
        loads.add(ProfileQuantity.FORCE_N, ProfileQuantity.MOMENT_Y, ProfileQuantity.MOMENT_Z, ProfileQuantity.TORQUE);
        addTab(text("tab.loads"), loads.arranged());
    }

    private static String getFixityName(double c) {
        int index = FIXITIES.indexOf(c);
        return index >= 0 ? text("fixity." + index) : "C = " + GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_DOUBLE).format(c);
    }

    private void enable(ProfileShape shape) {
        section.setUsed(ProfileQuantity.FLANGE_WIDTH_TOP, shape.isUsed(ProfileQuantity.FLANGE_WIDTH_TOP));
        section.setUsed(ProfileQuantity.FLANGE_WIDTH_BOTTOM, shape.isUsed(ProfileQuantity.FLANGE_WIDTH_BOTTOM));
        flange.setEnabled(shape.hasFlanges());
    }

    private static String text(String key) {
        return NbBundle.getMessage(ProfileInputPanel.class, "InputPanel." + key);
    }

    void cleanup() {
        flange.cleanup();
    }
}
