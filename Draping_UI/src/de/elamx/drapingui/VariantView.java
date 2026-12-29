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

import de.elamx.draping.Body;
import de.elamx.draping.DrapedNet;
import de.elamx.draping.DrapingInput;
import de.elamx.draping.Fabric;
import de.elamx.draping.Surface;
import de.view3d.View3D;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.util.function.IntConsumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.SwingConstants;

/** Darstellung einer Variante: Körper mit Netz, darunter der Zuschnitt und die Winkel an der gewählten Stelle */
final class VariantView extends JPanel {

    private final String letter;
    private final JLabel title = new JLabel();
    private final View3D view3D = new View3D();
    private final PatternView pattern;
    private final JLabel spotLabel = new JLabel(" ");
    private Body body;
    private DrapedNet net;
    private NetShape shape;
    private int spot = -1;

    /**
     * @param letter A oder B
     * @param onSpot Klick auf eine Masche des Zuschnitts
     * @param onStart Doppelklick darauf
     */
    VariantView(String letter, IntConsumer onSpot, IntConsumer onStart) {
        super(new BorderLayout());
        this.letter = letter;
        pattern = new PatternView(onSpot, onStart);
        pattern.setName("pattern" + letter);
        pattern.setToolTipText(Texts.get("PatternView.tip"));
        title.setFont(title.getFont().deriveFont(Font.BOLD));
        title.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
        spotLabel.setName("spot" + letter);
        spotLabel.setToolTipText(Texts.get("VariantView.spot.tip"));
        spotLabel.setBorder(BorderFactory.createEmptyBorder(3, 8, 5, 8));
        spotLabel.setHorizontalAlignment(SwingConstants.CENTER);
        JPanel lower = new JPanel(new BorderLayout());
        lower.add(pattern, BorderLayout.CENTER);
        lower.add(spotLabel, BorderLayout.SOUTH);
        JSplitPane split = new JSplitPane(JSplitPane.VERTICAL_SPLIT, view3D, lower);
        split.setResizeWeight(0.62);
        split.setBorder(BorderFactory.createEmptyBorder());
        add(title, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);
        // Beide Ansichten sollen sich den Platz gleichmäßig teilen
        view3D.setPreferredSize(new Dimension(320, 320));
        view3D.setMinimumSize(new Dimension(120, 120));
    }

    /** @return Maßstab der Ansicht. Er hängt nur vom Körper ab, damit ein größerer Radius auch größer erscheint. */
    static double getScale(Body body) {
        return 2.0 / body.create(body.getInitialValues()).getSize();
    }

    /** Übernimmt ein neues Netz; gezeichnet wird mit {@link #draw}. */
    void setNet(Body body, DrapedNet net, NetShape shape) {
        this.net = net;
        this.shape = shape;
        if (this.body != body) {
            this.body = body;
            // Neuer Körper: ganz ins Bild. Die Blickrichtung bleibt, beim Ziehen an den Schiebern auch Ausschnitt und Vergrößerung.
            view3D.setShape3D(shape.getShapes(Quantity.SHEAR, 1.0, -1), 1.0);
            view3D.fitView();
        }
        double[] p = getPatternSize();
        title.setText(Texts.get("VariantView.title", letter, Variant.getName(body), Texts.number(p[0], "0"), Texts.number(p[1], "0")));
    }

    DrapedNet getNet() {
        return net;
    }

    void draw(Quantity quantity, double limit, double[] spotCoordinates) {
        spot = findSpot(spotCoordinates);
        view3D.setShape3D(shape.getShapes(quantity, limit, spot), 1.0);
        pattern.show(net, quantity, limit, spot);
        spotLabel.setText(getSpotText());
    }

    /** @return Ausdehnung des Zuschnitts in Kettrichtung und quer dazu in mm */
    private double[] getPatternSize() {
        double xmin = 0.0, xmax = 0.0, ymin = 0.0, ymax = 0.0;
        for (int c = 0; c < net.getCellCount(); c++) {
            double[] o = net.getOutline(c);
            for (int k = 0; k < o.length; k += 2) {
                double[] p = net.getPatternPoint(c, o[k], o[k + 1]);
                xmin = Math.min(xmin, p[0]);
                xmax = Math.max(xmax, p[0]);
                ymin = Math.min(ymin, p[1]);
                ymax = Math.max(ymax, p[1]);
            }
        }
        return new double[]{xmax - xmin, ymax - ymin};
    }

    /** @return Masche an der Stelle mit diesen Koordinaten des Körpers oder -1, wenn dort kein Netz liegt */
    private int findSpot(double[] coordinates) {
        double[] p = net.getInput().surface().getPoint(coordinates[0], coordinates[1]);
        int best = -1;
        double nearest = Math.pow(net.getInput().spacing(), 2);
        for (int c = 0; c < net.getCellCount(); c++) {
            double[] q = net.getPoint(c, 0.5, 0.5);
            double d = (q[0] - p[0]) * (q[0] - p[0]) + (q[1] - p[1]) * (q[1] - p[1]) + (q[2] - p[2]) * (q[2] - p[2]);
            if (d < nearest) {
                nearest = d;
                best = c;
            }
        }
        return best;
    }

    /** @return Koordinaten der Masche auf dem Körper */
    double[] getCoordinates(int cell) {
        Surface surface = net.getInput().surface();
        return surface.getCoordinates(net.getPoint(cell, 0.5, 0.5));
    }

    private String getSpotText() {
        if (spot < 0) {
            return Texts.get("VariantView.nospot");
        }
        DrapingInput input = net.getInput();
        String color = String.format("%06x", NetShape.SPOT.getRGB() & 0xFFFFFF);
        double warp = input.warpAngle();
        if (input.fabric() == Fabric.UNIDIRECTIONAL) {
            return Texts.get("VariantView.spot.ud", color, Texts.angle(warp), Texts.angle(warp + net.getWarpDeviation(spot)), Texts.angle(Math.abs(net.getShear(spot))));
        }
        // Der gewünschte Winkel liegt in (-90°, 90°], der tatsächliche schließt daran an: 90° wird zu 92°, nicht zu -88°
        double weft = DrapedNet.wrap(warp + input.weaveAngle());
        return Texts.get("VariantView.spot", color, Texts.angle(warp), Texts.angle(weft),
                Texts.angle(warp + net.getWarpDeviation(spot)), Texts.angle(weft + net.getWeftDeviation(spot)),
                Texts.angle(Math.abs(net.getShear(spot))), Texts.number(net.getThicknessFactor(spot), "0.00"));
    }
}
