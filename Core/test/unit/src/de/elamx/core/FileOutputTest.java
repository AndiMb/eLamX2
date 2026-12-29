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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNoException;
import static org.junit.Assume.assumeTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermission;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Set;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FileOutputTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void replacesTheFileOnlyAfterSuccess() throws IOException {
        File file = folder.newFile("a.txt");
        FileOutput.writeText(file, out -> out.write("Größe\n"));
        assertEquals("Größe\n", Files.readString(file.toPath()));

        assertThrows(IOException.class, () -> FileOutput.writeText(file, out -> {
            out.write("halb");
            throw new IOException("voll");
        }));
        assertEquals("Größe\n", Files.readString(file.toPath()));
        assertArrayEquals(new String[]{"a.txt"}, folder.getRoot().list());
    }

    @Test
    public void linksStayLinks() throws IOException {
        File file = folder.newFile("ziel.txt");
        Path link = folder.getRoot().toPath().resolve("verweis.txt");
        try {
            Files.createSymbolicLink(link, file.toPath());
        } catch (IOException | UnsupportedOperationException ex) {
            assumeNoException(ex); // unter Windows nur mit besonderem Recht
        }
        FileOutput.writeText(link.toFile(), out -> out.write("neu"));
        assertTrue(Files.isSymbolicLink(link));
        assertEquals("neu", Files.readString(file.toPath()));
    }

    @Test
    public void permissionsAreKept() throws IOException {
        Path file = folder.newFile("b.txt").toPath();
        assumeTrue(Files.getFileStore(file).supportsFileAttributeView("posix"));
        Set<PosixFilePermission> permissions = PosixFilePermissions.fromString("rw-rw-r--");
        Files.setPosixFilePermissions(file, permissions);
        FileOutput.writeText(file.toFile(), out -> out.write("neu"));
        assertEquals(permissions, Files.getPosixFilePermissions(file));
    }
}
