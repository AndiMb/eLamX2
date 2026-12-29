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
import de.elamx.sandwich.Quantity;
import de.elamx.sandwich.SandwichInput;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.DecimalFormat;
import javax.swing.JFormattedTextField;
import javax.swing.SwingConstants;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;
import org.openide.util.WeakListeners;

/** Eingabefeld für einen Zahlenwert. Unzulässige Werte weist es zurück. */
final class QuantityField extends JFormattedTextField implements PropertyChangeListener {

    private final SandwichInput input;
    private final Quantity quantity;

    @SuppressWarnings("this-escape")
    QuantityField(SandwichInput input, Quantity quantity) {
        this.input = input;
        this.quantity = quantity;
        setFormatterFactory(new DefaultFormatterFactory(new NumberFormatter(getFormat(quantity))));
        setColumns(8);
        setHorizontalAlignment(SwingConstants.RIGHT);
        setName(quantity.name());
        setValue(input.get(quantity));
        addPropertyChangeListener("value", evt -> accept());
        // Eine Vorlage für den Kern ändert die Werte von außen
        input.addPropertyChangeListener(WeakListeners.propertyChange(this, input));
    }

    static DecimalFormat getFormat(Quantity quantity) {
        return GlobalProperties.getDefault().getFormat(switch (quantity) {
            case CORE_ANGLE -> GlobalProperties.FORMAT_ANGLE;
            case PRESSURE, CORE_TENSION, CORE_COMPRESSION, CORE_SHEAR_L, CORE_SHEAR_W -> GlobalProperties.FORMAT_DOUBLE;
            case NX, NY, NXY, FORCE -> GlobalProperties.FORMAT_FORCE;
            case CORE_EL, CORE_EW, CORE_ET, CORE_GLW, CORE_GLT, CORE_GWT -> GlobalProperties.FORMAT_STIFFNESS;
            case CORE_NULW -> GlobalProperties.FORMAT_POISSONRATIO;
            case CORE_DENSITY -> GlobalProperties.FORMAT_DENSITY;
            default -> GlobalProperties.FORMAT_THICKNESS;
        });
    }

    private void accept() {
        double value = ((Number) getValue()).doubleValue();
        if (value == input.get(quantity)) {
            return;
        }
        if (quantity.isAllowed(value)) {
            input.set(quantity, value);
        } else {
            setValue(input.get(quantity));
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (quantity.name().equals(evt.getPropertyName())) {
            setValue(evt.getNewValue());
        }
    }
}
