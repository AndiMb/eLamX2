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
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import org.openide.util.Exceptions;

/** Schriften und Farben der Startseite nach dem Corporate Design der TU Dresden. */
public final class Constants {

    public static final int START_PAGE_MIN_WIDTH = 700;
    public static final int FONT_SIZE = 13;

    public static final Color BLUE = new Color(0x00008C);
    public static final Color DARK_BLUE = new Color(0x00005A);
    public static final Color GRAY_20 = new Color(0xD0D5DC);
    public static final Color GRAY_10 = new Color(0xE7E9ED);

    private static final Font REGULAR = load("NotoSans-Regular.ttf", Font.PLAIN);
    private static final Font SEMI_BOLD = load("NotoSans-SemiBold.ttf", Font.BOLD);

    private Constants() {
    }

    public static Font regular(int size) {
        return REGULAR.deriveFont((float) size);
    }

    public static Font semiBold(int size) {
        return SEMI_BOLD.deriveFont((float) size);
    }

    /** Die Hausschrift liegt bei, weil sie auf den wenigsten Rechnern installiert ist. */
    private static Font load(String name, int fallbackStyle) {
        try (InputStream in = Constants.class.getResourceAsStream("resources/" + name)) {
            Font font = Font.createFont(Font.TRUETYPE_FONT, in);
            // Html-Texte finden die Schrift nur über ihren Namen
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(font);
            return font;
        } catch (IOException | FontFormatException ex) {
            Exceptions.printStackTrace(ex);
            return new Font(Font.SANS_SERIF, fallbackStyle, FONT_SIZE);
        }
    }
}
