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
package de.elamx.laminateditor;

import de.elamx.laminate.DataLayer;
import de.elamx.laminateditor.LayerNodeFactory.LayerNode;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.ParseException;
import java.util.List;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionReferences;
import org.openide.awt.ActionRegistration;
import org.openide.util.NbBundle;

/** Stellt Versagenskriterien und Lastniveaus der gewählten oder aller Lagen ein. */
@ActionID(category = "Layer", id = "de.elamx.laminateditor.CriteriaAction")
@ActionRegistration(displayName = "#CTL_CriteriaAction")
@ActionReferences({
    @ActionReference(path = "eLamXActions/Layer", position = 60)
})
public final class CriteriaAction implements ActionListener {

    private final List<LayerNode> context;

    public CriteriaAction(List<LayerNode> context) {
        this.context = context;
    }

    @Override
    public void actionPerformed(ActionEvent ev) {
        if (context.isEmpty()) {
            return;
        }
        List<DataLayer> selected = context.stream().map(node -> node.getLookup().lookup(DataLayer.class)).distinct().toList();
        CriteriaPanel panel = new CriteriaPanel(selected.get(0));
        while (DialogDisplayer.getDefault().notify(new DialogDescriptor(panel, NbBundle.getMessage(CriteriaAction.class, "CTL_CriteriaAction")))
                == NotifyDescriptor.OK_OPTION) {
            try {
                panel.apply(panel.isForAllLayers() ? context.get(0).getLaminate().getOriginalLayers() : selected);
                return;
            } catch (ParseException ex) {
                DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(NbBundle.getMessage(DataLayer.class, "DataLayer.invalidLevel", DataLayer.MAX_LEVEL),
                        NotifyDescriptor.ERROR_MESSAGE));
            }
        }
    }
}
