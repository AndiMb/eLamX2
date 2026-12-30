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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.swing.JPanel;
import javax.swing.UIManager;
import org.openide.util.Exceptions;

/** Maßstäbliche Skizze in der Mitte eines Fensters. Die Farben kommen vom Erscheinungsbild. */
public abstract class Sketch extends JPanel implements SnapshotService {

    private static final double ARROW = 7.0;

    @Override
    protected final void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            Color background = UIManager.getColor("TextArea.background");
            g2.setColor(background == null ? getBackground() : background);
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setFont(getFont());
            g2.setColor(getForeground());
            draw(g2, getWidth(), getHeight());
        } finally {
            g2.dispose();
        }
    }

    /** Zeichnet in Bildpunkten. */
    protected abstract void draw(Graphics2D g, int width, int height);

    /** @return Farbe zwischen Hintergrund (0) und Schrift (1) */
    protected final Color shade(double part) {
        Color background = UIManager.getColor("TextArea.background");
        Color a = background == null ? getBackground() : background;
        Color b = getForeground();
        return new Color(mix(a.getRed(), b.getRed(), part), mix(a.getGreen(), b.getGreen(), part), mix(a.getBlue(), b.getBlue(), part));
    }

    private static int mix(int a, int b, double part) {
        return (int) Math.round(a + (b - a) * part);
    }

    /** @return TU-Blau, im dunklen Erscheinungsbild aufgehellt */
    protected final Color accent() {
        return getForeground().getRed() > 128 ? new Color(0x6fa8dc) : new Color(0x00305e);
    }

    protected static void fill(Graphics2D g, Shape shape, Color fill, Color outline) {
        g.setColor(fill);
        g.fill(shape);
        g.setColor(outline);
        g.setStroke(new BasicStroke(1.5f));
        g.draw(shape);
    }

    protected static void dashed(Graphics2D g, double x1, double y1, double x2, double y2) {
        g.setStroke(new BasicStroke(1f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{8f, 3f, 2f, 3f}, 0f));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    /** Pfeil mit Spitze am zweiten Punkt */
    protected static void arrow(Graphics2D g, double x1, double y1, double x2, double y2, float width) {
        double length = Math.hypot(x2 - x1, y2 - y1);
        double head = ARROW + 1.5 * width;
        double dx = (x2 - x1) / length;
        double dy = (y2 - y1) / length;
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.draw(new Line2D.Double(x1, y1, x2 - dx * head, y2 - dy * head));
        Path2D path = new Path2D.Double();
        path.moveTo(x2, y2);
        path.lineTo(x2 - dx * head - dy * head * 0.4, y2 - dy * head + dx * head * 0.4);
        path.lineTo(x2 - dx * head + dy * head * 0.4, y2 - dy * head - dx * head * 0.4);
        path.closePath();
        g.fill(path);
    }

    /**
     * Maßlinie mit Text.
     *
     * @param offset Abstand der Maßlinie von den Messpunkten, nach rechts unten positiv
     */
    protected final void dimension(Graphics2D g, double x1, double y1, double x2, double y2, double offset, String text) {
        boolean vertical = Math.abs(x2 - x1) < Math.abs(y2 - y1);
        double ox = vertical ? offset : 0.0;
        double oy = vertical ? 0.0 : offset;
        g.setColor(shade(0.6));
        g.setStroke(new BasicStroke(1f));
        double extra = Math.signum(offset) * 4.0;
        g.draw(new Line2D.Double(x1, y1, x1 + ox + (vertical ? extra : 0.0), y1 + oy + (vertical ? 0.0 : extra)));
        g.draw(new Line2D.Double(x2, y2, x2 + ox + (vertical ? extra : 0.0), y2 + oy + (vertical ? 0.0 : extra)));
        double length = Math.hypot(x2 - x1, y2 - y1);
        if (length > 3.0 * ARROW) {
            double mx = (x1 + x2) / 2.0 + ox;
            double my = (y1 + y2) / 2.0 + oy;
            arrow(g, mx, my, x1 + ox, y1 + oy, 1f);
            arrow(g, mx, my, x2 + ox, y2 + oy, 1f);
        } else {
            g.draw(new Line2D.Double(x1 + ox, y1 + oy, x2 + ox, y2 + oy));
        }
        g.setColor(getForeground());
        FontMetrics metrics = g.getFontMetrics();
        double tx = (x1 + x2) / 2.0 + ox;
        double ty = (y1 + y2) / 2.0 + oy;
        if (vertical) {
            AffineTransform old = g.getTransform();
            g.rotate(-Math.PI / 2.0, tx, ty);
            text(g, text, tx, offset < 0.0 ? ty - 4.0 - metrics.getDescent() : ty + 2.0 + metrics.getAscent());
            g.setTransform(old);
        } else {
            text(g, text, tx, offset < 0.0 ? ty - 4.0 - metrics.getDescent() : ty + 2.0 + metrics.getAscent());
        }
    }

    /** Text, waagerecht mittig */
    protected static void text(Graphics2D g, String text, double x, double baseline) {
        Rectangle2D bounds = g.getFontMetrics().getStringBounds(text, g);
        g.drawString(text, (float) (x - bounds.getWidth() / 2.0), (float) baseline);
    }

    @Override
    public final void saveSnapshot(File file) {
        BufferedImage image = new BufferedImage(Math.max(1, getWidth()), Math.max(1, getHeight()), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        paintComponent(g);
        g.dispose();
        try {
            ImageIO.write(image, "png", file);
        } catch (IOException ex) {
            Exceptions.printStackTrace(ex);
        }
    }
}
