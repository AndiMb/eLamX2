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
package de.elamx.profileui;

import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.NotesLabel;
import de.elamx.profile.ProfileResult;
import de.elamx.utilities.ResultTable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import org.openide.util.NbBundle;

/** Reservefaktoren, Knicklast und Beullast je Wand, dazu die Übernahme als Steife. */
final class ProfileResultPanel extends FormPanel implements Consumer<ProfileResult> {

    private final JLabel critical = createValueLabel();
    private final JLabel columnLoad = createValueLabel();
    private final JLabel columnReserve = createValueLabel();
    private final NotesLabel notes = new NotesLabel();
    private final ResultTable walls = new ResultTable(5, text("wall"), text("local"), text("reserve.local"), text("reserve.strength"));
    private final JButton stiffener = new JButton(text("stiffener"));

    ProfileResultPanel(ProfileModuleData data) {
        setBorder(BorderFactory.createTitledBorder(text("title")));
        walls.setName("walls");
        walls.getColumnModel().getColumn(0).setPreferredWidth(150);
        stiffener.setName("stiffener");
        stiffener.addActionListener(e -> StiffenerPanel.show(data));
        JLabel columnLabel = new JLabel(text("column"));
        columnLabel.setToolTipText("N");
        addWideRow(new JLabel(text("critical")), critical);
        addWideRow(columnLabel, columnLoad);
        addWideRow(new JLabel(text("reserve.column")), columnReserve);
        addWide(notes);
        addWide(new JScrollPane(walls));
        addWide(stiffener);
        arrange();
    }

    private static String text(String key) {
        return NbBundle.getMessage(ProfileResultPanel.class, "ResultPanel." + key);
    }

    static String format(String format, double value) {
        return Double.isNaN(value) ? "–" : GlobalProperties.getDefault().getFormat(format).format(value);
    }

    @Override
    public void accept(ProfileResult result) {
        stiffener.setEnabled(result != null);
        critical.setText(result == null ? " " : format(GlobalProperties.FORMAT_RESERVE_FACTOR, result.getMinimalReserveFactor()));
        columnLoad.setText(result == null ? " " : format(GlobalProperties.FORMAT_FORCE, result.columnLoad()));
        columnReserve.setText(result == null ? " " : format(GlobalProperties.FORMAT_RESERVE_FACTOR, result.columnReserve()));
        notes.show(result == null ? List.of() : result.raw().notes());
        List<List<ResultTable.Cell>> rows = new ArrayList<>();
        if (result != null) {
            double min = result.getMinimalReserveFactor();
            for (ProfileResult.Wall wall : result.walls()) {
                rows.add(List.of(ResultTable.Cell.of(wall.wall().part().toString()), ResultTable.Cell.of(format(GlobalProperties.FORMAT_FORCE, wall.bucklingLoad())),
                        reserve(wall.bucklingReserve(), min), reserve(wall.strengthReserve(), min)));
            }
        }
        walls.show(rows);
    }

    private static ResultTable.Cell reserve(double value, double min) {
        return new ResultTable.Cell(format(GlobalProperties.FORMAT_RESERVE_FACTOR, value), value == min, value < 1.0);
    }
}
