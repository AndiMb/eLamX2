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
package de.elamx.coupontestsui;

import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.LimitFormat;
import de.elamx.core.NotesLabel;
import de.elamx.coupontests.CouponEvaluation;
import de.elamx.coupontests.CouponResult;
import de.elamx.coupontests.StrengthBasis;
import de.elamx.utilities.ResultTable;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import org.openide.util.NbBundle;

/** Mittelwert, A- und B-Wert, Streuung und Test auf Normalverteilung. */
final class CouponResultPanel extends FormPanel {

    private final JLabel count = createValueLabel();
    private final JLabel deviation = createValueLabel();
    private final JLabel cv = createValueLabel();
    private final JLabel usedCv = createValueLabel();
    private final JLabel usedCvLabel = new JLabel(text("usedcv"));
    private final JLabel significance = createValueLabel();
    private final NotesLabel notes = new NotesLabel();
    private final ResultTable basis = new ResultTable(3, text("basis"), "k", text("strength"));

    CouponResultPanel() {
        setBorder(BorderFactory.createTitledBorder(text("title")));
        basis.setName("basis");
        basis.getColumnModel().getColumn(0).setPreferredWidth(150);
        basis.getColumnModel().getColumn(1).setPreferredWidth(60);
        significance.setName("significance");
        addWide(new JScrollPane(basis));
        addWide(notes);
        addWideRow(new JLabel(text("count")), count);
        addWideRow(new JLabel(text("deviation")), deviation);
        addWideRow(new JLabel(text("cv")), cv);
        addWideRow(usedCvLabel, usedCv);
        JLabel label = new JLabel(text("osl"));
        label.setToolTipText(text("osl.tip"));
        significance.setToolTipText(label.getToolTipText());
        addWideRow(label, significance);
        arrange();
    }

    void show(CouponTestData data) {
        CouponResult result = data.getResult();
        boolean known = result != null;
        count.setText(known ? Integer.toString(result.count()) : " ");
        deviation.setText(known ? format(data, result.deviation()) : " ");
        cv.setText(known ? percent(result.cv()) : " ");
        usedCv.setText(known ? percent(result.usedCv()) : " ");
        usedCv.setVisible(data.isModifiedCv());
        usedCvLabel.setVisible(data.isModifiedCv());
        significance.setText(known ? describe(result.significance()) : " ");
        notes.show(known ? result.raw().notes() : List.of(data.getError()));
        List<List<ResultTable.Cell>> rows = new ArrayList<>();
        if (known) {
            boolean few = result.count() < CouponEvaluation.MIN_BASIS_COUNT;
            for (StrengthBasis value : StrengthBasis.values()) {
                double strength = result.get(value);
                double k = value == StrengthBasis.B ? result.kB() : result.kA();
                rows.add(List.of(new ResultTable.Cell(text("basis." + value.name()), few && value == StrengthBasis.MEAN, false),
                        ResultTable.Cell.of(value == StrengthBasis.MEAN ? "" : GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_POISSONRATIO).format(k)),
                        new ResultTable.Cell(Double.isNaN(strength) ? "–" : format(data, strength), few && value == StrengthBasis.MEAN, strength <= 0.0)));
            }
        }
        basis.show(rows);
    }

    static String describe(double significance) {
        if (Double.isNaN(significance)) {
            return text("osl.none");
        }
        String value = LimitFormat.format(GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_POISSONRATIO), significance, 0.05);
        return NbBundle.getMessage(CouponResultPanel.class, significance < 0.05 ? "ResultPanel.osl.no" : "ResultPanel.osl.yes", value);
    }

    private static String percent(double value) {
        return GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_PERCENT).format(100.0 * value) + " %";
    }

    private static String format(CouponTestData data, double value) {
        String format = "GPa".equals(data.getUnit()) ? GlobalProperties.FORMAT_DOUBLE : GlobalProperties.FORMAT_STRESS;
        return GlobalProperties.getDefault().getFormat(format).format(value) + " " + data.getUnit();
    }

    private static String text(String key) {
        return NbBundle.getMessage(CouponResultPanel.class, "ResultPanel." + key);
    }
}
