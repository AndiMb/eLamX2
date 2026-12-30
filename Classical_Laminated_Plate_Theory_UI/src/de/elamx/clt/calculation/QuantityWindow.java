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
import de.elamx.core.ControlColumn;
import de.elamx.core.QuantityInput;
import de.elamx.core.RawResult;
import de.elamx.core.SnapshotService;
import java.awt.BorderLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JButton;
import javax.swing.JComponent;
import org.openide.util.NbBundle;
import org.openide.windows.TopComponent;

/**
 * Fenster einer Berechnung mit {@link QuantityModuleData}: in der Mitte Diagramm oder Skizze, rechts Eingabe, Knopf, Ergebnis und
 * Info. Jede Änderung an Eingabe oder Laminat verwirft das Ergebnis.
 */
public abstract class QuantityWindow<I extends QuantityInput<?>, R> extends TopComponent implements PropertyChangeListener {

    private final QuantityModuleData<I, R> data;
    private final ModuleWindow moduleWindow;
    private final LaminateCalculation<R> calculation;
    private final List<? extends Consumer<R>> views;

    /**
     * @param views zeigen das Ergebnis, {@code null}, wenn es keines gibt; die Teile der Bedienspalte darunter in ihrer Reihenfolge
     */
    @SuppressWarnings("this-escape")
    protected QuantityWindow(QuantityModuleData<I, R> data, JComponent center, SnapshotService snapshot, JComponent input, List<? extends Consumer<R>> views) {
        this.data = data;
        this.views = views;
        setLayout(new BorderLayout());
        add(center, BorderLayout.CENTER);
        JButton button = new JButton(NbBundle.getMessage(QuantityWindow.class, "QuantityWindow.calculate"));
        button.setName("calculate");
        JComponent[] column = new JComponent[views.size() + 2];
        column[0] = input;
        column[1] = button;
        int size = 2;
        for (Consumer<R> view : views) {
            if (view != center) {
                column[size++] = (JComponent) view;
            }
        }
        add(ControlColumn.create(Arrays.copyOf(column, size)), BorderLayout.EAST);

        moduleWindow = new ModuleWindow(this, data, RawResult.export(() -> data.getRaw(data.getResult())), snapshot);
        associateLookup(moduleWindow.getLookup());
        calculation = new LaminateCalculation<>(data.getLaminat(), button, data::setResult);
        data.addPropertyChangeListener(ModuleWindow.PROP_RESULT, this);
        data.getInput().addPropertyChangeListener(calculation);
        button.addActionListener(e -> calculate());
        views.forEach(view -> view.accept(data.getResult()));
    }

    private void calculate() {
        if (!InputCheck.checkLaminate(calculation.getLaminate(), false)) {
            return;
        }
        String uuid = data.getSecondLaminate();
        CLT_Laminate second;
        try {
            second = uuid == null ? null : SecondLaminate.resolve(uuid);
        } catch (ArithmeticException ex) {
            InputCheck.reject(ex.getLocalizedMessage());
            return;
        }
        CLT_Laminate other = second;
        I input = data.copyInput();
        calculation.start(getToolTipText(), laminate -> data.calculate(laminate, other == null ? laminate : other, input));
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        views.forEach(view -> view.accept(data.getResult()));
    }

    /** Beim Schließen, damit die Eingabe ihre Listener abmeldet */
    protected abstract void cleanup();

    @Override
    public void componentClosed() {
        moduleWindow.close();
        data.getInput().removePropertyChangeListener(calculation);
        calculation.close();
        data.removePropertyChangeListener(ModuleWindow.PROP_RESULT, this);
        cleanup();
    }

    @Override
    public int getPersistenceType() {
        return TopComponent.PERSISTENCE_NEVER;
    }
}
