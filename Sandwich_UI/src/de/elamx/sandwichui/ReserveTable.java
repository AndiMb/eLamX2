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
package de.elamx.sandwichui;

import de.elamx.core.GlobalProperties;
import de.elamx.sandwich.Check;
import de.elamx.sandwich.Reserve;
import de.elamx.sandwich.SandwichResult;
import de.elamx.utilities.AutoRowHeightTable;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Map;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import org.openide.util.NbBundle;

/** Tabelle der Nachweise. Ort und Einzelheit der gewählten Zeile zeigt das Ergebnisfeld daneben. */
final class ReserveTable extends AutoRowHeightTable {

    private static final Color FAILED = new Color(0xd9363e);
    /** So viele Nachweise hat ein Sandwich mit Schaumkern. */
    private static final int VISIBLE_ROWS = 9;

    private final Model model;

    ReserveTable() {
        super(new Model());
        model = (Model) getModel();
        setName("reserves");
        setDefaultRenderer(String.class, new Renderer());
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        getTableHeader().setReorderingAllowed(false);
        getColumnModel().getColumn(0).setPreferredWidth(213);
        getColumnModel().getColumn(1).setPreferredWidth(92);
        // Wie AutoRowHeightTable beim ersten Zeichnen
        setRowHeight(getFontMetrics(getFont()).getHeight() + 3);
        setPreferredScrollableViewportSize(new Dimension(305, VISIBLE_ROWS * getRowHeight()));
    }

    /** @param result {@code null}, wenn es keines gibt */
    void show(SandwichResult result) {
        model.critical = result == null ? null : result.getCriticalCheck();
        model.rows = result == null ? List.of() : List.copyOf(result.getReserves().entrySet());
        model.fireTableDataChanged();
        for (int row = 0; row < model.rows.size(); row++) {
            if (model.rows.get(row).getKey() == model.critical) {
                setRowSelectionInterval(row, row);
                scrollRectToVisible(getCellRect(row, 0, true));
            }
        }
    }

    /** @return gewählter Nachweis oder {@code null} */
    Reserve getSelected() {
        int row = getSelectedRow();
        return row < 0 || row >= model.rows.size() ? null : model.rows.get(row).getValue();
    }

    static String format(double reserve) {
        return Double.isInfinite(reserve) ? NbBundle.getMessage(ReserveTable.class, "ReserveTable.unloaded")
                : GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_RESERVE_FACTOR).format(reserve);
    }

    /** @return Stelle mit dem kleinsten Reservefaktor, leer bei Nachweisen für die ganze Platte */
    static String getPlace(Reserve reserve) {
        DecimalFormat length = new DecimalFormat("0.0", GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_STRESS).getDecimalFormatSymbols());
        return Double.isNaN(reserve.x()) ? " " : length.format(reserve.x()) + "; " + length.format(reserve.y());
    }

    private static final class Model extends AbstractTableModel {

        private List<Map.Entry<Check, Reserve>> rows = List.of();
        private Check critical;

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return 2;
        }

        @Override
        public String getColumnName(int column) {
            return NbBundle.getMessage(ReserveTable.class, "ReserveTable.column" + column);
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            return column == 0 ? rows.get(row).getKey().toString() : format(rows.get(row).getValue().value());
        }
    }

    private final class Renderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            // Die Farbe der vorigen Zelle zurücknehmen
            setForeground(null);
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            Map.Entry<Check, Reserve> entry = model.rows.get(row);
            setHorizontalAlignment(column == 1 ? SwingConstants.RIGHT : SwingConstants.LEADING);
            if (entry.getKey() == model.critical) {
                setFont(getFont().deriveFont(Font.BOLD));
            }
            if (column == 1 && !selected && entry.getValue().value() < 1.0) {
                setForeground(FAILED);
            }
            Reserve reserve = entry.getValue();
            String place = getPlace(reserve).trim();
            String tip = place.isEmpty() || reserve.detail().isEmpty() ? place + reserve.detail() : place + ", " + reserve.detail();
            setToolTipText(tip.isEmpty() ? null : tip);
            return this;
        }
    }
}
