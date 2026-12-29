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
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Map;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import org.openide.util.NbBundle;

/** Zusammenfassung und Tabelle der Nachweise. */
final class ReservePanel extends JPanel {

    private static final Color FAILED = new Color(0xd9363e);

    private final JLabel summary = new JLabel();
    private final JTable table;
    private final Model model = new Model();

    ReservePanel() {
        super(new BorderLayout(0, 4));
        setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        table = new JTable(model);
        table.setName("reserves");
        table.setDefaultRenderer(String.class, new Renderer());
        table.getTableHeader().setReorderingAllowed(false);
        int[] widths = {230, 110, 130, 230};
        for (int c = 0; c < widths.length; c++) {
            table.getColumnModel().getColumn(c).setPreferredWidth(widths[c]);
        }
        JScrollPane scroll = new JScrollPane(table);
        scroll.setPreferredSize(new Dimension(500, (Check.values().length + 2) * table.getRowHeight()));
        add(summary, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        show(null);
    }

    private static String text(String key, Object... parameters) {
        return NbBundle.getMessage(ReservePanel.class, "ReservePanel." + key, parameters);
    }

    private static DecimalFormat format(String name) {
        return GlobalProperties.getDefault().getFormat(name);
    }

    /** @param result {@code null}, wenn es keines gibt */
    void show(SandwichResult result) {
        model.critical = result == null ? null : result.getCriticalCheck();
        model.rows = result == null ? List.of() : List.copyOf(result.getReserves().entrySet());
        model.fireTableDataChanged();
        if (result == null) {
            summary.setText(text("empty"));
            return;
        }
        StringBuilder html = new StringBuilder("<html>");
        html.append(text("summary", format(GlobalProperties.FORMAT_DISPLACEMENT).format(result.getDeflection()),
                format(GlobalProperties.FORMAT_DENSITY).format(result.getAreaWeight()), Integer.toString(result.getUnknowns())));
        if (model.critical != null) {
            html.append(" &nbsp; <b>").append(text("critical", format(GlobalProperties.FORMAT_RESERVE_FACTOR).format(result.getReserves().get(model.critical).value()),
                    model.critical)).append("</b>");
        }
        for (String warning : result.getWarnings()) {
            html.append("<br>\u26a0 ").append(warning.replace("&", "&amp;").replace("<", "&lt;"));
        }
        summary.setText(html.toString());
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
            return 4;
        }

        @Override
        public String getColumnName(int column) {
            return text("column" + column);
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return String.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            Reserve reserve = rows.get(row).getValue();
            return switch (column) {
                case 0 -> rows.get(row).getKey().toString();
                case 1 -> Double.isInfinite(reserve.value()) ? text("unloaded") : format(GlobalProperties.FORMAT_RESERVE_FACTOR).format(reserve.value());
                case 2 -> {
                    DecimalFormat length = new DecimalFormat("0.0", format(GlobalProperties.FORMAT_STRESS).getDecimalFormatSymbols());
                    yield Double.isNaN(reserve.x()) ? "" : length.format(reserve.x()) + "; " + length.format(reserve.y());
                }
                default -> reserve.detail();
            };
        }
    }

    private final class Renderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            // Die Farbe der vorigen Zelle zurücknehmen
            setForeground(null);
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            Map.Entry<Check, Reserve> entry = model.rows.get(row);
            setHorizontalAlignment(column == 1 || column == 2 ? SwingConstants.RIGHT : SwingConstants.LEADING);
            if (entry.getKey() == model.critical) {
                setFont(getFont().deriveFont(Font.BOLD));
            }
            if (column == 1 && !selected && entry.getValue().value() < 1.0) {
                setForeground(FAILED);
            }
            return this;
        }
    }
}
