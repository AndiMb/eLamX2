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
package de.elamx.clt.plateui;

import de.elamx.clt.plateui.buckling.ResultPanel;
import de.view3d.View3D;
import java.awt.Color;
import java.awt.Insets;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JToggleButton;
import javax.swing.JToolBar;
import org.openide.util.ImageUtilities;
import org.openide.util.NbBundle;
import org.openide.util.NbPreferences;

/** Legende auf der 3D-Ansicht, wie sie Beulen, Verformung und Schwingung zeigen. */
public final class View3DLegend {

    private View3DLegend() {
    }

    /**
     * Ergänzt die Knöpfe der Ansicht um den Schalter für die Legende.
     *
     * @param preference unter diesem Namen bleibt der Schalter gespeichert
     */
    public static void addButton(View3D view3D, String preference) {
        JToggleButton button = new JToggleButton();
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setIcon(ImageUtilities.loadImageIcon("de/elamx/clt/plateui/resources/legend24.png", false));
        button.setToolTipText(NbBundle.getMessage(ResultPanel.class, "legendButton.tip"));
        button.setSelected(NbPreferences.forModule(View3DLegend.class).getBoolean(preference, true));
        view3D.setShowHud(button.isSelected());
        button.addActionListener(e -> {
            view3D.setShowHud(button.isSelected());
            NbPreferences.forModule(View3DLegend.class).putBoolean(preference, button.isSelected());
        });
        JToolBar bar = new JToolBar();
        bar.add(button);
        view3D.addAdditionalButtonBar(bar);
    }

    /**
     * @param html Zeilen, getrennt durch {@code <br>}
     */
    public static void show(View3D view3D, String title, String html) {
        JLabel label = new JLabel("<html><b>" + title + "</b><br>" + html + "</html>");
        // Der Hintergrund der 3D-Ansicht ist auch im dunklen Design hell
        label.setForeground(Color.BLACK);
        label.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Color.BLACK), BorderFactory.createEmptyBorder(10, 10, 10, 10)));
        label.setSize(label.getPreferredSize());
        BufferedImage image = new BufferedImage(label.getWidth(), label.getHeight(), BufferedImage.TYPE_INT_ARGB);
        label.paint(image.getGraphics());
        view3D.setHUDImage(image);
    }
}
