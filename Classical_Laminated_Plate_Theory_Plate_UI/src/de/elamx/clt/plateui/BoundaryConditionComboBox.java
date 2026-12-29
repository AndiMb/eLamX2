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

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Image;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import org.openide.util.ImageUtilities;

/** Auswahl der Randbedingung einer Platte mit Bild. */
public class BoundaryConditionComboBox extends JComboBox<Integer> {

    private static final String[] NAMES = new String[]{"SS", "CC", "CF", "FF", "SC", "SF"};
    private static final int MINIMUM_POPUP_WIDTH = 150;

    private boolean layingOut = false;

    @SuppressWarnings("this-escape")
    public BoundaryConditionComboBox() {
        super(new Integer[]{0, 1, 2, 3, 4, 5});
        setRenderer(new Renderer());
    }

    /** Kurzname der Randbedingung mit der Nummer aus den Eingaben. */
    public static String getName(int boundaryCondition) {
        return NAMES[boundaryCondition];
    }

    // Die Liste richtet sich nach dieser Breite und darf breiter sein als das Feld
    @Override
    public Dimension getSize() {
        Dimension dim = super.getSize();
        if (!layingOut) {
            dim.width = Math.max(MINIMUM_POPUP_WIDTH, dim.width);
        }
        return dim;
    }

    @Override
    public void doLayout() {
        try {
            layingOut = true;
            super.doLayout();
        } finally {
            layingOut = false;
        }
    }

    private static class Renderer extends JLabel implements ListCellRenderer<Integer> {

        private final ImageIcon[] icons = new ImageIcon[NAMES.length];

        Renderer() {
            setOpaque(true);
            setHorizontalAlignment(LEFT);
            setVerticalAlignment(CENTER);
            for (int i = 0; i < NAMES.length; i++) {
                Image image = ImageUtilities.loadImage("de/elamx/clt/plateui/resources/" + NAMES[i] + ".png");
                if (image != null) {
                    icons[i] = new ImageIcon(image, NAMES[i]);
                }
            }
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Integer> list, Integer value, int index,
                boolean isSelected, boolean cellHasFocus) {
            setBackground(isSelected ? list.getSelectionBackground() : list.getBackground());
            setForeground(isSelected ? list.getSelectionForeground() : list.getForeground());
            // Im geschlossenen Feld (index -1) steht nur der Name
            setIcon(index == -1 ? null : icons[value]);
            setText(NAMES[value]);
            setFont(icons[value] != null ? list.getFont() : list.getFont().deriveFont(Font.ITALIC));
            return this;
        }
    }
}
