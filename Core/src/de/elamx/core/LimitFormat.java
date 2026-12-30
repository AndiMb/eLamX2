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
package de.elamx.core;

import java.text.DecimalFormat;
import java.text.ParsePosition;

/**
 * Zeigt Zahlen, an denen ein Nachweis hängt, immer auf ihrer Seite der Grenze:
 * Ein Reservefaktor von 0,9996 erscheint nicht als „1,0“.
 */
public final class LimitFormat {

    /** So viele Nachkommastellen unterscheiden jede double-Zahl von der Grenze. */
    private static final int MAX_DIGITS = 20;

    private LimitFormat() {
    }

    /**
     * Schreibt den Wert im angegebenen Format. Steht die gerundete Zahl auf der
     * Grenze oder jenseits davon, der Wert aber nicht, kommen so viele
     * Nachkommastellen dazu, bis sie auf der richtigen Seite steht.
     */
    public static String format(DecimalFormat format, double value, double limit) {
        String text = format.format(value);
        if (Double.isNaN(value) || Double.isInfinite(value) || isOnItsSide(format, text, value, limit)) {
            return text;
        }
        // Eine neue Instanz: Das übergebene Format gehört allen
        DecimalFormat finer = new DecimalFormat(format.toPattern(), format.getDecimalFormatSymbols());
        finer.setRoundingMode(format.getRoundingMode());
        for (int digits = format.getMaximumFractionDigits() + 1; digits <= MAX_DIGITS; digits++) {
            finer.setMaximumFractionDigits(digits);
            String longer = finer.format(value);
            if (isOnItsSide(finer, longer, value, limit)) {
                return longer;
            }
        }
        return text;
    }

    private static boolean isOnItsSide(DecimalFormat format, String text, double value, double limit) {
        Number shown = format.parse(text, new ParsePosition(0));
        return shown == null || Double.compare(shown.doubleValue(), limit) == Double.compare(value, limit);
    }

    /**
     * Für die Textausgabe mit fünf Nachkommastellen ({@code %12.5E}), die Skripte
     * lesen: Breite und Stellenzahl bleiben, aber ein Wert knapp unter 1 wird zu
     * 9.99999E-01 statt zu 1.00000E+00.
     */
    public static double forText(double reserveFactor) {
        return reserveFactor < 1.0 ? Math.min(reserveFactor, 0.999999) : reserveFactor;
    }
}
