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

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Eingabe aus Zahlenwerten. Änderungen meldet sie unter dem Namen der Größe. */
public abstract class QuantityInput<Q extends Enum<Q> & InputQuantity> {

    private final Class<Q> type;
    private final Map<Q, Double> values;
    @SuppressWarnings("this-escape")
    private final PropertyChangeSupport support = new PropertyChangeSupport(this);

    protected QuantityInput(Class<Q> type) {
        this.type = type;
        values = new EnumMap<>(type);
        for (Q quantity : type.getEnumConstants()) {
            values.put(quantity, quantity.getDefault());
        }
    }

    public final List<Q> getQuantities() {
        return List.of(type.getEnumConstants());
    }

    /** @return Wert; {@code NaN}, wenn er nicht angegeben ist */
    public final double get(Q quantity) {
        return values.get(quantity);
    }

    public final boolean isGiven(Q quantity) {
        return !Double.isNaN(get(quantity));
    }

    /** @throws IllegalArgumentException wenn der Wert unzulässig ist */
    public final void set(Q quantity, double value) {
        if (Double.isNaN(value) ? !quantity.isOptional() : !quantity.isAllowed(value)) {
            throw new IllegalArgumentException(quantity + " = " + value);
        }
        Double old = values.put(quantity, value);
        support.firePropertyChange(quantity.name(), old, (Double) value);
    }

    /** @return angegebene Werte als Rohdaten, Kennung aus dem Vorsatz und dem Element der Projektdatei */
    public final List<RawQuantity> toRaw(String prefix) {
        return getQuantities().stream().filter(this::isGiven).map(q -> RawQuantity.of(prefix + ".input." + q.getTag(), q.getUnit(), get(q))).toList();
    }

    protected final void copyValuesTo(QuantityInput<Q> copy) {
        copy.values.putAll(values);
    }

    /** Meldet, dass sich etwas geändert hat, auf das die Eingabe nur verweist. */
    public final void invalidate() {
        support.firePropertyChange("REFERENCE", null, null);
    }

    protected final void fire(String property, Object oldValue, Object newValue) {
        support.firePropertyChange(property, oldValue, newValue);
    }

    public final void addPropertyChangeListener(PropertyChangeListener listener) {
        support.addPropertyChangeListener(listener);
    }

    public final void removePropertyChangeListener(PropertyChangeListener listener) {
        support.removePropertyChangeListener(listener);
    }
}
