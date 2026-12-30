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

import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.prefs.Preferences;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import org.openide.modules.ModuleInstall;
import org.openide.util.NbPreferences;
import org.openide.windows.WindowManager;

public class Installer extends ModuleInstall {

    private static final String LIGHT_LAF = "com.formdev.flatlaf.FlatLightLaf";
    private static final String DARK_LAF = "com.formdev.flatlaf.FlatDarkLaf";

    @Override
    public void restored() {
        String osName = System.getProperty("os.name").toLowerCase();
        boolean isMacOs = osName.startsWith("mac os x");
        boolean headless = GraphicsEnvironment.isHeadless();
        GlobalProperties.getDefault().setHeadless(headless);
        
        System.setProperty("nb.useSwingHtmlRendering", "true");
        System.setProperty("ps.quickSearch.disabled.global", "true");
        
        if (!headless) {
            // Das Branding nennt nach einem Update im Programm noch die alte Version
            WindowManager windows = WindowManager.getDefault();
            windows.invokeWhenUIReady(() -> windows.getMainWindow().setTitle(ProgramVersion.get()));
        }
        if (!isMacOs && !headless) {
            UIManager.put("NbMainWindow.showCustomBackground", Boolean.TRUE);
            EventQueue.invokeLater(Installer::createRootFrame);
        }
    }

    /**
     * NetBeans setzt das Design nebenher, mal vor und mal nach diesem Modul.
     * Ein früher erzeugtes Fenster wird deshalb nachträglich umgestellt, sonst
     * fehlte ihm die Titelleiste des Designs.
     */
    private static void createRootFrame() {
        RootFrame frame = new RootFrame();
        if (isFlatLaf()) {
            return;
        }
        UIManager.addPropertyChangeListener(new PropertyChangeListener() {
            @Override
            public void propertyChange(PropertyChangeEvent evt) {
                if (isFlatLaf()) {
                    UIManager.removePropertyChangeListener(this);
                    // erst wenn NetBeans auch seine eigenen Einstellungen zum Design gesetzt hat
                    EventQueue.invokeLater(() -> SwingUtilities.updateComponentTreeUI(frame));
                }
            }
        });
    }

    private static boolean isFlatLaf() {
        String current = UIManager.getLookAndFeel().getClass().getName();
        return LIGHT_LAF.equals(current) || DARK_LAF.equals(current);
    }

    @Override
    public void validate() throws IllegalStateException {
        // Auswahl unter Optionen > Darstellung; andere Designs als diese beiden sind nicht geprüft
        Preferences laf = NbPreferences.root().node("laf");
        String selected = laf.get("laf", null);
        if (!LIGHT_LAF.equals(selected) && !DARK_LAF.equals(selected)) {
            laf.put("laf", LIGHT_LAF);
        }
        super.validate();
    }
}
