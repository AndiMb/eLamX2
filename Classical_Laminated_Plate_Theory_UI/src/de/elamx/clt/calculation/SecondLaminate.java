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
package de.elamx.clt.calculation;

import de.elamx.clt.CLTRefreshListener;
import de.elamx.clt.CLT_Laminate;
import de.elamx.laminate.ELamXObject;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.EventQueue;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Collection;
import java.util.Comparator;
import java.util.function.Consumer;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JList;
import org.openide.util.Lookup;
import org.openide.util.LookupEvent;
import org.openide.util.LookupListener;
import org.openide.util.NbBundle;

/**
 * Auswahl eines weiteren Laminats des Projekts für Berechnungen mit zwei Laminaten. Gemerkt wird seine UUID; {@code null} steht
 * für dasselbe Laminat. Fehlt das gemerkte Laminat, bleibt der Verweis erhalten und wird als fehlend angezeigt.
 */
public final class SecondLaminate extends JComboBox<String> implements LookupListener, PropertyChangeListener, CLTRefreshListener {

    private static final String SAME = "";

    private final Laminat own;
    private final Runnable onChange;
    private final Lookup.Result<Laminat> laminates = eLamXLookup.getDefault().lookupResult(Laminat.class);
    private String uuid;
    private CLT_Laminate watched;
    private LaminateSnapshot snapshot;
    private boolean updating;

    /**
     * @param uuid gemerktes Laminat oder {@code null}
     * @param onSelect übernimmt eine neue Auswahl des Nutzers
     * @param onChange läuft, wenn sich das gewählte Laminat selbst ändert, fehlt oder wieder da ist
     */
    @SuppressWarnings("this-escape")
    public SecondLaminate(Laminat own, String uuid, Consumer<String> onSelect, Runnable onChange) {
        this.own = own;
        this.uuid = uuid;
        this.onChange = onChange;
        setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected, boolean focus) {
                return super.getListCellRendererComponent(list, getDisplayText((String) value), index, selected, focus);
            }
        });
        update();
        // Lange Namen sollen die Bedienspalte nicht verbreitern
        setPreferredSize(new Dimension(120, getPreferredSize().height));
        addActionListener(e -> {
            if (!updating) {
                String selected = (String) getSelectedItem();
                this.uuid = SAME.equals(selected) ? null : selected;
                watch();
                onSelect.accept(this.uuid);
            }
        });
        laminates.addLookupListener(this);
        eLamXLookup.getDefault().addPropertyChangeListener(this);
    }

    /** @return das Laminat des Projekts mit dieser UUID oder {@code null} */
    public static Laminat find(String uuid) {
        for (Laminat laminate : eLamXLookup.getDefault().lookupAll(Laminat.class)) {
            if (laminate.getUUID().equals(uuid)) {
                return laminate;
            }
        }
        return null;
    }

    /**
     * @return Laminat zum Rechnen
     * @throws ArithmeticException mit Meldung, wenn es fehlt oder leer ist
     */
    public static CLT_Laminate resolve(String uuid) {
        Laminat laminate = find(uuid);
        if (laminate == null) {
            throw new ArithmeticException(NbBundle.getMessage(SecondLaminate.class, "SecondLaminate.missing.error"));
        }
        if (laminate.getAllLayers().isEmpty()) {
            throw new ArithmeticException(NbBundle.getMessage(SecondLaminate.class, "SecondLaminate.empty.error", laminate.getName()));
        }
        return new LaminateSnapshot(laminate).getLaminate();
    }

    private static String getDisplayText(String value) {
        if (value == null || SAME.equals(value)) {
            return NbBundle.getMessage(SecondLaminate.class, "SecondLaminate.same");
        }
        Laminat laminate = find(value);
        return laminate == null ? NbBundle.getMessage(SecondLaminate.class, "SecondLaminate.missing") : laminate.getName();
    }

    private void update() {
        updating = true;
        try {
            Collection<? extends Laminat> all = laminates.allInstances();
            DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>(new String[]{SAME});
            if (uuid != null && find(uuid) == null) {
                model.addElement(uuid);
            }
            all.stream().filter(laminate -> laminate != own).sorted(Comparator.comparing(Laminat::getName, String.CASE_INSENSITIVE_ORDER))
                    .forEach(laminate -> model.addElement(laminate.getUUID()));
            setModel(model);
            setSelectedItem(uuid == null ? SAME : uuid);
        } finally {
            updating = false;
        }
        watch();
    }

    private void watch() {
        if (watched != null) {
            watched.removeCLTRefreshListener(this);
            watched = null;
            snapshot = null;
        }
        Laminat laminate = uuid == null ? null : find(uuid);
        if (laminate != null) {
            CLT_Laminate existing = laminate.getLookup().lookup(CLT_Laminate.class);
            watched = existing != null ? existing : new CLT_Laminate(laminate);
            watched.addCLTRefreshListener(this);
            snapshot = new LaminateSnapshot(laminate);
        }
    }

    @Override
    public void refreshed() {
        Laminat laminate = uuid == null ? null : find(uuid);
        if (laminate != null && snapshot != null && !snapshot.matches(laminate)) {
            // Das Laminat verteilt gerade seine Änderung, dabei darf keine Kopie entstehen
            snapshot = null;
            EventQueue.invokeLater(() -> {
                if (watched != null) {
                    watch();
                }
            });
            onChange.run();
        }
    }

    @Override
    public void resultChanged(LookupEvent ev) {
        boolean known = watched != null;
        update();
        if (uuid != null && known != (watched != null)) {
            onChange.run();
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getSource() instanceof Laminat && ELamXObject.PROP_NAME.equals(evt.getPropertyName())) {
            repaint();
        }
    }

    /** Beim Schließen des Fensters. */
    public void cleanup() {
        laminates.removeLookupListener(this);
        eLamXLookup.getDefault().removePropertyChangeListener(this);
        if (watched != null) {
            watched.removeCLTRefreshListener(this);
            watched = null;
        }
    }
}
