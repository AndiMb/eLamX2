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
package de.elamx.coupontestsui.actions;

import de.elamx.coupontestsui.CouponTestData;
import de.elamx.laminate.eLamXLookup;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionReferences;
import org.openide.awt.ActionRegistration;

/** Legt eine leere Versuchsauswertung an und öffnet sie. */
@ActionID(category = "CouponTest", id = "de.elamx.coupontestsui.actions.NewCouponTestAction")
@ActionRegistration(iconBase = "de/elamx/coupontestsui/resources/coupontest.png", displayName = "#CTL_NewCouponTestAction")
@ActionReferences({
    @ActionReference(path = "Menu/Window", position = 338),
    @ActionReference(path = "Toolbars/eLamX_Modules_General", position = 450),
    @ActionReference(path = "eLamXActions/CouponTests", position = 10)
})
public final class NewCouponTestAction implements ActionListener {

    @Override
    public void actionPerformed(ActionEvent e) {
        CouponTestData data = new CouponTestData();
        eLamXLookup.getDefault().add(data);
        new OpenCouponTestAction(data).actionPerformed(e);
    }
}
