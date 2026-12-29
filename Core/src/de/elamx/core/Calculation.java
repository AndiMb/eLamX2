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

import java.awt.EventQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.netbeans.api.progress.ProgressHandle;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.util.Exceptions;
import org.openide.util.RequestProcessor;

/**
 * Eine Rechnung im Hintergrund mit Fortschrittsanzeige und Abbruch.
 * Rückmeldungen kommen immer auf dem EDT, das Ende genau einmal: nach Erfolg,
 * Fehler und Abbruch. So bleibt kein Knopf gesperrt. Eine {@link ArithmeticException}
 * bedeutet, dass die Aufgabe keine Lösung hat; der Nutzer liest ihren Text.
 *
 * Die Rechnung darf nur mit Kopien der Eingaben arbeiten. Bricht der Nutzer ab,
 * wird ihr Thread unterbrochen; lange Schleifen fragen
 * {@link Thread#isInterrupted()} ab und werfen {@link CancellationException}.
 */
public final class Calculation {

    private static final Logger LOG = Logger.getLogger(Calculation.class.getName());
    private static final RequestProcessor PROCESSOR = new RequestProcessor("eLamX", Math.max(2, Runtime.getRuntime().availableProcessors()), true);

    private final ProgressHandle progress;
    private final Runnable onFinished;
    private RequestProcessor.Task task;
    private boolean finished;

    private Calculation(String title, Runnable onFinished) {
        this.progress = ProgressHandle.createSystemHandle(title, this::cancelFromProgress);
        this.onFinished = onFinished;
    }

    /**
     * Startet eine Rechnung. Aufruf auf dem EDT.
     *
     * @param title Text der Fortschrittsanzeige
     * @param work die Rechnung, läuft im Hintergrund
     * @param onResult übernimmt das Ergebnis, nicht nach Fehler oder Abbruch
     * @param onFinished gibt die Oberfläche wieder frei, läuft vor
     * {@code onResult} und immer genau einmal
     */
    public static <T> Calculation start(String title, Callable<T> work, Consumer<? super T> onResult, Runnable onFinished) {
        Calculation calculation = new Calculation(title, onFinished);
        calculation.progress.start();
        calculation.task = PROCESSOR.post(() -> calculation.run(work, onResult));
        return calculation;
    }

    private <T> void run(Callable<T> work, Consumer<? super T> onResult) {
        try {
            T result = work.call();
            EventQueue.invokeLater(() -> {
                if (finish()) {
                    onResult.accept(result);
                }
            });
        } catch (CancellationException | InterruptedException ex) {
            EventQueue.invokeLater(this::finish);
        } catch (ArithmeticException ex) {
            // Aufgabe ohne Lösung, etwa eine nicht gelagerte Platte: kein Programmfehler
            LOG.log(Level.INFO, null, ex);
            EventQueue.invokeLater(() -> {
                if (finish()) {
                    DialogDisplayer.getDefault().notifyLater(new NotifyDescriptor.Message(ex.getLocalizedMessage(), NotifyDescriptor.ERROR_MESSAGE));
                }
            });
        } catch (Exception | Error ex) {
            EventQueue.invokeLater(() -> {
                if (finish()) {
                    Exceptions.printStackTrace(ex);
                }
            });
        }
    }

    /** Bricht die Rechnung ab und gibt die Oberfläche sofort frei. Aufruf auf dem EDT. */
    public void cancel() {
        if (finish()) {
            task.cancel();
        }
    }

    private boolean cancelFromProgress() {
        EventQueue.invokeLater(this::cancel);
        return true;
    }

    /** @return {@code false}, wenn die Rechnung schon beendet oder abgebrochen war */
    private boolean finish() {
        if (finished) {
            return false;
        }
        finished = true;
        progress.finish();
        onFinished.run();
        return true;
    }
}
