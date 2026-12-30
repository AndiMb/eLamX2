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

import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.profile.ProfileResult;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import org.openide.util.NbBundle;

/** Steifigkeiten, Schwerpunkt und Masse. */
final class ProfileInfoPanel extends FormPanel implements Consumer<ProfileResult> {

    private final JLabel ea = add("ea", "N");
    private final JLabel eiY = add("eiY", "N mm²");
    private final JLabel eiZ = add("eiZ", "N mm²");
    private final JLabel eiYZ = add("eiYZ", "N mm²");
    private final JLabel gj = add("gj", "N mm²");
    private final JLabel centroid = add("centroid", "mm");
    private final JLabel mass = add("mass", "g/m");

    ProfileInfoPanel() {
        setBorder(BorderFactory.createTitledBorder(text("title")));
        arrange();
    }

    private JLabel add(String key, String unit) {
        JLabel label = new JLabel(text(key));
        label.setToolTipText(unit);
        JLabel value = createValueLabel();
        value.setName(key);
        addWideRow(label, value);
        return value;
    }

    private static String text(String key) {
        return NbBundle.getMessage(ProfileInfoPanel.class, "InfoPanel." + key);
    }

    @Override
    public void accept(ProfileResult result) {
        ea.setText(result == null ? " " : format(result.ea()));
        eiY.setText(result == null ? " " : format(result.eiY()));
        eiZ.setText(result == null ? " " : format(result.eiZ()));
        // Bei symmetrischen Querschnitten bleibt nur ein Rundungsrest
        eiYZ.setText(result == null ? " " : format(Math.abs(result.eiYZ()) < 1.0E-9 * (result.eiY() + result.eiZ()) ? 0.0 : result.eiYZ()));
        gj.setText(result == null ? " " : format(result.gj()));
        centroid.setText(result == null ? " " : ProfileResultPanel.format(GlobalProperties.FORMAT_THICKNESS, result.y()) + " / "
                + ProfileResultPanel.format(GlobalProperties.FORMAT_THICKNESS, result.z()));
        // t/mm in g/m
        mass.setText(result == null ? " " : ProfileResultPanel.format(GlobalProperties.FORMAT_DOUBLE, result.mass() * 1.0E9));
    }

    private static String format(double value) {
        return ProfileResultPanel.format(GlobalProperties.FORMAT_STIFFNESS, value);
    }
}
