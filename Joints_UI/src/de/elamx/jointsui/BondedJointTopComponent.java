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
package de.elamx.jointsui;

import de.elamx.clt.calculation.QuantityWindow;
import de.elamx.joints.BondedJointInput;
import de.elamx.joints.BondedJointResult;
import java.util.List;
import org.openide.util.NbBundle;
import org.openide.windows.TopComponent;

/** Fenster der Klebverbindung: in der Mitte der Verlauf der Spannungen, rechts Eingabe und Nachweise. */
@TopComponent.Description(
        preferredID = "BondedJointTopComponent",
        iconBase = "de/elamx/jointsui/resources/bonded.png",
        persistenceType = TopComponent.PERSISTENCE_NEVER
)
public final class BondedJointTopComponent extends QuantityWindow<BondedJointInput, BondedJointResult> {

    private final BondedInputPanel input;

    public BondedJointTopComponent(BondedJointModuleData data) {
        this(data, new BondedInputPanel(data), new BondedChart());
    }

    private BondedJointTopComponent(BondedJointModuleData data, BondedInputPanel input, BondedChart chart) {
        super(data, chart, chart, input, List.of(chart, new BondedResultPanel()));
        this.input = input;
        setToolTipText(NbBundle.getMessage(BondedJointTopComponent.class, "BondedJointModuleData.name"));
    }

    @Override
    protected void cleanup() {
        input.cleanup();
    }
}
