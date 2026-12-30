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
package de.elamx.profileui;

import de.elamx.clt.calculation.QuantityWindow;
import de.elamx.profile.ProfileInput;
import de.elamx.profile.ProfileResult;
import java.util.List;
import org.openide.util.NbBundle;
import org.openide.windows.TopComponent;

/** Fenster des Profils: in der Mitte der Querschnitt, rechts Eingabe und Ergebnis. */
@TopComponent.Description(
        preferredID = "ProfileTopComponent",
        iconBase = "de/elamx/profileui/resources/profile.png",
        persistenceType = TopComponent.PERSISTENCE_NEVER
)
public final class ProfileTopComponent extends QuantityWindow<ProfileInput, ProfileResult> {

    private final ProfileInputPanel input;
    private final ProfileSketch sketch;

    public ProfileTopComponent(ProfileModuleData data) {
        this(data, new ProfileInputPanel(data), new ProfileSketch(data));
    }

    private ProfileTopComponent(ProfileModuleData data, ProfileInputPanel input, ProfileSketch sketch) {
        super(data, sketch, sketch, input, List.of(sketch, new ProfileResultPanel(data), new ProfileInfoPanel()));
        this.input = input;
        this.sketch = sketch;
        setToolTipText(NbBundle.getMessage(ProfileTopComponent.class, "ProfileModuleData.name"));
    }

    @Override
    protected void cleanup() {
        input.cleanup();
        sketch.cleanup();
    }
}
