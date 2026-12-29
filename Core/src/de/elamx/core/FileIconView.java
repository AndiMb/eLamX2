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
package de.elamx.core;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import javax.swing.Icon;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileView;

/**
 * Fragt das Dateisymbol je Dateiendung nur einmal beim Betriebssystem ab.
 * <p>
 * Seit Java 17 dauert die Abfrage unter Windows etwa zwanzigmal so lange wie
 * vorher (JDK-8328895, in Java 25 noch nicht behoben). Der Dialog holt die
 * Symbole aller angezeigten Dateien im Swing-Thread und steht so lange.
 */
public final class FileIconView extends FileView {

    /** Hier hat jede Datei ihr eigenes Symbol. */
    private static final Set<String> OWN_ICON = Set.of("exe", "lnk", "url", "ico", "cur", "ani", "scr", "cpl", "msc", "appref-ms");

    private final Function<File, Icon> system;
    private final Map<String, Icon> icons = new HashMap<>();

    FileIconView(Function<File, Icon> system) {
        this.system = system;
    }

    /** Beschleunigt die Anzeige im angegebenen Dialog. */
    public static void install(JFileChooser chooser) {
        chooser.setFileView(new FileIconView(file -> {
            FileView view = chooser.getUI().getFileView(chooser);
            return view == null ? null : view.getIcon(file);
        }));
    }

    /** @return {@code null}, wenn der Dialog das Symbol selbst bestimmen soll */
    @Override
    public Icon getIcon(File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        if (dot < 0 || dot == name.length() - 1) {
            return null;
        }
        String extension = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (OWN_ICON.contains(extension) || file.isDirectory()) {
            return null;
        }
        Icon icon = icons.get(extension);
        if (icon == null) {
            icon = system.apply(file);
            if (icon != null) {
                icons.put(extension, icon);
            }
        }
        return icon;
    }
}
