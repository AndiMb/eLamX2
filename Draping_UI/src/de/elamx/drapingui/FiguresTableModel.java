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
package de.elamx.drapingui;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;

/** Kennzahlen: oben die angezeigten Varianten A und B, darunter die gemerkten */
final class FiguresTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"name", "maximumShear", "meanShear", "shareAbove", "maximumDeviation", "meanDeviation", "thickness", "coverage", "patternArea"};

    /** Zeilen für A und B; B fehlt ohne Vergleich */
    private List<KeyFigures> shown = List.of();
    private final List<KeyFigures> kept = new ArrayList<>();
    private int lockingAngle;

    void setShown(List<KeyFigures> figures, int lockingAngle) {
        boolean sameRows = figures.size() == shown.size();
        shown = List.copyOf(figures);
        this.lockingAngle = lockingAngle;
        if (sameRows && getRowCount() > 0) {
            // Erhält die Auswahl
            fireTableRowsUpdated(0, getRowCount() - 1);
        } else {
            fireTableDataChanged();
        }
    }

    void keep(List<KeyFigures> figures) {
        kept.addAll(figures);
        fireTableDataChanged();
    }

    /** Entfernt gemerkte Zeilen; A und B bleiben. */
    void remove(int[] rows) {
        for (int k = rows.length - 1; k >= 0; k--) {
            if (rows[k] >= shown.size()) {
                kept.remove(rows[k] - shown.size());
            }
        }
        fireTableDataChanged();
    }

    boolean isKept(int row) {
        return row >= shown.size();
    }

    KeyFigures get(int row) {
        return row < shown.size() ? shown.get(row) : kept.get(row - shown.size());
    }

    @Override
    public int getRowCount() {
        return shown.size() + kept.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return Texts.get("Figures." + COLUMNS[column], Texts.angle(lockingAngle));
    }

    static String getToolTip(int column) {
        return Texts.get("Figures." + COLUMNS[column] + ".tip");
    }

    @Override
    public Object getValueAt(int row, int column) {
        KeyFigures f = get(row);
        return switch (column) {
            case 0 -> (isKept(row) ? "" : (row == 0 ? "A: " : "B: ")) + f.getName();
            case 1 -> Texts.angle(f.maximumShear());
            case 2 -> Texts.angle(f.meanShear());
            case 3 -> Texts.percent(f.sharesAbove()[lockingAngle]);
            case 4 -> Texts.angle(f.maximumDeviation());
            case 5 -> Texts.angle(f.meanDeviation());
            case 6 -> "× " + Texts.number(f.thickness(), "0.00");
            case 7 -> Texts.percent(f.coverage());
            default -> Texts.number(f.patternArea() / 100.0, "0") + " cm²";
        };
    }
}
