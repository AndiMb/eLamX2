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
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.event.ActionListener;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;

/**
 * Startseite mit Kopf, Reitern und dem Inhalt des gewählten Reiters.
 *
 * @author Andreas Hauffe
 */
public class MainPanel extends JPanel {

    private final JComponent[] tabs;
    private final TabButton[] buttons;
    private final boolean[] tabAdded;
    private final CardLayout cards = new CardLayout();
    private final JPanel contentPanel = new JPanel(cards);

    @SuppressWarnings("this-escape")
    public MainPanel(JComponent... tabs) {
        super(new BorderLayout());
        this.tabs = tabs;
        tabAdded = new boolean[tabs.length];
        buttons = new TabButton[tabs.length];

        Color background = ThemeColors.background(Color.WHITE);
        setBackground(background);
        contentPanel.setBackground(background);
        contentPanel.setBorder(BorderFactory.createEmptyBorder(24, 32, 24, 32));

        JPanel tabButtonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabButtonPanel.setBackground(background);
        tabButtonPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ThemeColors.background(Constants.GRAY_20)),
                BorderFactory.createEmptyBorder(8, 32 - TabButton.PADDING, 0, 0)));
        ActionListener al = e -> {
            int index = ((TabButton) e.getSource()).getTabIndex();
            switchTab(index);
            WelcomeOptions.getDefault().setLastActiveTab(index);
        };
        for (int i = 0; i < buttons.length; i++) {
            buttons[i] = new TabButton(tabs[i].getName(), i);
            buttons[i].addActionListener(al);
            tabButtonPanel.add(buttons[i]);
        }

        JPanel top = new JPanel(new BorderLayout());
        top.add(new HeaderPanel(), BorderLayout.CENTER);
        top.add(tabButtonPanel, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);
        add(contentPanel, BorderLayout.CENTER);

        int activeTabIndex = WelcomeOptions.getDefault().getLastActiveTab();
        if (WelcomeOptions.getDefault().isSecondStart() && activeTabIndex < 0) {
            activeTabIndex = 1;
            WelcomeOptions.getDefault().setLastActiveTab(1);
        }
        switchTab(Math.min(Math.max(0, activeTabIndex), tabs.length - 1));
    }

    /** Ein Reiter kommt erst beim ersten Öffnen dazu, vorher lädt er keine Neuigkeiten. */
    private void switchTab(int tabIndex) {
        String name = String.valueOf(tabIndex);
        if (!tabAdded[tabIndex]) {
            contentPanel.add(tabs[tabIndex], name);
            tabAdded[tabIndex] = true;
        }
        for (TabButton button : buttons) {
            button.setSelected(button.getTabIndex() == tabIndex);
        }
        cards.show(contentPanel, name);
        tabs[tabIndex].requestFocusInWindow();
    }
}
