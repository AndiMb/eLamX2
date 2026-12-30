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

import org.openide.modules.ModuleInfo;
import org.openide.modules.Modules;

/** Name und Version des Programms für Ausgabedateien. */
public final class ProgramVersion {

    private ProgramVersion() {
    }

    /**
     * Die Version stammt aus diesem Modul und nicht aus dem Branding: Ein
     * Update im Programm kann das Branding alt lassen, gerechnet wird dann
     * trotzdem mit den neuen Modulen.
     *
     * @return zum Beispiel "eLamX 3.3.0"
     */
    public static String get() {
        ModuleInfo core = Modules.getDefault().ownerOf(ProgramVersion.class);
        // Ohne Modulsystem, also nur in Tests, gibt es keine Version
        return "eLamX " + (core == null ? "(unknown version)" : core.getSpecificationVersion());
    }
}
