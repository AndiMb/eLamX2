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

import de.elamx.core.GlobalProperties;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import org.openide.util.NbBundle;

/** Texte und Zahlen in der Sprache der Oberfläche */
final class Texts {

    private Texts() {
    }

    static String get(String key, Object... arguments) {
        return NbBundle.getMessage(Texts.class, key, arguments);
    }

    /** @return Winkel mit Gradzeichen */
    static String angle(double degrees) {
        return degrees(degrees) + "°";
    }

    /** @return Winkel ohne Einheit, für die Tabelle */
    static String degrees(double degrees) {
        // Aus -0,04 soll nicht -0,0 werden
        double value = Math.abs(degrees) < 0.05 ? 0.0 : degrees;
        return GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_ANGLE).format(value);
    }

    static String number(double value, String pattern) {
        return new DecimalFormat(pattern, new DecimalFormatSymbols(GlobalProperties.getDefault().getActualLocale())).format(value);
    }

    /** @return Anteil in Prozent, die Einheit steht im Tabellenkopf */
    static String percent(double share) {
        return number(100.0 * share, "0.0");
    }
}
