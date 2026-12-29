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
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class ThemeColorsTest {

    /** Schrift und Fenster von FlatLaf Dark in NetBeans. */
    private static final Color DARK_TEXT = new Color(0xcccccc);
    private static final Color DARK_PANEL = new Color(0x3c3f41);

    /** Alle Untergründe, die eLamX im hellen Design unter Schrift legt. */
    private static final Color[] BACKGROUNDS = {
        new Color(255, 255, 255), new Color(240, 240, 240),
        new Color(255, 170, 170), new Color(240, 155, 155),
        new Color(255, 160, 0), new Color(240, 145, 0),
        new Color(255, 100, 100), new Color(240, 85, 85),
        new Color(170, 255, 170), new Color(150, 255, 150), new Color(170, 170, 255),
        new Color(255, 255, 120), new Color(255, 200, 200), new Color(200, 255, 200),
        new Color(200, 200, 255), new Color(255, 255, 220)
    };

    private Object oldTheme;
    private Object oldPanel;

    @Before
    public void setUp() {
        oldTheme = UIManager.get("nb.dark.theme");
        oldPanel = UIManager.get("Panel.background");
        UIManager.put("Panel.background", DARK_PANEL);
    }

    @After
    public void tearDown() {
        UIManager.put("nb.dark.theme", oldTheme);
        UIManager.put("Panel.background", oldPanel);
    }

    @Test
    public void lightThemeKeepsColors() {
        UIManager.put("nb.dark.theme", null);
        for (Color c : BACKGROUNDS) {
            assertEquals(c, ThemeColors.background(c));
            assertEquals(c, ThemeColors.foreground(c));
        }
    }

    @Test
    public void textStaysReadableOnDarkBackgrounds() {
        UIManager.put("nb.dark.theme", true);
        for (Color c : BACKGROUNDS) {
            double contrast = ThemeColors.contrast(DARK_TEXT, ThemeColors.background(c));
            assertTrue(c + ": " + contrast, contrast >= ThemeColors.MIN_CONTRAST);
        }
    }

    @Test
    public void rowsAndMarkingsStayDistinguishable() {
        UIManager.put("nb.dark.theme", true);
        for (int i = 0; i < BACKGROUNDS.length; i++) {
            for (int j = i + 1; j < BACKGROUNDS.length; j++) {
                // Die Streifen einer kräftigen Farbe dürfen zusammenfallen
                boolean stripes = j == i + 1 && i % 2 == 0 && i >= 2 && i <= 6;
                if (!stripes) {
                    assertNotEquals(BACKGROUNDS[i] + " / " + BACKGROUNDS[j],
                            ThemeColors.background(BACKGROUNDS[i]), ThemeColors.background(BACKGROUNDS[j]));
                }
            }
        }
    }

    @Test
    public void darkTextBecomesReadable() {
        UIManager.put("nb.dark.theme", true);
        for (Color c : new Color[]{Color.BLACK, new Color(0x1D2153), new Color(0x454545), new Color(0xCA6900)}) {
            assertTrue(c.toString(), ThemeColors.contrast(ThemeColors.foreground(c), DARK_PANEL) >= ThemeColors.MIN_CONTRAST);
        }
        assertEquals(Color.WHITE, ThemeColors.foreground(Color.WHITE));
    }

    @Test
    public void alphaIsKept() {
        UIManager.put("nb.dark.theme", true);
        assertEquals(100, ThemeColors.background(new Color(255, 170, 170, 100)).getAlpha());
    }
}
