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
package de.elamx.jointsui;

import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.NotesLabel;
import de.elamx.joints.BoltedJointResult;
import de.elamx.utilities.ResultTable;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import org.openide.util.NbBundle;

/** Kleinster Reservefaktor, Nachweise am ungünstigsten Bolzen und Verteilung der Last. */
final class BoltedResultPanel extends FormPanel implements Consumer<BoltedJointResult> {

    private final JLabel critical = createValueLabel();
    private final NotesLabel notes = new NotesLabel();
    private final ResultTable checks = new ResultTable(4, text("check"), text("stress"), text("reserve"), text("bolt"));
    private final ResultTable loads = new ResultTable(4, text("bolt"), text("load"), text("bypass"));

    BoltedResultPanel() {
        setBorder(BorderFactory.createTitledBorder(text("title")));
        checks.setName("checks");
        checks.getColumnModel().getColumn(0).setPreferredWidth(110);
        loads.setName("loads");
        addWideRow(new JLabel(text("critical")), critical);
        addWide(notes);
        addWide(new JScrollPane(checks));
        addWide(new JScrollPane(loads));
        arrange();
    }

    static String text(String key) {
        return NbBundle.getMessage(BoltedResultPanel.class, "ResultPanel." + key);
    }

    static String format(String format, double value) {
        return Double.isNaN(value) ? "–" : GlobalProperties.getDefault().getFormat(format).format(value);
    }

    @Override
    public void accept(BoltedJointResult result) {
        critical.setText(result == null ? " " : format(GlobalProperties.FORMAT_RESERVE_FACTOR, result.getMinimalReserveFactor()));
        notes.show(result == null ? List.of() : result.raw().notes());
        List<List<ResultTable.Cell>> checkRows = new ArrayList<>();
        List<List<ResultTable.Cell>> loadRows = new ArrayList<>();
        if (result != null) {
            result.stresses().forEach((check, stresses) -> {
                // Der Bolzen mit der größten Spannung hat den kleinsten Reservefaktor
                int worst = 0;
                for (int i = 1; i < stresses.length; i++) {
                    worst = stresses[i] > stresses[worst] * (1.0 + 1.0E-9) ? i : worst;
                }
                double[] reserves = result.reserveFactors().get(check);
                double reserve = reserves == null ? Double.NaN : reserves[worst];
                boolean critical = check == result.criticalCheck();
                checkRows.add(List.of(new ResultTable.Cell(check.toString(), critical, false),
                        ResultTable.Cell.of(format(GlobalProperties.FORMAT_STRESS, stresses[worst])),
                        new ResultTable.Cell(format(GlobalProperties.FORMAT_RESERVE_FACTOR, reserve), critical, reserve < 1.0),
                        ResultTable.Cell.of(Integer.toString(worst + 1))));
            });
            NumberFormat force = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_FORCE);
            for (int i = 0; i < result.loads().length; i++) {
                loadRows.add(List.of(ResultTable.Cell.of(Integer.toString(i + 1)), ResultTable.Cell.of(force.format(result.loads()[i])),
                        ResultTable.Cell.of(force.format(result.bypass()[i]))));
            }
        }
        checks.show(checkRows);
        loads.show(loadRows);
    }
}
