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
package de.elamx.sandwichui.actions;

import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.sandwich.SandwichInput;
import de.elamx.sandwichui.SandwichModuleData;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.Comparator;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionReferences;
import org.openide.awt.ActionRegistration;

/** Legt ein Sandwich mit dem ersten Laminat als Deckschicht an und öffnet es. */
@ActionID(category = "Sandwich", id = "de.elamx.sandwichui.actions.NewSandwichAction")
@ActionRegistration(iconBase = "de/elamx/sandwichui/resources/sandwich.png", displayName = "#CTL_NewSandwichAction")
@ActionReferences({
    @ActionReference(path = "Menu/Window", position = 336),
    @ActionReference(path = "Toolbars/eLamX_Modules_General", position = 400),
    @ActionReference(path = "eLamXActions/Sandwiches", position = 10)
})
public final class NewSandwichAction implements ActionListener {

    @Override
    public void actionPerformed(ActionEvent e) {
        Laminat first = eLamXLookup.getDefault().lookupAll(Laminat.class).stream()
                .min(Comparator.comparing(Laminat::getName, String.CASE_INSENSITIVE_ORDER)).orElse(null);
        SandwichModuleData data = new SandwichModuleData(new SandwichInput(), first);
        eLamXLookup.getDefault().add(data);
        new OpenSandwichAction(data).actionPerformed(e);
    }
}
