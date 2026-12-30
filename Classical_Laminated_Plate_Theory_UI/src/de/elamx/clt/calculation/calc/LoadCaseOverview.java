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

import de.elamx.clt.StrengthCheck;
import de.elamx.clt.calculation.ExtendedResults;
import de.elamx.clt.calculation.ExtendedResults.LoadCase;
import de.elamx.core.GlobalProperties;
import de.elamx.core.NotesLabel;
import de.elamx.laminate.Laminat;
import de.elamx.utilities.ResultTable;
import de.elamx.utilities.ResultTable.Cell;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.util.NbBundle;

/** Alle Berechnungen eines Laminats mit ihrem kleinsten Reservefaktor, darunter der kleinste über alle. */
final class LoadCaseOverview extends JPanel {

    LoadCaseOverview(List<LoadCase> cases) {
        super(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        ResultTable table = new ResultTable(Math.clamp(cases.size(), 4, 15), text("name"), text("reserve"), text("layer"), text("position"), text("criterion"),
                text("failure"), text("shear"));
        table.setName("loadCases");

        LoadCase smallest = null;
        for (LoadCase loadCase : cases) {
            if (!Double.isNaN(loadCase.getMinimalReserveFactor())
                    && (smallest == null || loadCase.getMinimalReserveFactor() < smallest.getMinimalReserveFactor())) {
                smallest = loadCase;
            }
        }
        List<List<Cell>> rows = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        for (LoadCase loadCase : cases) {
            boolean critical = loadCase == smallest;
            StrengthCheck.Critical strength = loadCase.critical();
            double shear = loadCase.shear() == null ? Double.NaN : loadCase.shear().getMinimalReserveFactor();
            List<Cell> row = new ArrayList<>();
            row.add(new Cell(loadCase.data().getName(), critical, false));
            if (strength == null) {
                for (int i = 0; i < 5; i++) {
                    row.add(Cell.of("–"));
                }
            } else {
                row.add(toCell(strength.getValue(), critical && strength.getValue() == loadCase.getMinimalReserveFactor()));
                row.add(Cell.of(Integer.toString(strength.result().getLayer().getNumber())));
                row.add(Cell.of(strength.position().toString()));
                row.add(Cell.of(ResultTableModel.getCriterionText(strength.result().getLayer(), strength.reserveFactor())));
                row.add(Cell.of(strength.reserveFactor().getFailureName()));
            }
            row.add(toCell(shear, critical && shear == loadCase.getMinimalReserveFactor()));
            rows.add(row);
            if (loadCase.error() != null) {
                notes.add(loadCase.data().getName() + ": " + loadCase.error());
            } else if (Double.isNaN(loadCase.getMinimalReserveFactor())) {
                // Der kleinste Reservefaktor gilt nicht für diesen Lastfall, das darf nicht untergehen
                notes.add(text("incomplete", loadCase.data().getName()));
            }
        }
        table.show(rows);
        table.getColumnModel().getColumn(0).setPreferredWidth(200);
        table.getColumnModel().getColumn(4).setPreferredWidth(160);
        table.getColumnModel().getColumn(5).setPreferredWidth(200);
        table.getColumnModel().getColumn(6).setPreferredWidth(110);
        table.setPreferredScrollableViewportSize(new Dimension(900, table.getPreferredScrollableViewportSize().height));
        add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(0, 5));
        JLabel minimum = new JLabel(smallest == null ? text("none")
                : text(notes.isEmpty() ? "minimum" : "minimumOfOthers", format(smallest.getMinimalReserveFactor()), smallest.data().getName()));
        minimum.setName("minimum");
        bottom.add(minimum, BorderLayout.PAGE_START);
        NotesLabel notesLabel = new NotesLabel(880);
        notesLabel.show(notes);
        bottom.add(notesLabel, BorderLayout.CENTER);
        add(bottom, BorderLayout.PAGE_END);
    }

    static void show(Laminat laminate) {
        DialogDescriptor descriptor = new DialogDescriptor(new LoadCaseOverview(ExtendedResults.getLoadCases(laminate)), text("title", laminate.getName()));
        descriptor.setOptions(new Object[]{NotifyDescriptor.CLOSED_OPTION});
        DialogDisplayer.getDefault().notify(descriptor);
    }

    private static Cell toCell(double reserveFactor, boolean critical) {
        return new Cell(format(reserveFactor), critical, reserveFactor < 1.0);
    }

    static String format(double value) {
        return Double.isNaN(value) ? "–" : GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_RESERVE_FACTOR).format(value);
    }

    private static String text(String key, Object... arguments) {
        return NbBundle.getMessage(LoadCaseOverview.class, "LoadCaseOverview." + key, arguments);
    }
}
