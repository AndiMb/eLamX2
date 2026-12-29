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
package de.elamx.hdf5;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class HDF5WriterTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    /** Werte aus der Referenz lookup3.c (driver5). */
    @Test
    public void checksumMatchesReferenceImplementation() {
        assertEquals(0xdeadbeef, Checksum.lookup3(new byte[0], 0));
        byte[] text = "Four score and seven years ago".getBytes(StandardCharsets.US_ASCII);
        assertEquals(0x17770551, Checksum.lookup3(text, text.length));
    }

    /**
     * Die Referenzdatei wurde mit h5py (HDF5-Bibliothek) gelesen und geprüft;
     * zum Erneuern siehe {@link Sample}.
     */
    @Test
    public void writesTheVerifiedReferenceFile() throws IOException {
        File file = folder.newFile("sample.h5");
        Sample.write(file);
        try (var expected = HDF5WriterTest.class.getResourceAsStream("sample.h5")) {
            assertArrayEquals(expected.readAllBytes(), Files.readAllBytes(file.toPath()));
        }
    }

    @Test
    public void equalNamesGetANumber() throws IOException {
        try (HDF5Writer w = new HDF5Writer(folder.newFile())) {
            Object first = new Object();
            Object second = new Object();
            assertEquals("laminates/Neu", w.createUniqueGroup("laminates/Neu", first));
            assertEquals("laminates/Neu (2)", w.createUniqueGroup("laminates/Neu", second));
            assertEquals("laminates/Neu (2)", w.getGroup(second));
            assertEquals("laminates/Neu", w.getGroup(first));
            assertThrows(IllegalArgumentException.class, () -> w.createGroup("/laminates//Neu/"));
        }
    }

    @Test
    public void rejectsWhatItCannotWrite() throws IOException {
        try (HDF5Writer w = new HDF5Writer(folder.newFile())) {
            assertThrows(IllegalArgumentException.class, () -> w.write("a", 1.0f));
            assertThrows(IllegalArgumentException.class, () -> w.write("a", new double[][]{{1}, {1, 2}}));
            Map<String, Object> missing = new LinkedHashMap<>();
            missing.put("x", null);
            assertThrows(IllegalArgumentException.class, () -> w.writeCompound("a", missing));
            assertThrows(IllegalArgumentException.class, () -> w.writeCompounds("a", List.of(Map.of("x", 1), Map.of("y", 1))));
            assertFalse(w.exists("a"));
            w.write("a", 1);
            assertTrue(w.exists("/a"));
            assertThrows(IllegalArgumentException.class, () -> w.write("a/b", 1));
            assertThrows(IllegalArgumentException.class, () -> w.setAttribute("fehlt", "x", 1));
        }
    }
}
