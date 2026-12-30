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
package de.elamx.clt.cutoutui;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.calculation.InputCheck;
import de.elamx.clt.calculation.LaminateSnapshot;
import de.elamx.clt.cutout.CutoutInput;
import de.elamx.clt.cutout.NotchInput;
import de.elamx.clt.cutout.NotchQuantity;
import de.elamx.clt.cutout.NotchStrength;
import de.elamx.core.GlobalProperties;
import de.elamx.core.InputForm;
import java.awt.BorderLayout;
import java.util.function.ToDoubleFunction;
import javax.swing.JButton;
import javax.swing.JFormattedTextField;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;
import org.openide.util.NbBundle;

/** Eingabe zur Kerbfestigkeit. Ohne Festigkeit des ungekerbten Laminats wird sie nicht berechnet. */
final class NotchPanel extends JPanel {

    private final CutoutModuleData data;
    private final CutoutInput input;
    private final JFormattedTextField measured = new JFormattedTextField(new DefaultFormatterFactory(
            new NumberFormatter(GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_YIELDSTRESS))));

    NotchPanel(CutoutModuleData data) {
        super(new BorderLayout());
        this.data = data;
        input = data.getCutoutInput();
        NotchInput notch = input.getNotch();
        InputForm<NotchQuantity> form = new InputForm<>(NotchPanel.class, notch, NotchQuantity.class);
        form.add("notchMethod", form.choice("notchMethod", NotchInput.Method.values(), notch.getMethod(), notch::setMethod));
        form.add(NotchQuantity.STRENGTH);
        form.addWide(button("firstPly", laminate -> NotchStrength.getFirstPlyFailureStress(laminate, input.getNXX() < 0.0), NotchQuantity.STRENGTH));
        form.add(NotchQuantity.DISTANCE, NotchQuantity.WIDTH);
        measured.setHorizontalAlignment(SwingConstants.RIGHT);
        form.add("measured", measured);
        form.addWide(button("calibrate", laminate -> NotchStrength.calibrateDistance(laminate, input, getMeasured()), NotchQuantity.DISTANCE));
        add(form.arranged(), BorderLayout.CENTER);
    }

    private double getMeasured() {
        return measured.getValue() == null ? Double.NaN : Math.abs(((Number) measured.getValue()).doubleValue());
    }

    /** Knopf, der einen Wert berechnet und einträgt */
    private JButton button(String key, ToDoubleFunction<CLT_Laminate> function, NotchQuantity target) {
        JButton button = new JButton(text(key));
        button.setName(key);
        button.setToolTipText(text(key + ".tip"));
        button.addActionListener(e -> {
            CLT_Laminate laminate = new LaminateSnapshot(data.getLaminat()).getLaminate();
            if (!InputCheck.checkLaminate(laminate, false)) {
                return;
            }
            try {
                input.getNotch().set(target, function.applyAsDouble(laminate));
            } catch (ArithmeticException ex) {
                InputCheck.reject(ex.getLocalizedMessage());
            }
        });
        return button;
    }

    private static String text(String key) {
        return NbBundle.getMessage(NotchPanel.class, "NotchPanel." + key);
    }
}
