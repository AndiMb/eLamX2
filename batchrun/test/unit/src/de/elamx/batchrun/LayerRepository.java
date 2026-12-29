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
package de.elamx.batchrun;

import java.io.InputStream;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.jar.Manifest;
import org.openide.filesystems.FileSystem;
import org.openide.filesystems.FileUtil;
import org.openide.filesystems.MultiFileSystem;
import org.openide.filesystems.Repository;
import org.openide.filesystems.XMLFileSystem;
import org.openide.util.NbBundle;

/** Stellt in den Tests die layer.xml aller Module bereit, was sonst das Modulsystem der Anwendung tut. */
public class LayerRepository extends Repository {

    public LayerRepository() throws Exception {
        super(createFileSystem());
    }

    /** Was beim Start der Anwendung geschieht und die Tests brauchen. */
    static void startModules() {
        // Zwei Module haben ein Bundle im selben Paket; im gemeinsamen Klassenpfad fehlen die Texte des zweiten
        NbBundle.setBranding("test");
        new de.elamx.laminate.Installer().restored();
    }

    private static FileSystem createFileSystem() throws Exception {
        ClassLoader loader = LayerRepository.class.getClassLoader();
        List<URL> layers = new ArrayList<>(Collections.list(loader.getResources("META-INF/generated-layer.xml")));
        for (URL url : Collections.list(loader.getResources("META-INF/MANIFEST.MF"))) {
            try (InputStream in = url.openStream()) {
                String layer = new Manifest(in).getMainAttributes().getValue("OpenIDE-Module-Layer");
                if (layer != null) {
                    layers.add(URI.create(url.toString().replace("META-INF/MANIFEST.MF", layer)).toURL());
                }
            }
        }
        List<FileSystem> systems = new ArrayList<>();
        systems.add(FileUtil.createMemoryFileSystem());
        for (URL layer : layers) {
            systems.add(new XMLFileSystem(layer));
        }
        return new MultiFileSystem(systems.toArray(new FileSystem[0]));
    }
}
