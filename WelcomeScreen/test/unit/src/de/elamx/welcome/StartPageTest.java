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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.awt.Font;
import java.util.Locale;
import java.util.ResourceBundle;
import org.junit.Test;

public class StartPageTest {

    @Test
    public void logoExistsInBothLanguages() {
        String english = logo(Locale.ROOT);
        String german = logo(Locale.GERMAN);
        assertTrue(!english.equals(german));
        for (String logo : new String[]{english, german}) {
            assertNotNull(logo, getClass().getClassLoader().getResource(logo));
        }
    }

    @Test
    public void hintsLinkToWikiAndWebVersionInBothLanguages() {
        for (Locale locale : new Locale[]{Locale.ROOT, Locale.GERMAN}) {
            String hints = text(locale, "HintsPanel.hintsPane.text");
            assertTrue(hints, hints.contains("\"https://github.com/AndiMb/eLamX2/wiki/"));
            assertTrue(hints, hints.contains("\"https://andimb.github.io/eLamX/\""));
        }
    }

    private static String logo(Locale locale) {
        return text(locale, "HeaderPanel.logo");
    }

    private static String text(Locale locale, String key) {
        return ResourceBundle.getBundle("de.elamx.welcome.Bundle", locale,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES)).getString(key);
    }

    /** Fehlt die beigelegte Schrift, nimmt das Programm stillschweigend eine andere. */
    @Test
    public void bundledFontIsUsed() {
        for (Font font : new Font[]{Constants.regular(13), Constants.semiBold(13)}) {
            assertTrue(font.getFontName(), font.getFontName().startsWith("Noto Sans"));
            assertEquals(-1, font.canDisplayUpTo("eLamX\u00b2 \u00c4\u00d6\u00dc\u00e4\u00f6\u00fc\u00df \u2013 \u201eText\u201c"));
        }
    }
}
