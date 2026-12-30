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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.Enumeration;
import java.util.Set;
import org.junit.Test;
import org.openide.modules.Dependency;
import org.openide.modules.ModuleInfo;
import org.openide.modules.Modules;
import org.openide.modules.SpecificationVersion;

public class ProgramVersionTest {

    /** Ein Update im Programm tauscht nur Module aus. Ergebnisse müssen trotzdem die Version nennen, mit der gerechnet wurde. */
    @Test
    public void versionComesFromTheInstalledModule() {
        assertEquals("eLamX 4.5.6", ProgramVersion.get());
        assertTrue(AboutAction.getText(), AboutAction.getText().contains("eLamX 4.5.6<"));
    }

    /** Ersetzt das Modulsystem, angemeldet unter META-INF/services. */
    public static class TestModules extends Modules {

        @Override
        public ModuleInfo ownerOf(Class<?> clazz) {
            return clazz == ProgramVersion.class ? new CoreModule() : null;
        }
    }

    private static class CoreModule extends ModuleInfo {

        @Override
        public String getCodeNameBase() {
            return "de.elamx.core";
        }

        @Override
        public int getCodeNameRelease() {
            return 3;
        }

        @Override
        public String getCodeName() {
            return "de.elamx.core/3";
        }

        @Override
        public SpecificationVersion getSpecificationVersion() {
            return new SpecificationVersion("4.5.6");
        }

        @Override
        public boolean isEnabled() {
            return true;
        }

        @Override
        public Object getAttribute(String attr) {
            return null;
        }

        @Override
        public Object getLocalizedAttribute(String attr) {
            return null;
        }

        @Override
        public Set<Dependency> getDependencies() {
            return Collections.emptySet();
        }

        @Override
        public boolean owns(Class<?> clazz) {
            return clazz == ProgramVersion.class;
        }
    }
}
