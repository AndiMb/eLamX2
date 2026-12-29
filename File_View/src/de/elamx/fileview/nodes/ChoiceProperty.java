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
package de.elamx.fileview.nodes;

import java.awt.Component;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.beans.PropertyEditor;
import java.beans.PropertyEditorSupport;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import org.openide.explorer.propertysheet.ExPropertyEditor;
import org.openide.explorer.propertysheet.InplaceEditor;
import org.openide.explorer.propertysheet.PropertyEnv;
import org.openide.explorer.propertysheet.PropertyModel;
import org.openide.nodes.PropertySupport;

/**
 * Eigenschaft, deren Wert im Eigenschaftenfenster aus einer nach Namen
 * sortierten Liste gewählt wird.
 *
 * @author Andreas Hauffe
 */
public class ChoiceProperty<T> extends PropertySupport.ReadWrite<T> {

    private final Supplier<? extends T> getter;
    private final Consumer<? super T> setter;
    private final Supplier<? extends Collection<? extends T>> choices;
    private final Function<? super T, String> text;
    private final String emptyText;

    private String htmlName = null;

    private final boolean showHtml = Boolean.getBoolean("nb.useSwingHtmlRendering");

    /**
     * @param choices liefert die Auswahl jedes Mal neu, wenn der Editor geöffnet wird
     * @param text angezeigter Name eines Werts
     * @param emptyText Anzeige, wenn der Wert oder sein Name fehlt
     */
    public ChoiceProperty(String name, Class<T> type, String displayName, String description,
            Supplier<? extends T> getter, Consumer<? super T> setter,
            Supplier<? extends Collection<? extends T>> choices, Function<? super T, String> text, String emptyText) {
        super(name, type, displayName, description);
        this.getter = getter;
        this.setter = setter;
        this.choices = choices;
        this.text = text;
        this.emptyText = emptyText;
    }

    @Override
    public String getDisplayName() {
        return showHtml && htmlName != null ? htmlName : super.getDisplayName();
    }

    @Override
    public String getHtmlDisplayName() {
        return showHtml ? htmlName : null;
    }

    public final void setHtmlName(String htmlName) {
        this.htmlName = htmlName;
    }

    @Override
    public T getValue() {
        return getter.get();
    }

    @Override
    public void setValue(T value) {
        setter.accept(value);
    }

    @Override
    public PropertyEditor getPropertyEditor() {
        return new ChoiceEditor();
    }

    /** @return die Auswahl, nach dem angezeigten Namen sortiert */
    List<T> sortedChoices() {
        List<T> sorted = new ArrayList<>(choices.get());
        sorted.sort(Comparator.comparing(text, String.CASE_INSENSITIVE_ORDER));
        return sorted;
    }

    private class ChoiceEditor extends PropertyEditorSupport implements ExPropertyEditor, InplaceEditor.Factory {

        private InplaceEditor ed = null;

        @Override
        @SuppressWarnings("unchecked")
        public String getAsText() {
            T value = (T) getValue();
            String s = value == null ? null : text.apply(value);
            return s == null ? emptyText : s;
        }

        @Override
        public void setAsText(String s) {
            // Der Wert kommt nur aus der Auswahlliste.
        }

        @Override
        public void attachEnv(PropertyEnv env) {
            env.registerInplaceEditorFactory(this);
        }

        @Override
        public InplaceEditor getInplaceEditor() {
            if (ed == null) {
                ed = new Inplace();
            }
            return ed;
        }
    }

    private class Inplace extends JComboBox<T> implements InplaceEditor {

        private PropertyEditor editor = null;
        private PropertyModel model;
        private final ItemListener myItemList = new MyItemListener();
        private boolean connecting = false;

        @Override
        public void connect(PropertyEditor propertyEditor, PropertyEnv env) {
            connecting = true;
            editor = propertyEditor;
            reset();
            connecting = false;
        }

        @Override
        public JComponent getComponent() {
            return this;
        }

        @Override
        public void clear() {
            editor = null;
            model = null;
        }

        @Override
        public Object getValue() {
            repaint();
            updateUI();
            ((JComponent) getParent()).requestFocus();
            return getSelectedItem();
        }

        @Override
        @SuppressWarnings("unchecked")
        public void setValue(Object object) {
            setSelectedItem(object);
            repaint();
            updateUI();
            setter.accept((T) getSelectedItem());
            ((JComponent) getParent()).requestFocus();
        }

        @Override
        public boolean supportsTextEntry() {
            return true;
        }

        @Override
        public void reset() {
            removeItemListener(myItemList);
            removeAllItems();
            for (T choice : sortedChoices()) {
                addItem(choice);
            }
            Object value = editor.getValue();
            if (value != null) {
                setSelectedItem(value);
            }
            addItemListener(myItemList);
        }

        @Override
        public KeyStroke[] getKeyStrokes() {
            return new KeyStroke[0];
        }

        @Override
        public PropertyEditor getPropertyEditor() {
            return editor;
        }

        @Override
        public PropertyModel getPropertyModel() {
            return model;
        }

        @Override
        public void setPropertyModel(PropertyModel propertyModel) {
            this.model = propertyModel;
        }

        @Override
        public boolean isKnownComponent(Component component) {
            return component == this || isAncestorOf(component);
        }

        /**
         * Overridden to not fire changes is an event is called inside the
         * connect method
         */
        @Override
        public void fireActionEvent() {
            if (connecting || editor == null) {
                return;
            }
            if ("comboBoxEdited".equals(getActionCommand())) {
                setActionCommand(COMMAND_SUCCESS);
            }
            super.fireActionEvent();
        }

        private class MyItemListener implements ItemListener {

            @Override
            public void itemStateChanged(ItemEvent e) {
                if (e.getStateChange() == ItemEvent.SELECTED) {
                    Inplace.this.setActionCommand(InplaceEditor.COMMAND_SUCCESS);
                    Inplace.this.fireActionEvent();
                }
            }
        }
    }
}
