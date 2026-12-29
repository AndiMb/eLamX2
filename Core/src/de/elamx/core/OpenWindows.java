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

import org.openide.windows.TopComponent;

/** Findet offene Fenster, egal ob sie im Editorbereich, angedockt oder abgedockt sind. */
public final class OpenWindows {

    private OpenWindows() {
    }

    /**
     * Holt das Fenster nach vorn, das {@code context} in seinem Lookup hat.
     *
     * @return {@code false}, wenn es noch kein solches Fenster gibt
     */
    public static <T> boolean activate(Class<? extends TopComponent> window, Class<T> key, T context) {
        for (TopComponent component : TopComponent.getRegistry().getOpened()) {
            if (window.isInstance(component) && component.getLookup().lookupAll(key).contains(context)) {
                component.requestActive();
                return true;
            }
        }
        return false;
    }
}
