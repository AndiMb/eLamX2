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
package de.elamx.sandwich;

import org.junit.Assume;
import java.io.File;
import java.net.URI;
import java.net.URL;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import static org.junit.Assert.*;

public class NativeKernelTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    /** Benutzerordner und Installation können verschiedene Stände haben, Bibliothek und Modul müssen aus demselben stammen. */
    @Test
    public void libraryComesFromTheFolderOfTheModule() throws Exception {
        File modules = folder.newFolder("Programme (x86) ä", "modules");
        File library = new File(modules, "lib/windows-x64/kern.dll");
        assertTrue(library.getParentFile().mkdirs());
        URL jar = new File(modules, "de-elamx-sandwich.jar").toURI().toURL();
        assertNull(NativeKernel.findNextTo(jar, "windows-x64/kern.dll"));
        assertTrue(library.createNewFile());
        assertEquals(library, NativeKernel.findNextTo(jar, "windows-x64/kern.dll"));
        assertEquals(library, NativeKernel.findNextTo(URI.create("jar:" + jar + "!/").toURL(), "windows-x64/kern.dll"));
    }

    /** Bei einer Installation auf einem Netzlaufwerk nennt NetBeans den Rechner in der Adresse. */
    @Test
    public void acceptsModulesOnNetworkDrives() throws Exception {
        Assume.assumeTrue(System.getProperty("os.name").startsWith("Windows"));
        assertNull(NativeKernel.findNextTo(URI.create("jar:file://localhost/fehlt/modules/de-elamx-sandwich.jar!/").toURL(), "fehlt.dll"));
    }
}
