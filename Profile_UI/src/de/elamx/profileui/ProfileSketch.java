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
package de.elamx.profileui;

import de.elamx.clt.calculation.SecondLaminate;
import de.elamx.core.Sketch;
import de.elamx.laminate.Laminat;
import de.elamx.profile.ProfileInput;
import de.elamx.profile.ProfileQuantity;
import de.elamx.profile.ProfileResult;
import de.elamx.profile.ProfileShape;
import de.elamx.profile.ProfileWall;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import java.util.function.Consumer;
import org.openide.util.NbBundle;

/** Querschnitt mit Maßen an den Mittellinien, nach der Rechnung mit Schwerpunkt; die maßgebende Wand ist hervorgehoben. */
final class ProfileSketch extends Sketch implements PropertyChangeListener, Consumer<ProfileResult> {

    private final ProfileModuleData data;
    private final ProfileInput input;
    private ProfileResult result;

    @SuppressWarnings("this-escape")
    ProfileSketch(ProfileModuleData data) {
        this.data = data;
        input = data.getInput();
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
    public void accept(ProfileResult result) {
        this.result = result;
        repaint();
    }

    private double getThickness(boolean flange) {
        Laminat other = flange && input.getFlangeUuid() != null ? SecondLaminate.find(input.getFlangeUuid()) : null;
        return (other == null ? data.getLaminat() : other).getThickness();
    }

    @Override
    protected void draw(Graphics2D g, int width, int height) {
        List<ProfileWall> walls = input.getWalls();
        double minY = Double.POSITIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double h = input.get(ProfileQuantity.WEB_HEIGHT);
        for (ProfileWall wall : walls) {
            minY = Math.min(minY, Math.min(wall.y1(), wall.y2()));
            maxY = Math.max(maxY, Math.max(wall.y1(), wall.y2()));
        }
        double margin = 110.0;
        double scale = Math.min((width - 2.0 * margin) / Math.max(maxY - minY, 0.2 * h), (height - 2.0 * margin) / h);
        if (!(scale > 0.0)) {
            return;
        }
        double x0 = width / 2.0 - (minY + maxY) / 2.0 * scale;
        double y0 = height / 2.0;
        ProfileWall critical = getCritical();
        for (ProfileWall wall : walls) {
            boolean flange = wall.part().isFlange();
            // Dünne Wände bleiben sichtbar
            double t = Math.max(3.0, getThickness(flange) * scale);
            boolean horizontal = wall.z1() == wall.z2();
            double left = x0 + Math.min(wall.y1(), wall.y2()) * scale;
            double top = y0 - Math.max(wall.z1(), wall.z2()) * scale;
            double length = wall.getWidth() * scale;
            Color color = wall.equals(critical) ? accent() : shade(flange ? 0.40 : 0.22);
            fill(g, horizontal ? new Rectangle2D.Double(left, top - t / 2.0, length, t) : new Rectangle2D.Double(left - t / 2.0, top, t, length), color, shade(0.75));
        }
        drawAxes(g, x0, y0);

        double low = y0 + h / 2.0 * scale;
        double high = y0 - h / 2.0 * scale;
        double side = Math.max(4.0, getThickness(true) * scale);
        dimension(g, x0 + maxY * scale, high, x0 + maxY * scale, low, 45.0, "h");
        ProfileShape shape = input.getShape();
        if (shape.isUsed(ProfileQuantity.FLANGE_WIDTH_TOP)) {
            double[] ends = getEnds(walls, true);
            dimension(g, x0 + ends[0] * scale, high - side, x0 + ends[1] * scale, high - side, -28.0, NbBundle.getMessage(ProfileSketch.class, "ProfileSketch.top"));
        }
        if (shape.isUsed(ProfileQuantity.FLANGE_WIDTH_BOTTOM)) {
            double[] ends = getEnds(walls, false);
            dimension(g, x0 + ends[0] * scale, low + side, x0 + ends[1] * scale, low + side, 28.0, NbBundle.getMessage(ProfileSketch.class, "ProfileSketch.bottom"));
        }
        if (result != null) {
            drawCentroid(g, x0 + result.y() * scale, y0 - result.z() * scale);
        }
    }

    /** Enden des oberen oder unteren Flansches; beim Hut der linke Fuß */
    private double[] getEnds(List<ProfileWall> walls, boolean top) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (ProfileWall wall : walls) {
            boolean foot = input.getShape() == ProfileShape.HAT && !top && wall.part() == ProfileWall.Part.BOTTOM_RIGHT;
            if (wall.part().isFlange() && wall.z1() > 0.0 == top && !foot) {
                min = Math.min(min, Math.min(wall.y1(), wall.y2()));
                max = Math.max(max, Math.max(wall.y1(), wall.y2()));
            }
        }
        return new double[]{min, max};
    }

    private ProfileWall getCritical() {
        double min = result == null ? Double.NaN : result.getMinimalReserveFactor();
        if (Double.isNaN(min)) {
            return null;
        }
        return result.walls().stream().filter(wall -> wall.bucklingReserve() == min || wall.strengthReserve() == min).map(ProfileResult.Wall::wall).findFirst().orElse(null);
    }

    private void drawAxes(Graphics2D g, double x0, double y0) {
        g.setColor(accent());
        // Unten links, damit das Achsenkreuz nichts verdeckt
        double x = 30.0;
        double y = getHeight() - 30.0;
        arrow(g, x, y, x + 38.0, y, 1.5f);
        arrow(g, x, y, x, y - 38.0, 1.5f);
        text(g, "y", x + 48.0, y + 4.0);
        text(g, "z", x, y - 44.0);
        g.setColor(shade(0.45));
        dashed(g, x0, y0 - 8.0, x0, y0 + 8.0);
        dashed(g, x0 - 8.0, y0, x0 + 8.0, y0);
    }

    private void drawCentroid(Graphics2D g, double x, double y) {
        g.setColor(accent());
        g.setStroke(new BasicStroke(1.8f));
        g.draw(new Ellipse2D.Double(x - 5.0, y - 5.0, 10.0, 10.0));
        g.draw(new Line2D.Double(x - 9.0, y, x + 9.0, y));
        g.draw(new Line2D.Double(x, y - 9.0, x, y + 9.0));
        g.drawString("S", (float) (x + 9.0), (float) (y - 7.0));
    }
}
