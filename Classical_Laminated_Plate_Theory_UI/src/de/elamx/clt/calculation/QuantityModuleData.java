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

import de.elamx.clt.CLT_Laminate;
import de.elamx.core.QuantityInput;
import de.elamx.core.RawResult;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.laminate.modules.eLamXModuleData;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import org.openide.util.WeakListeners;

/**
 * Berechnung an einem Laminat mit einer Eingabe aus Zahlenwerten und einem Ergebnis, das nicht gespeichert wird.
 *
 * @param <I> Eingabe
 * @param <R> Ergebnis
 */
public abstract class QuantityModuleData<I extends QuantityInput<?>, R> extends eLamXModuleData implements PropertyChangeListener {

    private final I input;
    private R result;

    @SuppressWarnings("this-escape")
    protected QuantityModuleData(Laminat laminate, String name, I input) {
        super(laminate, name);
        this.input = input;
        input.addPropertyChangeListener(WeakListeners.propertyChange(this, input));
    }

    public final I getInput() {
        return input;
    }

    /** @return {@code null}, wenn es keines gibt */
    public final R getResult() {
        return result;
    }

    public final void setResult(R result) {
        R old = this.result;
        this.result = result;
        firePropertyChange(ModuleWindow.PROP_RESULT, old, result);
    }

    /** @return Ergebnis mit allen Zwischengrößen */
    public abstract RawResult getRaw(R result);

    /**
     * Rechnet mit einem Stand der Eingabe. Läuft im Hintergrund, darf also nicht auf das Projekt zugreifen.
     *
     * @param second das zweite Laminat, siehe {@link #getSecondLaminate()}
     * @throws ArithmeticException mit Meldung, wenn es keine Lösung gibt
     */
    public abstract R calculate(CLT_Laminate laminate, CLT_Laminate second, I input);

    /** @return Kopie der Eingabe für {@link #calculate} */
    public abstract I copyInput();

    /** @return UUID des zweiten Laminats, das in die Rechnung eingeht, {@code null} für dasselbe Laminat */
    public abstract String getSecondLaminate();

    @Override
    public final void propertyChange(PropertyChangeEvent evt) {
        eLamXLookup.getDefault().setModified(true);
    }
}
