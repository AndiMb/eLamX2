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
import de.elamx.core.Calculation;
import de.elamx.laminate.Laminat;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.swing.AbstractButton;

/**
 * Rechnung hinter dem Rechenknopf eines Fensters. Sie läuft im Hintergrund mit
 * einer Kopie des Laminats. Ändert sich das Laminat oder, als Listener an den
 * Eingaben angemeldet, eine Eingabe, so wird die laufende Rechnung abgebrochen
 * und das Ergebnis verworfen. Alle Aufrufe auf dem EDT.
 */
public final class LaminateCalculation<R> implements CLTRefreshListener, PropertyChangeListener {

    private final Laminat laminat;
    private final CLT_Laminate cltLaminate;
    private final AbstractButton button;
    private final Consumer<? super R> result;

    // Stand der laufenden Rechnung oder des angezeigten Ergebnisses
    private LaminateSnapshot snapshot;
    private Calculation running;

    /**
     * @param button bleibt während der Rechnung gesperrt
     * @param result übernimmt das Ergebnis; {@code null}, wenn es verworfen wird
     */
    @SuppressWarnings("this-escape")
    public LaminateCalculation(Laminat laminat, AbstractButton button, Consumer<? super R> result) {
        this.laminat = laminat;
        this.button = button;
        this.result = result;
        CLT_Laminate existing = laminat.getLookup().lookup(CLT_Laminate.class);
        cltLaminate = existing != null ? existing : new CLT_Laminate(laminat);
        cltLaminate.addCLTRefreshListener(this);
    }

    /**
     * @return das Laminat für die Prüfungen vor dem Rechnen
     */
    public CLT_Laminate getLaminate() {
        return cltLaminate;
    }

    /**
     * @param work die Rechnung, darf nur Kopien der Eingaben benutzen
     */
    public void start(String title, Function<CLT_Laminate, ? extends R> work) {
        if (running != null) {
            return;
        }
        LaminateSnapshot actual = new LaminateSnapshot(laminat);
        snapshot = actual;
        button.setEnabled(false);
        running = Calculation.<R>start(title, () -> work.apply(actual.getLaminate()), result, () -> {
            running = null;
            button.setEnabled(true);
        });
    }

    @Override
    public void refreshed() {
        if (snapshot != null && !snapshot.matches(laminat)) {
            discard();
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        discard();
    }

    private void discard() {
        if (snapshot == null) {
            return;
        }
        snapshot = null;
        if (running != null) {
            running.cancel();
        }
        result.accept(null);
    }

    /** Beim Schließen des Fensters: bricht ab und verwirft das Ergebnis. */
    public void close() {
        cltLaminate.removeCLTRefreshListener(this);
        discard();
    }
}
