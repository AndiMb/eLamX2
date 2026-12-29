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

import de.elamx.core.RawDataExportService;
import de.elamx.laminate.ELamXObject;
import de.elamx.laminate.modules.eLamXModuleData;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import org.openide.util.Lookup;
import org.openide.util.LookupEvent;
import org.openide.util.LookupListener;
import org.openide.util.lookup.AbstractLookup;
import org.openide.util.lookup.InstanceContent;
import org.openide.windows.TopComponent;

/**
 * Bindet das Fenster einer Berechnung an ihre Daten: Titel, Lookup und Schließen,
 * sobald die Berechnung aus dem Laminat gelöscht wird.
 */
public final class ModuleWindow implements PropertyChangeListener, LookupListener {

    /** So melden alle Berechnungen ihr Ergebnis. */
    public static final String PROP_RESULT = "PROP_RESULT";

    private final TopComponent window;
    private final eLamXModuleData data;
    private final RawDataExportService export;
    private final InstanceContent content = new InstanceContent();
    private final Lookup lookup = new AbstractLookup(content);
    private final Lookup.Result<? extends eLamXModuleData> modules;

    /**
     * @param export steht nur zur Verfügung, solange es ein Ergebnis gibt
     * @param services weitere Dienste für den Lookup des Fensters
     */
    @SuppressWarnings("this-escape")
    public ModuleWindow(TopComponent window, eLamXModuleData data, RawDataExportService export, Object... services) {
        this.window = window;
        this.data = data;
        this.export = export;
        content.add(data);
        content.add(data.getLaminat());
        for (Object service : services) {
            content.add(service);
        }
        updateName();
        data.addPropertyChangeListener(this);
        data.getLaminat().addPropertyChangeListener(this);
        modules = data.getLaminat().getLookup().lookupResult(data.getClass());
        modules.addLookupListener(this);
        // Meldungen gibt es erst nach der ersten Abfrage
        modules.allInstances();
    }

    public Lookup getLookup() {
        return lookup;
    }

    private void updateName() {
        window.setName(data.getName() + " - " + data.getLaminat().getName());
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (evt.getSource() == data && PROP_RESULT.equals(evt.getPropertyName())) {
            if (evt.getNewValue() == null) {
                content.remove(export);
            } else {
                content.add(export);
            }
        } else if (eLamXModuleData.PROP_NAME.equals(evt.getPropertyName()) || ELamXObject.PROP_NAME.equals(evt.getPropertyName())) {
            updateName();
        }
    }

    @Override
    public void resultChanged(LookupEvent ev) {
        if (!modules.allInstances().contains(data)) {
            window.close();
        }
    }

    /** Beim Schließen des Fensters. */
    public void close() {
        data.removePropertyChangeListener(this);
        data.getLaminat().removePropertyChangeListener(this);
        modules.removeLookupListener(this);
    }
}
