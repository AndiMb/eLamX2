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
package de.elamx.core;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.text.ParseException;
import javax.swing.JFormattedTextField;
import javax.swing.SwingConstants;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;
import org.openide.util.WeakListeners;

/** Eingabefeld für einen Zahlenwert. Unzulässige Werte weist es zurück, ein leeres Feld heißt „nicht angegeben“. */
public final class QuantityField<Q extends Enum<Q> & InputQuantity> extends JFormattedTextField implements PropertyChangeListener {

    private final QuantityInput<Q> input;
    private final Q quantity;

    @SuppressWarnings("this-escape")
    public QuantityField(QuantityInput<Q> input, Q quantity) {
        this.input = input;
        this.quantity = quantity;
        setFormatterFactory(new DefaultFormatterFactory(new Formatter(quantity)));
        setColumns(8);
        setHorizontalAlignment(SwingConstants.RIGHT);
        setName(quantity.name());
        show(input.get(quantity));
        addPropertyChangeListener("value", evt -> accept());
        input.addPropertyChangeListener(WeakListeners.propertyChange(this, input));
    }

    private static final class Formatter extends NumberFormatter {

        private final boolean optional;

        Formatter(InputQuantity quantity) {
            super(GlobalProperties.getDefault().getFormat(quantity.getFormat()));
            optional = quantity.isOptional();
        }

        @Override
        public Object stringToValue(String text) throws ParseException {
            return optional && text != null && text.isBlank() ? null : super.stringToValue(text);
        }

        @Override
        public String valueToString(Object value) throws ParseException {
            return value == null ? "" : super.valueToString(value);
        }
    }

    private void show(double value) {
        setValue(Double.isNaN(value) ? null : value);
    }

    private void accept() {
        double value = getValue() == null ? Double.NaN : ((Number) getValue()).doubleValue();
        double old = input.get(quantity);
        if (Double.compare(value, old) == 0) {
            return;
        }
        if (Double.isNaN(value) ? quantity.isOptional() : quantity.isAllowed(value)) {
            input.set(quantity, value);
        } else {
            show(old);
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (quantity.name().equals(evt.getPropertyName())) {
            show(input.get(quantity));
        }
    }
}
