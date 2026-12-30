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
import de.elamx.joints.BondedJoint;
import de.elamx.joints.BondedJointInput;
import de.elamx.joints.BondedJointResult;
import de.elamx.laminate.Laminat;
import org.openide.util.NbBundle;

/** Klebverbindung an einem Laminat. */
public final class BondedJointModuleData extends QuantityModuleData<BondedJointInput, BondedJointResult> {

    public BondedJointModuleData(Laminat laminate) {
        this(laminate, new BondedJointInput());
    }

    public BondedJointModuleData(Laminat laminate, BondedJointInput input) {
        super(laminate, NbBundle.getMessage(BondedJointModuleData.class, "BondedJointModuleData.name"), input);
    }

    @Override
    public RawResult getRaw(BondedJointResult result) {
        return result.raw();
    }

    @Override
    public BondedJointResult calculate(CLT_Laminate laminate, CLT_Laminate second, BondedJointInput input) {
        return BondedJoint.calc(laminate, second, input);
    }

    @Override
    public BondedJointInput copyInput() {
        return getInput().copy();
    }

    @Override
    public String getSecondLaminate() {
        return getInput().getType() == BondedJointInput.Type.SINGLE ? null : getInput().getPartnerUuid();
    }

    @Override
    public BondedJointModuleData copy(Laminat laminate) {
        BondedJointModuleData copy = new BondedJointModuleData(laminate, getInput().copy());
        copy.setName(getName());
        return copy;
    }
}
