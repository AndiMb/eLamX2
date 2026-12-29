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
import java.nio.file.Files;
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
    }
}
