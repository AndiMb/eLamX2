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
package de.elamx.sandwichui;

import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.sandwich.SandwichResult;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import org.openide.util.NbBundle;

/** Masse und Größe des Gleichungssystems */
final class InfoPanel extends FormPanel {

    private final JLabel weight = createValueLabel();
    private final JLabel unknowns = createValueLabel();

    InfoPanel() {
        setBorder(BorderFactory.createTitledBorder(text("title")));
        addWideRow(new JLabel(text("weight")), weight);
        addWideRow(new JLabel(text("unknowns")), unknowns);
        arrange();
        show(null);
    }

    private static String text(String key) {
        return NbBundle.getMessage(InfoPanel.class, "InfoPanel." + key);
    }

    /** @param result {@code null}, wenn es keines gibt */
    void show(SandwichResult result) {
        weight.setText(result == null ? " " : GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_DENSITY).format(result.getAreaWeight()));
        unknowns.setText(result == null ? " " : Integer.toString(result.getUnknowns()));
    }
}
