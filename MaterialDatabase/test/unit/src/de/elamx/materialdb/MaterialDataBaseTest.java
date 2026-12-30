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
package de.elamx.materialdb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class MaterialDataBaseTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void everyImportGetsItsOwnUUID() throws Exception {
        File file = folder.newFile("werkstoffe.elamx");
        Files.writeString(file.toPath(), """
                <elamx version="1"><materials>
                  <material class="de.elamx.laminate.DefaultMaterial" name="M1" uuid="u1">
                    <Epar>141000.0</Epar><Enor>9340.0</Enor><nue12>0.35</nue12><G>4500.0</G><rho>1.7E-9</rho>
                    <alphaTPar>0</alphaTPar><alphaTNor>0</alphaTNor><betaPar>0</betaPar><betaNor>0</betaNor>
                    <RParTen>1</RParTen><RParCom>2</RParCom><RNorTen>3</RNorTen><RNorCom>4</RNorCom><RShear>5</RShear>
                    <fibreName>T300</fibreName><phi>60.0</phi>
                  </material>
                </materials></elamx>
                """);
        ExtendedDefaultMaterial first = MaterialDataBase.getMaterialsFromFile(file)[0];
        ExtendedDefaultMaterial second = MaterialDataBase.getMaterialsFromFile(file)[0];
        assertNotEquals(first.getUUID(), second.getUUID());
        assertEquals("M1", first.getName());
        assertEquals("T300", first.getFibreName());
        assertEquals(60.0, first.getPhi(), 0.0);
        // Dateien ohne Herkunft laden wie bisher
        assertEquals("", first.getSource());
        assertEquals("", first.getCondition());
        assertEquals(ExtendedDefaultMaterial.BASIS_UNKNOWN, first.getBasis());
        assertEquals("M1", first.getProjectName());
    }

    @Test
    public void originIsReadAndKeptInTheProjectName() throws Exception {
        File file = folder.newFile("werkstoffe.elamx");
        String origin = "<source>Bericht 1, Tabelle 2</source><condition>70 °F, dry</condition><basis>%s</basis>";
        Files.writeString(file.toPath(), "<elamx version=\"1\"><materials>"
                + material("u1", origin.formatted("B")) + material("u2", origin.formatted("S-Wert")) + "</materials></elamx>");
        ExtendedDefaultMaterial[] materials = MaterialDataBase.getMaterialsFromFile(file);
        assertEquals("Bericht 1, Tabelle 2", materials[0].getSource());
        assertEquals("70 °F, dry", materials[0].getCondition());
        assertEquals(ExtendedDefaultMaterial.BASIS_B, materials[0].getBasis());
        assertEquals("M [70 °F, dry, " + materials[0].getBasisDisplayName() + "]", materials[0].getProjectName());
        // Unbekannte Angaben bleiben als Text sichtbar
        assertEquals("S-Wert", materials[1].getBasisDisplayName());
    }

    @Test
    public void ownLibraryReadsAllFilesOfAFolder() throws Exception {
        write("b.elamx", "<elamx version=\"1\"><materials>" + material("u1", "<source>Bericht 1</source>") + "</materials></elamx>");
        write("a.ELAMX", "<elamx version=\"1\"><materials>" + material("u1", "") + "</materials></elamx>");
        write("leer.elamx", "<elamx version=\"1\"/>");
        write("fremd.elamx", "<html/>");
        write("kaputt.elamx", "<elamx");
        write("notiz.txt", "kein Projekt");
        folder.newFolder("ordner.elamx");
        OwnLibrary own = OwnLibrary.read(folder.getRoot());
        assertEquals(2, own.materials().length);
        // Ohne eigene Angabe ist die Datei die Quelle
        assertEquals("a.ELAMX", own.materials()[0].getSource());
        assertEquals("Bericht 1", own.materials()[1].getSource());
        assertEquals(List.of("fremd.elamx", "kaputt.elamx"), own.unreadable());
        assertEquals(0, OwnLibrary.read(new File(folder.getRoot(), "fehlt")).materials().length);
    }

    @Test
    public void originFromATestSeriesIsReadFromTheAttributes() throws Exception {
        write("reihe.elamx", "<elamx version=\"1\"><materials>" + material("u1", "")
                .replace(" name=\"M\"", " name=\"M [R: B-Wert]\" source=\"RNorTen: Reihe 1\" basis=\"RNorTen: B\"") + "</materials></elamx>");
        ExtendedDefaultMaterial material = OwnLibrary.read(folder.getRoot()).materials()[0];
        assertEquals("RNorTen: Reihe 1", material.getSource());
        assertEquals("RNorTen: B", material.getBasisDisplayName());
        // Die Grundlage gilt nur für eine Festigkeit und steht schon im Namen
        assertEquals("M [R: B-Wert]", material.getProjectName());
    }

    private void write(String name, String text) throws Exception {
        Files.writeString(folder.newFile(name).toPath(), text);
    }

    private static String material(String uuid, String origin) {
        return "<material class=\"de.elamx.laminate.DefaultMaterial\" name=\"M\" uuid=\"" + uuid + "\">"
                + "<Epar>141000.0</Epar><Enor>9340.0</Enor><nue12>0.35</nue12><G>4500.0</G><rho>1.7E-9</rho>"
                + "<alphaTPar>0</alphaTPar><alphaTNor>0</alphaTNor><betaPar>0</betaPar><betaNor>0</betaNor>"
                + "<RParTen>1</RParTen><RParCom>2</RParCom><RNorTen>3</RNorTen><RNorCom>4</RNorCom><RShear>5</RShear>"
                + origin + "</material>";
    }

    @Test
    public void projectsWithNewInputsAreReadAndNewerFilesRejected() throws Exception {
        write("neu.elamx", "<elamx version=\"2\"><materials>" + material("u1", "") + "</materials></elamx>");
        write("zukunft.elamx", "<elamx version=\"3\"><materials>" + material("u1", "") + "</materials></elamx>");
        OwnLibrary own = OwnLibrary.read(folder.getRoot());
        assertEquals(1, own.materials().length);
        assertEquals(List.of("zukunft.elamx"), own.unreadable());
        try (java.io.InputStream in = Files.newInputStream(new File(folder.getRoot(), "zukunft.elamx").toPath())) {
            IOException error = org.junit.Assert.assertThrows(IOException.class, () -> MaterialDataBase.readMaterials(in));
            assertEquals(org.openide.util.NbBundle.getMessage(de.elamx.filesupport.FileVersion.class, "FileVersion.newer"), error.getMessage());
        }
    }
}
