/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.welcome;

import de.elamx.utilities.ThemeColors;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.JLabel;
import org.openide.util.NbBundle;

/**
 *
 * @author Andreas Hauffe
 */
public class HallOfFamePanel extends ContentPanel {

    private int row = 0;

    @SuppressWarnings("this-escape")
    public HallOfFamePanel() {
        super(NbBundle.getMessage(HallOfFamePanel.class, "HallOfFamePanel.title"));
        setLayout(new GridBagLayout());
        addGroup("HallOfFamePanel.jLabel1.text", "HallOfFamePanel.jLabel2.text");
        addGroup("HallOfFamePanel.jLabel3.text", "HallOfFamePanel.jLabel4.text", "HallOfFamePanel.jLabel8.text");
        addGroup("HallOfFamePanel.jLabel5.text", "HallOfFamePanel.jLabel6.text", "HallOfFamePanel.jLabel7.text");
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 2;
        c.gridy = row;
        c.weightx = 1.0;
        c.weighty = 1.0;
        add(new JLabel(), c);
    }

    private void addGroup(String head, String... names) {
        JLabel title = add(head, Constants.semiBold(Constants.FONT_SIZE), 0);
        title.setForeground(ThemeColors.foreground(Constants.BLUE));
        for (String name : names) {
            add(name, Constants.regular(Constants.FONT_SIZE), 1);
            row++;
        }
    }

    private JLabel add(String key, Font font, int column) {
        JLabel label = new JLabel(NbBundle.getMessage(HallOfFamePanel.class, key));
        label.setFont(font);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = column;
        c.gridy = row;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(0, 0, 10, 24);
        add(label, c);
        return label;
    }
}
