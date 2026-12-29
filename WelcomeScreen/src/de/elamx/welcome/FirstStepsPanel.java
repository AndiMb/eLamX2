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
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.View;
import org.openide.util.ImageUtilities;
import org.openide.util.NbBundle;

/**
 * Drei Karten nebeneinander, eine je Schritt.
 *
 * @author Andreas Hauffe
 */
public class FirstStepsPanel extends ContentPanel {

    private static final int TEXT_WIDTH = 150;

    @SuppressWarnings("this-escape")
    public FirstStepsPanel() {
        super(NbBundle.getMessage(FirstStepsPanel.class, "FirstStepsPanel.title"));
        setLayout(new GridBagLayout());

        JPanel material = card(0, "FirstStepsPanel.step1HeadLabel.text");
        addColumn(material, 0, "NewMaterial", "FirstStepsPanel.step1TextLabel.text");
        JLabel or = new JLabel(text("FirstStepsPanel.orLabel.text"));
        or.setFont(Constants.regular(Constants.FONT_SIZE));
        material.add(or, constraints(1, 1, GridBagConstraints.CENTER, 0));
        addColumn(material, 2, "ImportMaterial", "FirstStepsPanel.step1Text2Label.text");

        JPanel laminate = card(1, "FirstStepsPanel.step2HeadLabel.text");
        addColumn(laminate, 0, "NewLaminate", "FirstStepsPanel.step2TextLabel.text");

        JPanel calculation = card(2, "FirstStepsPanel.step3HeadLabel.text");
        addColumn(calculation, 0, null, "FirstStepsPanel.step3TextLabel.text");

        GridBagConstraints rest = new GridBagConstraints();
        rest.gridx = 3;
        rest.gridy = 1;
        rest.weightx = 1.0;
        rest.weighty = 1.0;
        add(new JLabel(), rest);
    }

    private static String text(String key) {
        return NbBundle.getMessage(FirstStepsPanel.class, key);
    }

    private JPanel card(int column, String title) {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(ThemeColors.background(Constants.GRAY_10));
        card.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        JLabel label = new JLabel(text(title));
        label.setFont(Constants.semiBold(18));
        label.setForeground(ThemeColors.foreground(Constants.BLUE));
        GridBagConstraints head = constraints(0, 0, GridBagConstraints.WEST, 10);
        head.gridwidth = 3;
        card.add(label, head);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = column;
        c.gridy = 0;
        c.fill = GridBagConstraints.BOTH;
        c.insets = new Insets(0, column == 0 ? 0 : 16, 0, 0);
        add(card, c);
        return card;
    }

    private static void addColumn(JPanel card, int column, String icon, String key) {
        if (icon != null) {
            card.add(new JLabel(ImageUtilities.loadImageIcon("de/elamx/welcome/resources/" + icon + ".png", false)),
                    constraints(column, 1, GridBagConstraints.WEST, 8));
        }
        JLabel label = new JLabel(text(key));
        label.setFont(Constants.regular(Constants.FONT_SIZE));
        // Html-Texte brechen erst um, wenn die Breite feststeht
        ((View) label.getClientProperty(BasicHTML.propertyKey)).setSize(TEXT_WIDTH, 0);
        Dimension size = new Dimension(TEXT_WIDTH, label.getPreferredSize().height);
        label.setPreferredSize(size);
        label.setMinimumSize(size);
        label.setVerticalAlignment(JLabel.TOP);
        GridBagConstraints c = constraints(column, icon != null ? 2 : 1, GridBagConstraints.NORTHWEST, 0);
        c.weighty = 1.0;
        card.add(label, c);
    }

    private static GridBagConstraints constraints(int column, int row, int anchor, int bottom) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = column;
        c.gridy = row;
        c.anchor = anchor;
        c.insets = new Insets(0, column == 0 ? 0 : 14, bottom, 0);
        return c;
    }
}
