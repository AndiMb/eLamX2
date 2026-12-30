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
package de.elamx.utilities;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Ergebnistabelle: erste Spalte Text, die übrigen Zahlen rechtsbündig. Der maßgebende Wert ist fett, nicht erfüllte Nachweise
 * sind rot. Die Auswahl lässt sich wie in jeder Tabelle kopieren.
 */
public final class ResultTable extends AutoRowHeightTable {

    private static final Color FAILED = new Color(0xd9363e);

    /**
     * Eine Zelle.
     *
     * @param critical maßgebender Wert
     * @param failed Nachweis nicht erfüllt
     */
    public record Cell(String text, boolean critical, boolean failed) {

        public static Cell of(String text) {
            return new Cell(text, false, false);
        }

        @Override
        public String toString() {
            return text;
        }
    }

    private static final class Model extends AbstractTableModel {

        private final String[] columns;
        private List<List<Cell>> rows = List.of();

        Model(String[] columns) {
            this.columns = columns;
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int row, int column) {
            return rows.get(row).get(column);
        }
    }

    private static final class Renderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            // Die Farbe der vorigen Zelle zurücknehmen
            setForeground(null);
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            Cell cell = (Cell) value;
            setHorizontalAlignment(table.convertColumnIndexToModel(column) == 0 ? SwingConstants.LEADING : SwingConstants.RIGHT);
            if (cell.critical()) {
                setFont(getFont().deriveFont(Font.BOLD));
            }
            if (cell.failed() && !selected) {
                setForeground(FAILED);
            }
            return this;
        }
    }

    private final Model model;

    /** @param visibleRows so viele Zeilen sind ohne Rollen zu sehen */
    public ResultTable(int visibleRows, String... columns) {
        super(new Model(columns));
        model = (Model) getModel();
        setDefaultRenderer(Object.class, new Renderer());
        setCellSelectionEnabled(true);
        getTableHeader().setReorderingAllowed(false);
        // Wie AutoRowHeightTable beim ersten Zeichnen
        setRowHeight(getFontMetrics(getFont()).getHeight() + 3);
        setPreferredScrollableViewportSize(new Dimension(305, visibleRows * getRowHeight()));
    }

    /** @param rows leer, wenn es kein Ergebnis gibt */
    public void show(List<List<Cell>> rows) {
        model.rows = List.copyOf(rows);
        model.fireTableDataChanged();
    }
}
