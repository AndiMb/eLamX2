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
package de.elamx.clt.pressurevesselui;

import de.elamx.clt.pressurevessel.PressureVesselInput;
import de.elamx.clt.pressurevessel.TubeInput;
import de.elamx.clt.pressurevessel.TubeQuantity;
import de.elamx.clt.pressurevessel.TubeResult;
import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.InputForm;
import de.elamx.core.NotesLabel;
import de.elamx.utilities.ResultTable;
import de.elamx.utilities.ResultTable.Cell;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import org.openide.util.NbBundle;

/** Weitere Lasten des Rohres und ihr Ergebnis. Zugeklappt, solange es ein einfacher Drucktank ist. */
final class TubePanel extends JPanel {

    private final JToggleButton toggle = new JToggleButton();
    private final JPanel content = new JPanel(new BorderLayout());
    private final JLabel critical = FormPanel.createValueLabel();
    private final JLabel strength = FormPanel.createValueLabel();
    private final JLabel buckling = FormPanel.createValueLabel();
    private final JLabel ea = FormPanel.createValueLabel();
    private final JLabel ei = FormPanel.createValueLabel();
    private final JLabel gj = FormPanel.createValueLabel();
    private final JLabel twist = FormPanel.createValueLabel();
    private final NotesLabel notes = new NotesLabel(430);
    private final ResultTable shares = new ResultTable(4, text("share"), text("present"), text("classic"), text("gamma"), text("allowable"), text("ratio"), text("waves"));

    TubePanel(PressureVesselInput input) {
        super(new BorderLayout());
        TubeInput tube = input.getTube();
        toggle.setName("tube");
        toggle.setToolTipText(text("toggle.tip"));
        toggle.addActionListener(e -> showContent(toggle.isSelected()));
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEADING));
        header.add(toggle);
        add(header, BorderLayout.PAGE_START);
        add(content, BorderLayout.CENTER);

        InputForm<TubeQuantity> form = new InputForm<>(TubePanel.class, tube, TubeQuantity.class);
        form.setBorder(BorderFactory.createTitledBorder(text("input")));
        form.add(TubeQuantity.AXIAL_FORCE, TubeQuantity.BENDING_MOMENT, TubeQuantity.TORQUE, TubeQuantity.LENGTH);
        JCheckBox endCaps = new JCheckBox(text("endCaps"), tube.isEndCaps());
        endCaps.setName("endCaps");
        endCaps.setToolTipText(text("endCaps.tip"));
        endCaps.addActionListener(e -> tube.setEndCaps(endCaps.isSelected()));
        form.addWide(endCaps);
        form.arranged();

        FormPanel result = new FormPanel();
        result.setBorder(BorderFactory.createTitledBorder(text("result")));
        add(result, "critical", critical);
        add(result, "strength", strength);
        add(result, "buckling", buckling);
        shares.setName("shares");
        shares.setToolTipText(text("shares.tip"));
        shares.getTableHeader().setToolTipText(text("shares.tip"));
        shares.getColumnModel().getColumn(0).setPreferredWidth(95);
        JScrollPane pane = new JScrollPane(shares);
        shares.setPreferredScrollableViewportSize(new Dimension(470, 4 * shares.getRowHeight()));
        result.addWide(pane);
        result.addWide(notes);
        result.arrange();

        FormPanel info = new FormPanel();
        info.setBorder(BorderFactory.createTitledBorder(text("info")));
        add(info, "ea", ea);
        add(info, "ei", ei);
        add(info, "gj", gj);
        add(info, "twist", twist);
        info.arrange();

        // Jede Gruppe so groß wie ihr Inhalt, oben bündig
        JPanel row = new JPanel(new GridBagLayout());
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.gridy = 0;
        row.add(form, constraints);
        row.add(result, constraints);
        constraints.ipadx = 90;
        row.add(info, constraints);
        content.add(row, BorderLayout.LINE_START);
        boolean open = tube.isUsed() || input.getPressure() < 0.0;
        toggle.setSelected(open);
        showContent(open);
    }

    private void showContent(boolean open) {
        content.setVisible(open);
        toggle.setText((open ? "\u25be " : "\u25b8 ") + text("title"));
        revalidate();
    }

    /** Außendruck braucht eine Beulrechnung, daher ist die Länge dann zu sehen. */
    void open() {
        toggle.setSelected(true);
        showContent(true);
    }

    private static void add(FormPanel panel, String key, JLabel value) {
        JLabel label = new JLabel(text(key));
        label.setToolTipText(text(key + ".tip"));
        value.setName(key);
        value.setToolTipText(label.getToolTipText());
        panel.addWideRow(label, value);
    }

    static String text(String key) {
        return NbBundle.getMessage(TubePanel.class, "TubePanel." + key);
    }

    private static String format(String format, double value) {
        return Double.isNaN(value) ? "–" : GlobalProperties.getDefault().format(format, value);
    }

    /** Ohne Last ist der Reservefaktor unendlich und nichts maßgebend. */
    private static String formatReserve(double value, String cause) {
        String text = format(GlobalProperties.FORMAT_RESERVE_FACTOR, value);
        return Double.isInfinite(value) ? text : text + " (" + cause + ")";
    }

    /** @param result {@code null}, wenn es keines gibt */
    void show(TubeResult result) {
        List<List<Cell>> rows = new ArrayList<>();
        if (result == null) {
            for (JLabel label : new JLabel[]{critical, strength, buckling, ea, ei, gj, twist}) {
                label.setText(" ");
            }
            notes.show(List.of());
        } else {
            String reserve = GlobalProperties.FORMAT_RESERVE_FACTOR;
            TubeResult.Side side = result.critical();
            String place = result.compression() == null ? text("layer") : side == result.tension() ? text("layerTension") : text("layerCompression");
            strength.setText(formatReserve(side.reserveFactor(), place.replace("{0}", Integer.toString(side.layer()))));
            buckling.setText(format(reserve, result.bucklingReserveFactor()));
            critical.setText(formatReserve(result.reserveFactor(), text(result.isBucklingCritical() ? "isBuckling" : "isStrength")));
            ea.setText(format(GlobalProperties.FORMAT_STIFFNESS, result.ea()));
            ei.setText(format(GlobalProperties.FORMAT_STIFFNESS, result.ei()));
            gj.setText(format(GlobalProperties.FORMAT_STIFFNESS, result.gj()));
            twist.setText(format(GlobalProperties.FORMAT_DOUBLE, Math.toDegrees(result.twist()) * 1000.0));
            notes.show(result.raw().notes());
            double max = result.shares().stream().mapToDouble(TubeResult.Share::ratio).max().orElse(0.0);
            for (TubeResult.Share share : result.shares()) {
                boolean pressure = share.kind() == TubeResult.Kind.PRESSURE;
                String format = pressure ? GlobalProperties.FORMAT_DOUBLE : GlobalProperties.FORMAT_FORCE;
                boolean isCritical = share.ratio() == max;
                rows.add(List.of(new Cell(text("share." + share.kind()), isCritical, false), Cell.of(format(format, share.present())),
                        Cell.of(format(format, share.classic())), Cell.of(format(reserve, share.knockDown())), Cell.of(format(format, share.allowable())),
                        new Cell(GlobalProperties.getDefault().formatUtilization(share.ratio()), isCritical, share.ratio() > 1.0), Cell.of(share.axial() + " × " + share.circumferential())));
            }
        }
        shares.show(rows);
    }
}
