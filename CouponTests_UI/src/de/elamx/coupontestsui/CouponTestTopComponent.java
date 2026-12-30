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
package de.elamx.coupontestsui;

import de.elamx.core.ControlColumn;
import de.elamx.core.RawDataExportService;
import de.elamx.core.RawResult;
import de.elamx.laminate.ELamXObject;
import de.elamx.laminate.eLamXLookup;
import java.awt.BorderLayout;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import javax.swing.JButton;
import org.openide.util.Lookup;
import org.openide.util.LookupEvent;
import org.openide.util.LookupListener;
import org.openide.util.NbBundle;
import org.openide.util.lookup.AbstractLookup;
import org.openide.util.lookup.InstanceContent;
import org.openide.windows.TopComponent;

/** Fenster einer Versuchsauswertung: Messwerte im Diagramm, rechts Eingabe und Ergebnis. Gerechnet wird mit jeder Eingabe. */
@TopComponent.Description(
        preferredID = "CouponTestTopComponent",
        iconBase = "de/elamx/coupontestsui/resources/coupontest.png",
        persistenceType = TopComponent.PERSISTENCE_NEVER
)
public final class CouponTestTopComponent extends TopComponent implements PropertyChangeListener, LookupListener {

    private final CouponTestData data;
    private final CouponChart chart = new CouponChart();
    private final CouponResultPanel resultPanel = new CouponResultPanel();
    private final JButton takeOver = new JButton(NbBundle.getMessage(CouponTestTopComponent.class, "CouponTestTopComponent.takeover"));
    private final InstanceContent content = new InstanceContent();
    private final Lookup.Result<CouponTestData> all = eLamXLookup.getDefault().lookupResult(CouponTestData.class);
    private final RawDataExportService export;
    private boolean exported;

    @SuppressWarnings("this-escape")
    public CouponTestTopComponent(CouponTestData data) {
        this.data = data;
        export = RawResult.export(() -> data.getResult().raw());
        setLayout(new BorderLayout());
        setToolTipText(NbBundle.getMessage(CouponTestTopComponent.class, "HINT_CouponTestTopComponent"));
        add(chart, BorderLayout.CENTER);
        add(ControlColumn.create(new CouponInputPanel(data), resultPanel, takeOver), BorderLayout.EAST);
        takeOver.setName("takeover");
        takeOver.addActionListener(e -> TakeOverPanel.show(data));
        setName(data.getName());
        content.add(data);
        content.add(chart);
        associateLookup(new AbstractLookup(content));
        update();
        data.addPropertyChangeListener(this);
        all.addLookupListener(this);
        all.allInstances();
    }

    private void update() {
        boolean known = data.getResult() != null;
        if (known != exported) {
            if (known) {
                content.add(export);
            } else {
                content.remove(export);
            }
            exported = known;
        }
        takeOver.setEnabled(known);
        chart.show(data);
        resultPanel.show(data);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (ELamXObject.PROP_NAME.equals(evt.getPropertyName())) {
            setName(data.getName());
        } else {
            update();
        }
    }

    /** Die Auswertung wurde gelöscht oder ein anderes Projekt geöffnet. */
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
    }
}
