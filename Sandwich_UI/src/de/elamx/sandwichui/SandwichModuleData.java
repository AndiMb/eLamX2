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

import de.elamx.laminate.ELamXObject;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.sandwich.SandwichInput;
import de.elamx.sandwich.SandwichResult;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Collection;
import java.util.UUID;
import org.openide.util.Lookup;
import org.openide.util.LookupEvent;
import org.openide.util.LookupListener;
import org.openide.util.NbBundle;
import org.openide.util.WeakListeners;

/** Sandwich im Projekt: Eingabe, Verweise auf die Laminate der Deckschichten und das letzte Ergebnis. */
public final class SandwichModuleData extends ELamXObject implements PropertyChangeListener, LookupListener {

    /** Eingabe oder Laminate haben sich geändert, ein Ergebnis gilt nicht mehr */
    public static final String PROP_INPUT = "PROP_INPUT";
    public static final String PROP_RESULT = "PROP_RESULT";

    private final SandwichInput input;
    private final Lookup.Result<Laminat> laminates;
    private Laminat upperLaminate;
    private Laminat lowerLaminate;
    private boolean mirrored = true;
    private PropertyChangeListener upperListener;
    private PropertyChangeListener lowerListener;
    private Faces faces;
    private SandwichResult result;

    /**
     * @param upperLaminate obere Deckschicht, {@code null}, wenn noch keine gewählt ist
     */
    @SuppressWarnings("this-escape")
    public SandwichModuleData(SandwichInput input, Laminat upperLaminate) {
        super(UUID.randomUUID().toString(), NbBundle.getMessage(SandwichModuleData.class, "SandwichModuleData.name"), false);
        this.input = input;
        input.addPropertyChangeListener(evt -> inputChanged());
        laminates = eLamXLookup.getDefault().lookupResult(Laminat.class);
        laminates.addLookupListener(WeakListeners.create(LookupListener.class, this, laminates));
        laminates.allInstances();
        setUpperLaminate(upperLaminate);
    }

    /** @return Kopie mit denselben Laminaten, ohne Ergebnis */
    public SandwichModuleData copy() {
        SandwichModuleData copy = new SandwichModuleData(input.copy(), upperLaminate);
        copy.setLowerLaminate(lowerLaminate);
        copy.setMirrored(mirrored);
        copy.setName(getName());
        return copy;
    }

    public SandwichInput getInput() {
        return input;
    }

    public Laminat getUpperLaminate() {
        return upperLaminate;
    }

    public void setUpperLaminate(Laminat laminate) {
        if (laminate != upperLaminate) {
            upperListener = observe(upperLaminate, upperListener, laminate);
            upperLaminate = laminate;
            inputChanged();
        }
    }

    /** @return eigenes Laminat der unteren Deckschicht, {@code null}, wenn keines gewählt ist */
    public Laminat getLowerLaminate() {
        return lowerLaminate;
    }

    public void setLowerLaminate(Laminat laminate) {
        if (laminate != lowerLaminate) {
            lowerListener = observe(lowerLaminate, lowerListener, laminate);
            lowerLaminate = laminate;
            inputChanged();
        }
    }

    /** @return ob die untere Deckschicht die gespiegelte obere ist */
    public boolean isMirrored() {
        return mirrored;
    }

    public void setMirrored(boolean mirrored) {
        if (mirrored != this.mirrored) {
            this.mirrored = mirrored;
            inputChanged();
        }
    }

    /** @return ob alle nötigen Laminate gewählt sind */
    public boolean isComplete() {
        return upperLaminate != null && (mirrored || lowerLaminate != null);
    }

    private PropertyChangeListener observe(Laminat old, PropertyChangeListener listener, Laminat laminate) {
        if (old != null) {
            old.removePropertyChangeListener(listener);
        }
        if (laminate == null) {
            return null;
        }
        // Das Laminat soll ein gelöschtes Sandwich nicht festhalten
        PropertyChangeListener weak = WeakListeners.propertyChange(this, laminate);
        laminate.addPropertyChangeListener(weak);
        return weak;
    }

    /** Merkt sich den Stand der Deckschichten; ändert er sich, verfällt das Ergebnis. */
    Faces startCalculation() {
        faces = Faces.of(this);
        return faces;
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        // Ein neuer Name ändert nichts am Ergebnis
        if (faces != null && !faces.matches(this)) {
            inputChanged();
        }
    }

    @Override
    public void resultChanged(LookupEvent ev) {
        Collection<? extends Laminat> all = laminates.allInstances();
        if (eLamXLookup.getDefault().lookupAll(SandwichModuleData.class).contains(this)) {
            if (upperLaminate != null && !all.contains(upperLaminate)) {
                setUpperLaminate(null);
            }
            if (lowerLaminate != null && !all.contains(lowerLaminate)) {
                setLowerLaminate(null);
            }
        }
    }

    private void inputChanged() {
        faces = null;
        setResult(null);
        firePropertyChange(PROP_INPUT, null, input);
    }

    public SandwichResult getResult() {
        return result;
    }

    public void setResult(SandwichResult result) {
        SandwichResult old = this.result;
        this.result = result;
        if (old != result) {
            firePropertyChange(PROP_RESULT, old, result);
        }
    }

    @Override
    public int getUpdatePriority() {
        return 0;
    }
}
