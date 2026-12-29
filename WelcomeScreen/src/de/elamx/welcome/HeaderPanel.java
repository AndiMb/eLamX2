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
package de.elamx.welcome;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import org.openide.util.ImageUtilities;
import org.openide.util.NbBundle;

/** Kopf der Startseite: Logo oben links, Texte in dessen Flucht, rechts die Shape. */
class HeaderPanel extends JPanel {

    /** Die beiden Elemente der Shape im Raster der Bildmarke. */
    private static final double[][] SHAPE = {
        {74.27, 51.26, 54.71, 54.71, 54.71, 37.14, 35.15, 17.58, 57.67, 17.58, 74.27, 34.18},
        {17.58, 40.58, 37.14, 37.14, 37.14, 54.71, 56.70, 74.27, 34.18, 74.27, 17.58, 57.67}};
    private static final double SHAPE_LEFT = 17.58;
    private static final double SHAPE_SCALE = 5.6;

    /** Schutzraum um das Logo, in der Bilddatei enthalten. */
    private static final int LOGO_MARGIN = 16;
    private static final int LEFT = 32;

    @SuppressWarnings("this-escape")
    HeaderPanel() {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Constants.BLUE);

        Logo logo = new Logo("https://tu-dresden.de");
        logo.setIcon(ImageUtilities.loadImageIcon(text("HeaderPanel.logo"), false));
        logo.getAccessibleContext().setAccessibleName(text("HeaderPanel.logo.name"));
        add(logo, LEFT - LOGO_MARGIN, 10);
        add(label("eLamX\u00b2", Constants.semiBold(40)), LEFT, 0);
        add(label("expandable Laminate eXplorer", Constants.regular(18)), LEFT, 14);

        Logo chair = new Logo("https://tu-dresden.de/ing/maschinenwesen/ilr/lft");
        chair.setText(text("HeaderPanel.chair"));
        style(chair, Constants.semiBold(Constants.FONT_SIZE));
        add(chair, LEFT, 0);
        add(label(text("HeaderPanel.institute"), Constants.regular(Constants.FONT_SIZE)), LEFT, 22);
    }

    private static String text(String key) {
        return NbBundle.getMessage(HeaderPanel.class, key);
    }

    private static JLabel label(String text, Font font) {
        JLabel label = new JLabel(text);
        style(label, font);
        return label;
    }

    private static void style(JLabel label, Font font) {
        label.setFont(font);
        label.setForeground(Color.WHITE);
    }

    private void add(JLabel label, int left, int gapBelow) {
        Box row = Box.createHorizontalBox();
        row.setAlignmentX(LEFT_ALIGNMENT);
        row.add(Box.createHorizontalStrut(left));
        row.add(label);
        add(row);
        add(Box.createVerticalStrut(gapBelow));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Farbflächen dürfen weder das Logo noch die Texte kreuzen
        double left = Math.max(getWidth() - 300, 430);
        g2.translate(left - SHAPE_LEFT * SHAPE_SCALE, getHeight() / 2.0 - 45.92 * SHAPE_SCALE);
        g2.scale(SHAPE_SCALE, SHAPE_SCALE);
        g2.setColor(Constants.DARK_BLUE);
        for (double[] element : SHAPE) {
            Path2D path = new Path2D.Double();
            path.moveTo(element[0], element[1]);
            for (int i = 2; i < element.length; i += 2) {
                path.lineTo(element[i], element[i + 1]);
            }
            path.closePath();
            g2.fill(path);
        }
        g2.dispose();
    }
}
