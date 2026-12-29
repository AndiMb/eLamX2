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
package de.elamx.fileview.nodes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.Laminat;
import org.junit.Test;

public class LaminateNodeTest {

    @Test
    public void nameIsNotHtml() {
        LaminateNode node = new LaminateNode(new Laminat("1", "<img src='http://x/y.png'> A&B", false));
        assertEquals("<img src='http://x/y.png'> A&B", node.getDisplayName());
        String html = node.getHtmlDisplayName();
        assertTrue(html, html.startsWith("&lt;img src='http://x/y.png'&gt; A&amp;B - "));
    }
}
