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

import de.elamx.clt.calculation.LayerResultContainer;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collections;
import java.util.function.IntFunction;
import javax.swing.JPopupMenu;
import javax.swing.JTable;
import org.openide.util.lookup.InstanceContent;

/**
 * Wählt beim Klick die Lage unter dem Mauszeiger und zeigt ihr Kontextmenü.
 *
 * @author Andreas Hauffe
 */
public class LayerResultPopupListener extends MouseAdapter {

    private final JTable table;
    private final IntFunction<LayerResultContainer> resultForRow;
    private final InstanceContent selection;
    private final JPopupMenu popupMenu;

    /**
     * @param selection nimmt das Ergebnis der gewählten Lage für die Aktionen des Menüs auf
     */
    public LayerResultPopupListener(JTable table, IntFunction<LayerResultContainer> resultForRow,
            InstanceContent selection, JPopupMenu popupMenu) {
        this.table = table;
        this.resultForRow = resultForRow;
        this.selection = selection;
        this.popupMenu = popupMenu;
    }

    @Override
    public void mousePressed(MouseEvent e) {
        int row = table.rowAtPoint(e.getPoint());
        if (row >= 0) {
            table.setRowSelectionInterval(row, row);
            selection.set(Collections.singleton(resultForRow.apply(row)), null);
        }
        showPopup(e);
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        showPopup(e);
    }

    private void showPopup(MouseEvent e) {
        if (e.isPopupTrigger() && table.rowAtPoint(e.getPoint()) >= 0) {
            popupMenu.show(e.getComponent(), e.getX(), e.getY());
        }
    }
}
