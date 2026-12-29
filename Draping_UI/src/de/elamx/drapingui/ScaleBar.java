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
package de.elamx.drapingui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.UIManager;

/** Waagerechte Farbskala mit Beschriftung, gemeinsam für alle Ansichten */
final class ScaleBar extends JComponent {

    private static final int BAR = 12;

    private Quantity quantity = Quantity.SHEAR;
    private double limit = 1.0;
    private double end = 1.0;

    ScaleBar() {
        setBorder(BorderFactory.createEmptyBorder(4, 12, 4, 12));
    }

    /**
     * @param limit wie in {@link Quantity#getColor}
     * @param maximum größter dargestellter Betrag
     */
    void setScale(Quantity quantity, double limit, double maximum) {
        this.quantity = quantity;
        this.limit = limit;
        // Bis zum nächsten vollen Zehner, mindestens etwas über den Sperrwinkel
        this.end = quantity == Quantity.SHEAR ? Math.min(90.0, 10.0 * Math.ceil(Math.max(maximum, limit + 5.0) / 10.0)) : limit;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics m = getFontMetrics(UIManager.getFont("Label.font"));
        return new Dimension(400, 2 * m.getHeight() + BAR + 14);
    }

    @Override
    public Dimension getMinimumSize() {
        return new Dimension(100, getPreferredSize().height);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(UIManager.getFont("Label.font"));
        FontMetrics m = g.getFontMetrics();
        Color text = UIManager.getColor("Label.foreground");
        int left = getInsets().left, width = getWidth() - left - getInsets().right;
        int top = getInsets().top + m.getHeight() + 2;
        g.setColor(text);
        g.drawString(quantity.toString(), left, getInsets().top + m.getAscent());
        double start = quantity == Quantity.SHEAR ? 0.0 : -end;
        for (int x = 0; x < width; x++) {
            g.setColor(quantity.getColor(start + (end - start) * (x + 0.5) / width, limit));
            g.fillRect(left + x, top, 1, BAR);
        }
        g.setColor(text);
        g.drawRect(left, top, width, BAR);
        double[] marks = quantity == Quantity.SHEAR ? new double[]{0.0, limit / 2.0, limit, end} : new double[]{-end, -end / 2.0, 0.0, end / 2.0, end};
        int free = Integer.MIN_VALUE;
        for (int k = 0; k < marks.length; k++) {
            String s = Texts.angle(marks[k]);
            if (quantity == Quantity.SHEAR && k == 2) {
                s = Texts.get("ScaleBar.locking", s);
            } else if (quantity != Quantity.SHEAR && (k == 0 || k == marks.length - 1)) {
                s = (k == 0 ? "≤ " : "≥ ") + s;
            }
            int x = left + (int) Math.round(width * (marks[k] - start) / (end - start));
            g.drawLine(x, top + BAR, x, top + BAR + 3);
            int w = m.stringWidth(s);
            int at = Math.clamp(x - w / 2, left, left + Math.max(0, width - w));
            // Die letzte Zahl entfällt, wenn sie den Sperrwinkel überdeckte
            if (at > free) {
                g.drawString(s, at, top + BAR + 4 + m.getAscent());
                free = at + w + 6;
            }
        }
        g.dispose();
    }
}
