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
import de.elamx.joints.BondedJointResult;
import de.elamx.utilities.ResultTable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;

/** Kleinster Reservefaktor und die größten Spannungen in der Klebschicht. */
final class BondedResultPanel extends FormPanel implements Consumer<BondedJointResult> {

    private final JLabel critical = createValueLabel();
    private final JLabel mean = createValueLabel();
    private final JLabel factor = createValueLabel();
    private final NotesLabel notes = new NotesLabel();
    private final ResultTable checks = new ResultTable(2, BoltedResultPanel.text("check"), BoltedResultPanel.text("maximum"), BoltedResultPanel.text("reserve"));

    BondedResultPanel() {
        setBorder(BorderFactory.createTitledBorder(BoltedResultPanel.text("title")));
        checks.setName("checks");
        checks.getColumnModel().getColumn(0).setPreferredWidth(110);
        JLabel meanLabel = new JLabel(BoltedResultPanel.text("mean"));
        meanLabel.setToolTipText("MPa");
        JLabel factorLabel = new JLabel(BoltedResultPanel.text("factor"));
        factorLabel.setToolTipText(BoltedResultPanel.text("factor.tip"));
        addWideRow(new JLabel(BoltedResultPanel.text("critical")), critical);
        addWide(notes);
        addWide(new JScrollPane(checks));
        addWideRow(meanLabel, mean);
        addWideRow(factorLabel, factor);
        arrange();
    }

    @Override
    public void accept(BondedJointResult result) {
        critical.setText(result == null ? " " : BoltedResultPanel.format(GlobalProperties.FORMAT_RESERVE_FACTOR, result.getMinimalReserveFactor()));
        mean.setText(result == null ? " " : BoltedResultPanel.format(GlobalProperties.FORMAT_STRESS, result.meanShear()));
        factor.setText(result == null ? " " : BoltedResultPanel.format(GlobalProperties.FORMAT_DOUBLE, result.momentFactor()));
        notes.show(result == null ? List.of() : result.raw().notes());
        List<List<ResultTable.Cell>> rows = new ArrayList<>();
        if (result != null) {
            double min = result.getMinimalReserveFactor();
            rows.add(row("shear", result.maxShear(), result.shearReserve(), min));
            if (result.peel() != null) {
                rows.add(row("peel", result.maxPeel(), result.peelReserve(), min));
            }
        }
        checks.show(rows);
    }

    private static List<ResultTable.Cell> row(String key, double stress, double reserve, double min) {
        boolean critical = reserve == min;
        return List.of(new ResultTable.Cell(BoltedResultPanel.text(key), critical, false),
                ResultTable.Cell.of(BoltedResultPanel.format(GlobalProperties.FORMAT_STRESS, stress)),
                new ResultTable.Cell(BoltedResultPanel.format(GlobalProperties.FORMAT_RESERVE_FACTOR, reserve), critical, reserve < 1.0));
    }
}
