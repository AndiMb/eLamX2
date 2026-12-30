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

import de.elamx.core.OpenWindows;
import de.elamx.coupontestsui.CouponTestData;
import de.elamx.coupontestsui.CouponTestTopComponent;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionReferences;
import org.openide.awt.ActionRegistration;

@ActionID(category = "CouponTest", id = "de.elamx.coupontestsui.actions.OpenCouponTestAction")
@ActionRegistration(iconBase = "de/elamx/coupontestsui/resources/coupontest.png", displayName = "#CTL_OpenCouponTestAction")
@ActionReferences({
    @ActionReference(path = "eLamXActions/CouponTest", position = 0)
})
public final class OpenCouponTestAction implements ActionListener {

    private final CouponTestData context;

    public OpenCouponTestAction(CouponTestData context) {
        this.context = context;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!OpenWindows.activate(CouponTestTopComponent.class, CouponTestData.class, context)) {
            CouponTestTopComponent window = new CouponTestTopComponent(context);
            window.open();
            window.requestActive();
        }
    }
}
