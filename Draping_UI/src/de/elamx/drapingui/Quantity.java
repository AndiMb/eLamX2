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
import java.awt.Color;
import org.openide.util.NbBundle;

/**
 * Darstellbare Größe mit ihrer Farbskala. Die Skalen ändern vor allem die
 * Helligkeit und stellen Blau gegen Orange, das bleibt auch bei Rot-Grün-Schwäche
 * unterscheidbar.
 */
enum Quantity {

    SHEAR {
        @Override
        double get(DrapedNet net, int cell) {
            return Math.abs(net.getShear(cell));
        }

        /** Hell nach dunkelblau bis zum Sperrwinkel, darüber orange. Hängt nicht vom Ergebnis ab, die Farben springen beim Ziehen also nicht. */
        @Override
        Color getColor(double value, double limit) {
            return value <= limit ? mix(LIGHT_BLUE, DARK_BLUE, value / limit)
                    : mix(ORANGE, BROWN, (value - limit) / Math.max(1.0, 90.0 - limit));
        }
    },
    WARP {
        @Override
        double get(DrapedNet net, int cell) {
            return net.getWarpDeviation(cell);
        }
    },
    WEFT {
        @Override
        double get(DrapedNet net, int cell) {
            return net.getWeftDeviation(cell);
        }
    };

    private static final Color LIGHT_BLUE = new Color(0xE3EEF9);
    private static final Color DARK_BLUE = new Color(0x1D4F91);
    private static final Color ORANGE = new Color(0xF59B2D);
    private static final Color BROWN = new Color(0x7A2E00);
    private static final Color NEUTRAL = new Color(0xF4F2EE);
    private static final Color UNDEFINED = new Color(0xB8BCC0);
    /** Grenzen der Skala für Abweichungen; größere Werte bekommen die Endfarbe */
    private static final double[] LIMITS = {2.0, 5.0, 10.0, 20.0, 45.0};

    abstract double get(DrapedNet net, int cell);

    /**
     * @param limit bei Scherwinkeln der Sperrwinkel, bei Abweichungen das Ende der
     * Skala nach beiden Seiten, siehe {@link #getLimit}
     */
    Color getColor(double value, double limit) {
        return Double.isNaN(value) ? UNDEFINED : value < 0.0 ? mix(NEUTRAL, DARK_BLUE, -value / limit) : mix(NEUTRAL, new Color(0xC4570A), value / limit);
    }

    /** @return Ende der Skala für Abweichungen bis zu diesem Betrag */
    static double getLimit(double maximum) {
        for (double limit : LIMITS) {
            if (maximum <= limit) {
                return limit;
            }
        }
        return LIMITS[LIMITS.length - 1];
    }

    private static Color mix(Color a, Color b, double t) {
        double s = Math.clamp(t, 0.0, 1.0);
        return new Color((int) Math.round(a.getRed() + s * (b.getRed() - a.getRed())),
                (int) Math.round(a.getGreen() + s * (b.getGreen() - a.getGreen())),
                (int) Math.round(a.getBlue() + s * (b.getBlue() - a.getBlue())));
    }

    @Override
    public String toString() {
        return NbBundle.getMessage(Quantity.class, "Quantity." + name());
    }
}
