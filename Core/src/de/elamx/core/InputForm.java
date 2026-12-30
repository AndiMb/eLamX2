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

import java.awt.Component;
import java.awt.Dimension;
import java.util.EnumMap;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import org.openide.util.NbBundle;

/**
 * Eingabefeld der Bedienspalte für die Werte einer {@link QuantityInput}. Die Beschriftungen kommen aus dem Bundle des Fensters:
 * {@code InputPanel.<Name>}, dazu wahlweise {@code InputPanel.<Name>.tip}; der Hinweis nennt außerdem die Einheit.
 */
public final class InputForm<Q extends Enum<Q> & InputQuantity> extends FormPanel {

    private final ResourceBundle bundle;
    private final QuantityInput<Q> input;
    private final Map<Q, QuantityField<Q>> fields;

    /** @param window Klasse aus dem Paket, in dem das Bundle liegt */
    public InputForm(Class<?> window, QuantityInput<Q> input, Class<Q> type) {
        this.bundle = NbBundle.getBundle(window);
        this.input = input;
        fields = new EnumMap<>(type);
    }

    /** Fügt Zahlenfelder an, je Größe eine Zeile. */
    @SafeVarargs
    public final InputForm<Q> add(Q... quantities) {
        for (Q quantity : quantities) {
            QuantityField<Q> field = new QuantityField<>(input, quantity);
            fields.put(quantity, field);
            addRow(label(quantity.name(), quantity.getUnit(), field), field);
        }
        return this;
    }

    /** Auswahl oder Feld mit dem Namen {@code key}; es füllt den Platz, verbreitert die Spalte aber nicht. */
    public InputForm<Q> add(String key, JComponent component) {
        component.setName(key);
        component.setPreferredSize(new Dimension(120, component.getPreferredSize().height));
        addWideRow(label(key, "", component), component);
        return this;
    }

    private JLabel label(String key, String unit, JComponent field) {
        JLabel label = new JLabel(bundle.getString("InputPanel." + key));
        label.setLabelFor(field);
        String tip = bundle.containsKey("InputPanel." + key + ".tip") ? bundle.getString("InputPanel." + key + ".tip") : "";
        String text = tip.isEmpty() ? unit : unit.isEmpty() ? tip : tip + " [" + unit + "]";
        label.setToolTipText(text.isEmpty() ? null : text);
        field.setToolTipText(label.getToolTipText());
        // Die Beschriftung wird mit dem Feld grau
        field.addPropertyChangeListener("enabled", evt -> label.setEnabled(field.isEnabled()));
        return label;
    }

    /** Sperrt das Feld einer Größe, die gerade keine Rolle spielt. */
    public void setUsed(Q quantity, boolean used) {
        fields.get(quantity).setEnabled(used);
    }

    public InputForm<Q> arranged() {
        arrange();
        return this;
    }

    /** @return Auswahl mit übersetzten Einträgen {@code InputPanel.<key>.<Name>} */
    public <T extends Enum<T>> JComboBox<T> choice(String key, T[] values, T selected, Consumer<T> action) {
        return choice(values, selected, value -> bundle.getString("InputPanel." + key + "." + value.name()), action);
    }

    public static <T> JComboBox<T> choice(T[] values, T selected, Function<T, String> name, Consumer<T> action) {
        JComboBox<T> box = new JComboBox<>(values);
        box.setRenderer(new DefaultListCellRenderer() {
            @Override
            @SuppressWarnings("unchecked")
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean focus) {
                return super.getListCellRendererComponent(list, value == null ? "" : name.apply((T) value), index, isSelected, focus);
            }
        });
        box.setSelectedItem(selected);
        box.addActionListener(e -> action.accept(box.getItemAt(box.getSelectedIndex())));
        return box;
    }
}
