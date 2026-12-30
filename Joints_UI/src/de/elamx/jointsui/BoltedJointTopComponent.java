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
import de.elamx.joints.BoltedJointInput;
import de.elamx.joints.BoltedJointResult;
import java.util.List;
import org.openide.util.NbBundle;
import org.openide.windows.TopComponent;

/** Fenster der Bolzenverbindung: in der Mitte die Skizze, rechts Eingabe und Nachweise. */
@TopComponent.Description(
        preferredID = "BoltedJointTopComponent",
        iconBase = "de/elamx/jointsui/resources/bolted.png",
        persistenceType = TopComponent.PERSISTENCE_NEVER
)
public final class BoltedJointTopComponent extends QuantityWindow<BoltedJointInput, BoltedJointResult> {

    private final BoltedInputPanel input;
    private final BoltedSketch sketch;

    public BoltedJointTopComponent(BoltedJointModuleData data) {
        this(data, new BoltedInputPanel(data), new BoltedSketch(data.getInput()));
    }

    private BoltedJointTopComponent(BoltedJointModuleData data, BoltedInputPanel input, BoltedSketch sketch) {
        super(data, sketch, sketch, input, List.of(sketch, new BoltedResultPanel()));
        this.input = input;
        this.sketch = sketch;
        setToolTipText(NbBundle.getMessage(BoltedJointTopComponent.class, "BoltedJointModuleData.name"));
    }

    @Override
    protected void cleanup() {
        input.cleanup();
        sketch.cleanup();
    }
}
