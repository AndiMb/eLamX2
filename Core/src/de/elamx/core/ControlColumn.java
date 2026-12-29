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
package de.elamx.core;

import java.awt.Dimension;
import java.awt.Rectangle;
import javax.swing.GroupLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.LayoutStyle;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;

/**
 * Bedienspalte am rechten Rand eines Fensters: Eingabe, Knopf und Ergebnis
 * untereinander über die ganze Breite. Wird das Fenster zu niedrig, lässt sie
 * sich rollen und macht der Bildlaufleiste Platz.
 */
public final class ControlColumn extends JPanel implements Scrollable {

    @SuppressWarnings("this-escape")
    private ControlColumn(JComponent... components) {
        GroupLayout layout = new GroupLayout(this);
        setLayout(layout);
        GroupLayout.ParallelGroup horizontal = layout.createParallelGroup(GroupLayout.Alignment.LEADING);
        GroupLayout.SequentialGroup vertical = layout.createSequentialGroup();
        for (JComponent component : components) {
            if (component != components[0]) {
                vertical.addPreferredGap(LayoutStyle.ComponentPlacement.RELATED);
            }
            horizontal.addComponent(component, 0, GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE);
            vertical.addComponent(component, GroupLayout.PREFERRED_SIZE, GroupLayout.DEFAULT_SIZE, GroupLayout.PREFERRED_SIZE);
        }
        layout.setHorizontalGroup(horizontal);
        layout.setVerticalGroup(vertical.addContainerGap(GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE));
    }

    /** @return die Spalte, für {@link java.awt.BorderLayout#EAST} */
    public static JScrollPane create(JComponent... components) {
        return new JScrollPane(new ControlColumn(components), ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
    }

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return 16;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return visible.height;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return getParent() != null && getParent().getHeight() > getPreferredSize().height;
    }
}
