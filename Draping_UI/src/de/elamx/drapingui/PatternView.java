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

import de.elamx.draping.DrapedNet;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.SwingUtilities;

/**
 * Zuschnitt: das Netz in die Ebene gelegt, um den Kettwinkel gedreht, sodass die
 * Bezugsrichtung waagerecht liegt. Ein Klick wählt eine Stelle, ein Doppelklick
 * macht sie zum Startpunkt.
 */
final class PatternView extends JComponent {

    private static final int BORDER = 10;

    private DrapedNet net;
    private Quantity quantity = Quantity.SHEAR;
    private double limit = 1.0;
    private int spot = -1;
    /** Maschen ohne Markierung; gilt für {@link #imageSize} */
    private BufferedImage image;
    private Dimension imageSize;
    private double imageScale;
    /** Abbildung der Ebene auf Bildpunkte: x' = cx + s (x cos - y sin) ... */
    private double scale;
    private double cx;
    private double cy;
    private double cos;
    private double sin;

    PatternView(IntConsumer onSpot, IntConsumer onStart) {
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                select(e, e.getClickCount() == 2 ? onStart : onSpot);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                select(e, onSpot);
            }

            private void select(MouseEvent e, IntConsumer action) {
                int cell = SwingUtilities.isLeftMouseButton(e) ? cellAt(e.getX(), e.getY()) : -1;
                if (cell >= 0) {
                    action.accept(cell);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        setPreferredSize(new Dimension(300, 200));
        setMinimumSize(new Dimension(80, 60));
    }

    void show(DrapedNet net, Quantity quantity, double limit, int spot) {
        this.net = net;
        this.quantity = quantity;
        this.limit = limit;
        this.spot = spot;
        image = null;
        repaint();
    }

    void setSpot(int spot) {
        this.spot = spot;
        repaint();
    }

    int cellAt(int x, int y) {
        if (net == null || scale == 0.0) {
            return -1;
        }
        double px = (x - cx) / scale, py = (cy - y) / scale;
        return net.findCell(cos * px + sin * py, cos * py - sin * px);
    }

    /** Passt den Zuschnitt in die Fläche ein. */
    private void fit() {
        double angle = Math.toRadians(net.getInput().warpAngle());
        cos = Math.cos(angle);
        sin = Math.sin(angle);
        double xmin = 0.0, xmax = 0.0, ymin = 0.0, ymax = 0.0;
        for (int c = 0; c < net.getCellCount(); c++) {
            double[] p = net.getPatternPoint(c, 0.5, 0.5);
            double x = cos * p[0] - sin * p[1], y = sin * p[0] + cos * p[1];
            xmin = Math.min(xmin, x);
            xmax = Math.max(xmax, x);
            ymin = Math.min(ymin, y);
            ymax = Math.max(ymax, y);
        }
        double h = net.getInput().spacing();
        scale = Math.max(1.0e-6, Math.min((getWidth() - 2 * BORDER) / (xmax - xmin + h), (getHeight() - 2 * BORDER) / (ymax - ymin + h)));
        cx = getWidth() / 2.0 - scale * (xmin + xmax) / 2.0;
        cy = getHeight() / 2.0 + scale * (ymin + ymax) / 2.0;
    }

    private double[] toScreen(double[] p) {
        return new double[]{cx + scale * (cos * p[0] - sin * p[1]), cy - scale * (sin * p[0] + cos * p[1])};
    }

    private void paintNet(Graphics2D g) {
        Path2D.Double path = new Path2D.Double();
        for (int c = 0; c < net.getCellCount(); c++) {
            double[] o = net.getOutline(c);
            path.reset();
            for (int k = 0; k < o.length; k += 2) {
                double[] p = toScreen(net.getPatternPoint(c, o[k], o[k + 1]));
                if (k == 0) {
                    path.moveTo(p[0], p[1]);
                } else {
                    path.lineTo(p[0], p[1]);
                }
            }
            path.closePath();
            g.setColor(quantity.getColor(quantity.get(net, c), limit));
            g.fill(path);
        }
    }

    /** Hinterlegt das Bild mit seinem verschobenen Schattenriss: Helle Maschen verschwänden sonst im hellen Hintergrund. */
    private static BufferedImage outline(BufferedImage image, int width) {
        BufferedImage shadow = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = shadow.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.setComposite(AlphaComposite.SrcIn);
        g.setColor(Color.GRAY);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.dispose();
        BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
        g = result.createGraphics();
        g.drawImage(shadow, -width, 0, null);
        g.drawImage(shadow, width, 0, null);
        g.drawImage(shadow, 0, -width, null);
        g.drawImage(shadow, 0, width, null);
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return result;
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Graphics2D g = (Graphics2D) graphics.create();
        if (net == null || net.getCellCount() == 0) {
            g.dispose();
            return;
        }
        // Eigenes Bild in der Auflösung des Bildschirms: Das Markieren zeichnet nicht alle Maschen neu
        double device = Math.max(1.0, g.getTransform().getScaleX());
        if (image == null || !getSize().equals(imageSize) || imageScale != device) {
            imageSize = getSize();
            imageScale = device;
            fit();
            image = new BufferedImage(Math.max(1, (int) Math.ceil(getWidth() * device)), Math.max(1, (int) Math.ceil(getHeight() * device)), BufferedImage.TYPE_INT_ARGB);
            Graphics2D i = image.createGraphics();
            i.scale(device, device);
            paintNet(i);
            i.dispose();
            image = outline(image, (int) Math.round(device));
        }
        g.drawImage(image, 0, 0, getWidth(), getHeight(), null);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Startpunkt mit kurzen Stücken von Kette (durchgezogen) und Schuss (gestrichelt)
        double[] start = toScreen(new double[]{0.0, 0.0});
        double length = 26.0 / scale;
        double weave = Math.toRadians(net.getInput().weaveAngle());
        double[] warp = toScreen(new double[]{length, 0.0});
        double[] weft = toScreen(new double[]{length * Math.cos(weave), length * Math.sin(weave)});
        halo(g, new Line2D.Double(start[0], start[1], warp[0], warp[1]), null);
        halo(g, new Line2D.Double(start[0], start[1], weft[0], weft[1]), new float[]{4.0f, 4.0f});
        dot(g, start, 4.0, Color.BLACK);
        if (spot >= 0) {
            dot(g, toScreen(net.getPatternPoint(spot, 0.5, 0.5)), 5.0, NetShape.SPOT);
        }
        g.dispose();
    }

    private static void halo(Graphics2D g, Line2D line, float[] dash) {
        g.setStroke(new BasicStroke(4.0f));
        g.setColor(Color.WHITE);
        g.draw(line);
        g.setStroke(new BasicStroke(2.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10.0f, dash, 0.0f));
        g.setColor(Color.BLACK);
        g.draw(line);
    }

    private static void dot(Graphics2D g, double[] p, double r, Color color) {
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(p[0] - r - 1.5, p[1] - r - 1.5, 2.0 * r + 3.0, 2.0 * r + 3.0));
        g.setColor(color);
        g.fill(new Ellipse2D.Double(p[0] - r, p[1] - r, 2.0 * r, 2.0 * r));
    }
}
