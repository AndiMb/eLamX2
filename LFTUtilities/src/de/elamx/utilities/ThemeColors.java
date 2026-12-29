/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.utilities;

import java.awt.Color;
import javax.swing.UIManager;

/**
 * Passt die für das helle Design gewählten Farben an das dunkle Design an. Im
 * hellen Design kommen alle Farben unverändert zurück.
 */
public final class ThemeColors {

    /** Mindestkontrast zwischen Schrift und Untergrund nach WCAG 2 (AA). */
    static final double MIN_CONTRAST = 4.5;

    private static final double DARK_WHITE = 0.045;
    private static final double DARK_STRONG = 0.095;

    private ThemeColors() {
    }

    public static boolean isDark() {
        return UIManager.getBoolean("nb.dark.theme");
    }

    /**
     * Untergrund, auf dem die normale Schriftfarbe steht. Im dunklen Design
     * bleibt der Farbton erhalten; je kräftiger die helle Farbe ist, desto mehr
     * hebt sich die dunkle vom Untergrund ab.
     *
     * @param light Farbe im hellen Design
     * @return Farbe im aktuellen Design
     */
    public static Color background(Color light) {
        if (!isDark()) {
            return light;
        }
        float[] hsb = Color.RGBtoHSB(light.getRed(), light.getGreen(), light.getBlue(), null);
        int max = Math.max(light.getRed(), Math.max(light.getGreen(), light.getBlue()));
        int min = Math.min(light.getRed(), Math.min(light.getGreen(), light.getBlue()));
        double lightness = (max + min) / 510.0;
        double strength = Math.min(1.0, 6.0 * (1.0 - lightness));
        float saturation = hsb[1] == 0.0f ? 0.0f : Math.min(1.0f, hsb[1] + 0.35f);
        return withLuminance(hsb[0], saturation, DARK_WHITE + strength * (DARK_STRONG - DARK_WHITE), light.getAlpha());
    }

    /**
     * Schrift- oder Linienfarbe auf dem Untergrund des Fensters. Im dunklen
     * Design wird sie so weit aufgehellt, dass sie lesbar bleibt.
     *
     * @param light Farbe im hellen Design
     * @return Farbe im aktuellen Design
     */
    public static Color foreground(Color light) {
        if (!isDark()) {
            return light;
        }
        Color background = UIManager.getColor("Panel.background");
        Color color = light;
        for (int i = 0; i < 100 && contrast(color, background) < MIN_CONTRAST; i++) {
            color = new Color(lighten(color.getRed()), lighten(color.getGreen()), lighten(color.getBlue()), light.getAlpha());
        }
        return color;
    }

    static double contrast(Color a, Color b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static int lighten(int channel) {
        return Math.min(255, channel + Math.max(1, (255 - channel) / 16));
    }

    /** Hellste Farbe mit diesem Farbton, deren Leuchtdichte den Wert nicht übersteigt. */
    private static Color withLuminance(float hue, float saturation, double target, int alpha) {
        int rgb = 0;
        for (int i = 1; i <= 255; i++) {
            int next = Color.HSBtoRGB(hue, saturation, i / 255.0f);
            if (luminance(new Color(next)) > target) {
                break;
            }
            rgb = next;
        }
        return new Color((rgb & 0xffffff) | (alpha << 24), true);
    }

    private static double luminance(Color c) {
        return 0.2126 * linear(c.getRed()) + 0.7152 * linear(c.getGreen()) + 0.0722 * linear(c.getBlue());
    }

    private static double linear(int channel) {
        double v = channel / 255.0;
        return v <= 0.04045 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4);
    }
}
