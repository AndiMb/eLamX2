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

import java.awt.Desktop;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;

/**
 * Öffnet eine Webadresse im Standardbrowser.
 */
public final class BrowserLauncher {

    private BrowserLauncher() {
    }

    /**
     * @param url Adresse mit http oder https
     * @throws IOException wenn kein Browser gestartet werden kann
     * @throws URISyntaxException wenn die Adresse ungültig oder keine Webadresse ist
     */
    public static void browse(String url) throws IOException, URISyntaxException {
        URI uri = webAddress(url);
        if (!GraphicsEnvironment.isHeadless() && Desktop.isDesktopSupported()
                && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            Desktop.getDesktop().browse(uri);
        } else {
            // Unter Linux kennt Java nur die Bibliotheken von GNOME
            new ProcessBuilder("xdg-open", uri.toString()).start();
        }
    }

    /**
     * Die Adressen kommen auch aus dem Newsfeed; andere Schemata wie file
     * könnten Programme starten.
     */
    static URI webAddress(String url) throws URISyntaxException {
        URI uri = new URI(url);
        if (!"http".equalsIgnoreCase(uri.getScheme()) && !"https".equalsIgnoreCase(uri.getScheme())) {
            throw new URISyntaxException(url, "http or https expected");
        }
        return uri;
    }
}
