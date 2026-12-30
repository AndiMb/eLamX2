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

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.calculation.QuantityModuleData;
import de.elamx.core.RawResult;
import de.elamx.profile.Profile;
import de.elamx.profile.ProfileInput;
import de.elamx.profile.ProfileResult;
import de.elamx.laminate.Laminat;
import org.openide.util.NbBundle;

/** Profilquerschnitt an einem Laminat. */
public final class ProfileModuleData extends QuantityModuleData<ProfileInput, ProfileResult> {

    public ProfileModuleData(Laminat laminate) {
        this(laminate, new ProfileInput());
    }

    public ProfileModuleData(Laminat laminate, ProfileInput input) {
        super(laminate, NbBundle.getMessage(ProfileModuleData.class, "ProfileModuleData.name"), input);
    }

    @Override
    public RawResult getRaw(ProfileResult result) {
        return result.raw();
    }

    @Override
    public ProfileResult calculate(CLT_Laminate laminate, CLT_Laminate second, ProfileInput input) {
        return Profile.calc(laminate, second, input);
    }

    @Override
    public ProfileInput copyInput() {
        return getInput().copy();
    }

    @Override
    public String getSecondLaminate() {
        return getInput().getShape().hasFlanges() ? getInput().getFlangeUuid() : null;
    }

    @Override
    public ProfileModuleData copy(Laminat laminate) {
        ProfileModuleData copy = new ProfileModuleData(laminate, getInput().copy());
        copy.setName(getName());
        return copy;
    }
}
