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
package de.elamx.jointsui;

import de.elamx.core.GlobalProperties;
import de.elamx.core.Sketch;
import de.elamx.joints.BoltQuantity;
import de.elamx.joints.BoltedJointInput;
import de.elamx.joints.BoltedJointResult;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.NumberFormat;
import java.util.function.Consumer;
import org.openide.util.NbBundle;

/** Draufsicht auf einen Streifen der Breite w mit allen Bolzen, darunter der Schnitt durch beide Teile. */
final class BoltedSketch extends Sketch implements PropertyChangeListener, Consumer<BoltedJointResult> {

    private final BoltedJointInput input;
    private BoltedJointResult result;

    @SuppressWarnings("this-escape")
    BoltedSketch(BoltedJointInput input) {
        this.input = input;
        input.addPropertyChangeListener(this);
        setName("sketch");
    }

    void cleanup() {
        input.removePropertyChangeListener(this);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        repaint();
    }

    @Override
    public void accept(BoltedJointResult result) {
        this.result = result;
        repaint();
    }

    private static String text(String key) {
        return NbBundle.getMessage(BoltedSketch.class, "BoltedSketch." + key);
    }

    @Override
    protected void draw(Graphics2D g, int width, int height) {
        double d = input.get(BoltQuantity.DIAMETER);
        double w = input.get(BoltQuantity.PITCH_WIDTH);
        double e = input.get(BoltQuantity.EDGE_DISTANCE);
        double s = input.get(BoltQuantity.PITCH_LENGTH);
        int n = input.getBolts();
        FontMetrics metrics = g.getFontMetrics();
        int line = metrics.getHeight();
        double top = 3.5 * line + 24.0;
        double section = 7.0 * line;
        // Links ein Stück des belasteten Laminats, rechts ein Stück des anderen Teils
        double overlap = 2.0 * e + (n - 1) * s;
        double tail = Math.max(w, 0.35 * overlap);
        double total = overlap + 2.0 * tail;
        double gap = 26.0;
        double scale = Math.min((width - 190.0) / total, (height - top - section - 4.0 * line) / w);
        if (!(scale > 0.0)) {
            return;
        }
        // Rechts steht zwischen Teil und Lastpfeil noch das Maß w
        double left = (width - gap - total * scale) / 2.0;
        double y0 = Math.max(top, (height - section - 2.0 * line - w * scale) / 2.0);
        double x1 = left + tail * scale;
        double x2 = x1 + overlap * scale;
        double right = left + total * scale;
        double y1 = y0 + w * scale;
        boolean tension = !(input.get(BoltQuantity.LOAD) < 0.0);
        Color outline = shade(0.75);

        // Das andere Teil liegt unter diesem Laminat
        fill(g, broken(x1, y0, right, y1, false), shade(0.10), shade(0.45));
        fill(g, broken(left, y0, x2, y1, true), shade(0.22), outline);
        double middle = (y0 + y1) / 2.0;
        g.setColor(shade(0.45));
        dashed(g, left - 8.0, middle, right + 8.0, middle);
        NumberFormat force = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_FORCE);
        for (int i = 0; i < n; i++) {
            double x = x1 + (e + i * s) * scale;
            double r = d * scale / 2.0;
            boolean critical = result != null && result.criticalCheck() != null && i == result.criticalBolt();
            fill(g, new Ellipse2D.Double(x - r, middle - r, 2.0 * r, 2.0 * r), critical ? accent() : shade(0.5), outline);
            g.setColor(getForeground());
            String number = Integer.toString(i + 1);
            text(g, number, x, middle - r - 5.0);
            if (result != null && n * metrics.stringWidth(force.format(result.loads()[i])) < 0.9 * overlap * scale) {
                text(g, force.format(result.loads()[i]) + " N", x, middle + r + metrics.getAscent() + 4.0);
            }
        }
        // Lastpfeile an beiden Enden
        g.setColor(accent());
        double arrow = 45.0;
        if (tension) {
            arrow(g, left - 12.0, middle, left - 12.0 - arrow, middle, 2.5f);
            arrow(g, right + 12.0 + gap, middle, right + 12.0 + gap + arrow, middle, 2.5f);
        } else {
            arrow(g, left - 12.0 - arrow, middle, left - 12.0, middle, 2.5f);
            arrow(g, right + 12.0 + gap + arrow, middle, right + 12.0 + gap, middle, 2.5f);
        }
        text(g, "P", left - 12.0 - arrow / 2.0, middle - 8.0);
        text(g, "P", right + 12.0 + gap + arrow / 2.0, middle - 8.0);

        double last = x1 + (e + (n - 1) * s) * scale;
        dimension(g, last, y0, x2, y0, -16.0, "e");
        if (n > 1) {
            dimension(g, last - s * scale, y0, last, y0, -16.0, "s");
        }
        dimension(g, right, y0, right, y1, 14.0, "w");
        g.setColor(getForeground());
        g.drawString("d", (float) (last + d * scale / 2.0 + 3.0), (float) (middle - d * scale / 2.0 - 1.0));

        drawSection(g, left, x1, x2, right, y1 + 2.0 * line, line, n, x1 + e * scale, s * scale, Math.max(3.0, d * scale));
    }

    /** Rechteck mit einer Bruchkante links oder rechts */
    private static Path2D broken(double x1, double y1, double x2, double y2, boolean left) {
        Path2D path = new Path2D.Double();
        double x = left ? x1 : x2;
        double other = left ? x2 : x1;
        double h = y2 - y1;
        path.moveTo(other, y1);
        path.lineTo(x, y1);
        path.curveTo(x + 6.0, y1 + h / 3.0, x - 6.0, y1 + 2.0 * h / 3.0, x, y2);
        path.lineTo(other, y2);
        path.closePath();
        return path;
    }

    private void drawSection(Graphics2D g, double left, double x1, double x2, double right, double top, int line, int n, double first, double pitch, double d) {
        double t = line * 0.8;
        boolean twice = input.getShearPlanes() == 2;
        Color outline = shade(0.75);
        double y = top + (twice ? t : 0.0);
        if (twice) {
            fill(g, new Rectangle2D.Double(x1, y - t, right - x1, t), shade(0.10), shade(0.45));
        }
        fill(g, new Rectangle2D.Double(left, y, x2 - left, t), shade(0.22), outline);
        fill(g, new Rectangle2D.Double(x1, y + t, right - x1, t), shade(0.10), shade(0.45));
        double low = y + 2.0 * t;
        for (int i = 0; i < n; i++) {
            double x = first + i * pitch;
            fill(g, new Rectangle2D.Double(x - d / 2.0, top - 3.0, d, low - top + 6.0), shade(0.5), outline);
        }
        g.setColor(getForeground());
        float baseline = (float) (low + line + 4.0);
        g.drawString(text("part1"), (float) left, baseline);
        String second = text(twice ? "part2.double" : "part2");
        g.drawString(second, (float) (right - g.getFontMetrics().stringWidth(second)), baseline);
    }
}
