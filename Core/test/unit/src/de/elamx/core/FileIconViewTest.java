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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FileIconViewTest {

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    private final List<String> asked = new ArrayList<>();
    private final FileIconView view = new FileIconView(file -> {
        asked.add(file.getName());
        return new ImageIcon();
    });

    @Test
    public void asksOncePerExtension() {
        Icon icon = view.getIcon(new File("a0.elamx"));
        assertNotNull(icon);
        for (int ii = 1; ii < 1000; ii++) {
            assertSame(icon, view.getIcon(new File("a" + ii + (ii % 2 == 0 ? ".elamx" : ".ELAMX"))));
        }
        assertNotSame(icon, view.getIcon(new File("b.txt")));
        assertEquals(List.of("a0.elamx", "b.txt"), asked);
    }

    @Test
    public void leavesFilesWithTheirOwnIconToTheDialog() throws Exception {
        for (String name : new String[]{"elamx64.exe", "Netz.lnk", "ohne", "punkt."}) {
            assertNull(name, view.getIcon(new File(name)));
        }
        assertNull(view.getIcon(folder.newFolder("ordner.elamx")));
        assertEquals(List.of(), asked);
    }
}
