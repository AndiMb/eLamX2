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

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.calculation.QuantityModuleData;
import de.elamx.core.RawResult;
import de.elamx.joints.BoltedJoint;
import de.elamx.joints.BoltedJointInput;
import de.elamx.joints.BoltedJointResult;
import de.elamx.laminate.Laminat;
import org.openide.util.NbBundle;

/** Bolzenverbindung an einem Laminat. */
public final class BoltedJointModuleData extends QuantityModuleData<BoltedJointInput, BoltedJointResult> {

    public BoltedJointModuleData(Laminat laminate) {
        this(laminate, new BoltedJointInput());
    }

    public BoltedJointModuleData(Laminat laminate, BoltedJointInput input) {
        super(laminate, NbBundle.getMessage(BoltedJointModuleData.class, "BoltedJointModuleData.name"), input);
    }

    @Override
    public RawResult getRaw(BoltedJointResult result) {
        return result.raw();
    }

    @Override
    public BoltedJointResult calculate(CLT_Laminate laminate, CLT_Laminate second, BoltedJointInput input) {
        return BoltedJoint.calc(laminate, second, input);
    }

    @Override
    public BoltedJointInput copyInput() {
        return getInput().copy();
    }

    @Override
    public String getSecondLaminate() {
        return getInput().isPartnerPlate() ? null : getInput().getPartnerUuid();
    }

    @Override
    public BoltedJointModuleData copy(Laminat laminate) {
        BoltedJointModuleData copy = new BoltedJointModuleData(laminate, getInput().copy());
        copy.setName(getName());
        return copy;
    }
}
