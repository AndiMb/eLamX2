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

import de.elamx.clt.calculation.InputCheck;
import de.elamx.core.Calculation;
import de.elamx.core.RawDataExportService;
import de.elamx.core.SnapshotService;
import de.elamx.laminate.ELamXObject;
import de.elamx.laminate.eLamXLookup;
import de.elamx.sandwich.SandwichCalculator;
import de.elamx.sandwich.SandwichInput;
import de.view3d.View3D;
import java.awt.BorderLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.io.Writer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import org.openide.util.Lookup;
import org.openide.util.LookupEvent;
import org.openide.util.LookupListener;
import org.openide.util.NbBundle;
import org.openide.util.lookup.AbstractLookup;
import org.openide.util.lookup.InstanceContent;
import org.openide.windows.TopComponent;

/** Fenster eines Sandwiches: Eingabe rechts, Struktur in 3D, darunter die Nachweise. */
@TopComponent.Description(
        preferredID = "SandwichTopComponent",
        iconBase = "de/elamx/sandwichui/resources/sandwich.png",
        persistenceType = TopComponent.PERSISTENCE_NEVER
)
public final class SandwichTopComponent extends TopComponent implements PropertyChangeListener, LookupListener {

    private final SandwichModuleData data;
    private final View3D view3D = new View3D();
    private final InputPanel inputPanel;
    private final ResultView resultView;
    private final ReservePanel reservePanel = new ReservePanel();
    private final JButton calculateButton = new JButton(NbBundle.getMessage(SandwichTopComponent.class, "SandwichTopComponent.calculate"));
    private final InstanceContent content = new InstanceContent();
    private final Lookup.Result<SandwichModuleData> all = eLamXLookup.getDefault().lookupResult(SandwichModuleData.class);
    private final RawDataExportService export = new RawDataExportService() {
        @Override
        public void export(Writer writer) throws IOException {
            view3D.exportQuadArrays(writer);
        }

        @Override
        public String getFileExtension() {
            return "vtk";
        }
    };
    private Calculation calculation;

    public SandwichTopComponent(SandwichModuleData data) {
        this.data = data;
        setLayout(new BorderLayout());
        setToolTipText(NbBundle.getMessage(SandwichTopComponent.class, "HINT_SandwichTopComponent"));
        inputPanel = new InputPanel(data);
        resultView = new ResultView(data, view3D);

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        buttons.add(calculateButton);
        JPanel lower = new JPanel(new BorderLayout());
        lower.add(buttons, BorderLayout.NORTH);
        lower.add(resultView, BorderLayout.CENTER);
        JPanel controls = new JPanel(new BorderLayout());
        controls.add(inputPanel, BorderLayout.CENTER);
        controls.add(lower, BorderLayout.SOUTH);
        JScrollPane scroll = new JScrollPane(controls);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        JPanel center = new JPanel(new BorderLayout());
        center.add(view3D, BorderLayout.CENTER);
        center.add(reservePanel, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);
        add(scroll, BorderLayout.LINE_END);

        calculateButton.setName("calculate");
        calculateButton.addActionListener(e -> calculate());
        setName(data.getName());
        content.add(data);
        content.add((SnapshotService) file -> view3D.saveScreenshot(file, "png"));
        associateLookup(new AbstractLookup(content));
        if (data.getResult() != null) {
            content.add(export);
        }
        reservePanel.show(data.getResult());
        data.addPropertyChangeListener(this);
        all.addLookupListener(this);
        all.allInstances();
    }

    private void calculate() {
        SandwichInput input = data.getInput();
        String error = !data.isComplete() ? NbBundle.getMessage(SandwichTopComponent.class, "Error.nolaminate") : SandwichCalculator.getInputError(input);
        if (error != null) {
            InputCheck.reject(error);
            return;
        }
        calculateButton.setEnabled(false);
        SandwichInput copy = input.copy();
        Faces faces = data.startCalculation();
        calculation = Calculation.start(NbBundle.getMessage(SandwichTopComponent.class, "Task.sandwich", data.getName()), () -> faces.calculate(copy), data::setResult, () -> {
            calculation = null;
            calculateButton.setEnabled(true);
        });
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        switch (evt.getPropertyName()) {
            case SandwichModuleData.PROP_INPUT -> {
                if (calculation != null) {
                    calculation.cancel();
                }
                resultView.update();
            }
            case SandwichModuleData.PROP_RESULT -> {
                if (evt.getOldValue() != null) {
                    content.remove(export);
                }
                if (evt.getNewValue() != null) {
                    content.add(export);
                    resultView.update();
                }
                reservePanel.show(data.getResult());
            }
            case ELamXObject.PROP_NAME -> setName(data.getName());
            default -> {
            }
        }
    }

    /** Das Sandwich wurde gelöscht oder ein anderes Projekt geöffnet. */
    @Override
    public void resultChanged(LookupEvent ev) {
        if (!all.allInstances().contains(data)) {
            close();
        }
    }

    @Override
    protected void componentClosed() {
        data.removePropertyChangeListener(this);
        all.removeLookupListener(this);
        inputPanel.cleanup();
        if (calculation != null) {
            calculation.cancel();
        }
        data.setResult(null);
    }
}
