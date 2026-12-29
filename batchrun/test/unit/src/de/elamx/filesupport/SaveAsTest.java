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
package de.elamx.filesupport;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import javax.swing.SwingUtilities;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.openide.filesystems.FileUtil;

public class SaveAsTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void projectMovesToTheNewFileOnlyAfterSuccess() throws Exception {
        eLamXLookup lookup = eLamXLookup.getDefault();
        NewFileCreator.create();
        Laminat laminate = new Laminat("1", "Laminat", true);
        eLamXFileDataObject project = (eLamXFileDataObject) lookup.getDataObject();

        // An der Stelle des Ordners liegt eine Datei
        File impossible = new File(folder.newFile("datei"), "projekt.elamx");
        assertThrows(IOException.class, () -> SaveAsAction.saveTo(project, impossible));
        assertEquals(project, lookup.getDataObject());
        assertTrue(lookup.isChangable());

        File file = new File(folder.getRoot(), "projekt.elamx");
        SwingUtilities.invokeAndWait(() -> {
            try {
                SaveAsAction.saveTo(project, file);
            } catch (IOException ex) {
                throw new AssertionError(ex);
            }
        });
        assertTrue(Files.readString(file.toPath()).contains("name=\"Laminat\""));
        assertEquals(FileUtil.normalizeFile(file), FileUtil.toFile(lookup.getFileObject()));
        assertEquals(laminate, lookup.lookup(Laminat.class));
        assertTrue(lookup.isChangable());
        assertFalse(lookup.getDataObject().isModified());

        new Laminat("2", "noch eins", true);
        SwingUtilities.invokeAndWait(() -> assertTrue(lookup.getDataObject().isModified()));
        lookup.setModified(false);
        SwingUtilities.invokeAndWait(() -> {
        });
    }
}
