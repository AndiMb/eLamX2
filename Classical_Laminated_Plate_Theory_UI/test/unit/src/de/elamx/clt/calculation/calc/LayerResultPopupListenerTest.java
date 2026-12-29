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
package de.elamx.clt.calculation.calc;

import static org.junit.Assert.assertEquals;

import de.elamx.clt.calculation.LayerResultContainer;
import java.awt.event.MouseEvent;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import org.junit.Test;
import org.openide.util.lookup.AbstractLookup;
import org.openide.util.lookup.InstanceContent;

public class LayerResultPopupListenerTest {

    private final InstanceContent content = new InstanceContent();
    private final AbstractLookup lookup = new AbstractLookup(content);
    private final JTable table = new JTable(2, 1);
    private final LayerResultPopupListener listener = new LayerResultPopupListener(table,
            row -> new LayerResultContainer(null), content, new JPopupMenu());

    private void click(int y) {
        listener.mousePressed(new MouseEvent(table, MouseEvent.MOUSE_PRESSED, 0L, 0, 1, y, 1, false, MouseEvent.BUTTON1));
    }

    public LayerResultPopupListenerTest() {
        table.setSize(100, 500);
    }

    @Test
    public void clickSelectsTheRow() {
        click(table.getRowHeight() + 1);
        assertEquals(1, table.getSelectedRow());
        assertEquals(1, lookup.lookupAll(LayerResultContainer.class).size());
    }

    @Test
    public void clickBelowTheLastRowChangesNothing() {
        click(400);
        assertEquals(-1, table.getSelectedRow());
        assertEquals(0, lookup.lookupAll(LayerResultContainer.class).size());
    }
}
