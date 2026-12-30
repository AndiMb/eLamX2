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

import de.elamx.clt.calculation.QuantityStorage;
import de.elamx.filesupport.LoadSaveLaminateHook;
import de.elamx.filesupport.XmlValues;
import de.elamx.joints.BoltQuantity;
import de.elamx.joints.BoltedJointInput;
import de.elamx.joints.BondQuantity;
import de.elamx.joints.BondedJointInput;
import de.elamx.laminate.Laminat;
import java.util.EnumSet;
import java.util.List;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Speichert Bolzen- und Klebverbindungen im Element ihres Laminats. */
@ServiceProvider(service = LoadSaveLaminateHook.class)
public final class JointsLoadSaveHook implements LoadSaveLaminateHook {

    static final String BOLTED = "boltedjoint";
    static final String BONDED = "bondedjoint";
    private static final String NAME = "name";
    private static final String PARTNER = "partner";
    private static final String BOLTS = "bolts";
    private static final String SHEAR_PLANES = "shear_planes";
    private static final String FASTENER = "fastener";
    private static final String JOINT_TYPE = "joint_type";

    @Override
    public void load(Element laminateElement, Laminat laminate) {
        for (Element element : XmlValues.getElements(laminateElement, BOLTED)) {
            BoltedJointInput input = new BoltedJointInput();
            QuantityStorage.load(element, input);
            int bolts = XmlValues.getInt(element, BOLTS, input.getBolts());
            if (bolts < 1 || bolts > BoltedJointInput.MAX_BOLTS) {
                throw QuantityStorage.invalid(element, BOLTS, Integer.toString(bolts));
            }
            input.setBolts(bolts);
            int shearPlanes = XmlValues.getInt(element, SHEAR_PLANES, input.getShearPlanes());
            if (shearPlanes < 1 || shearPlanes > 2) {
                throw QuantityStorage.invalid(element, SHEAR_PLANES, Integer.toString(shearPlanes));
            }
            input.setShearPlanes(shearPlanes);
            input.setFastener(QuantityStorage.load(element, FASTENER, BoltedJointInput.Fastener.values(), input.getFastener()));
            input.setPartnerPlate(XmlValues.getText(element, BoltQuantity.PARTNER_E.getTag()) != null);
            input.setPartnerUuid(QuantityStorage.loadLaminate(element, PARTNER));
            BoltedJointModuleData data = new BoltedJointModuleData(laminate, input);
            data.setName(element.getAttribute(NAME));
            laminate.getLookup().add(data);
        }
        for (Element element : XmlValues.getElements(laminateElement, BONDED)) {
            BondedJointInput input = new BondedJointInput();
            QuantityStorage.load(element, input);
            input.setType(QuantityStorage.load(element, JOINT_TYPE, BondedJointInput.Type.values(), input.getType()));
            input.setPartnerUuid(QuantityStorage.loadLaminate(element, PARTNER));
            BondedJointModuleData data = new BondedJointModuleData(laminate, input);
            data.setName(element.getAttribute(NAME));
            laminate.getLookup().add(data);
        }
    }

    @Override
    public void store(Document doc, Element laminateElement, Laminat laminate) {
        for (BoltedJointModuleData data : laminate.getLookup().lookupAll(BoltedJointModuleData.class)) {
            BoltedJointInput input = data.getInput();
            Element element = doc.createElement(BOLTED);
            element.setAttribute(NAME, data.getName());
            // Das zweite Teil ist entweder ein Laminat oder eine Platte
            QuantityStorage.store(doc, element, input, input.isPartnerPlate() ? input.getQuantities()
                    : EnumSet.complementOf(EnumSet.of(BoltQuantity.PARTNER_E, BoltQuantity.PARTNER_T)));
            if (!input.isPartnerPlate()) {
                QuantityStorage.storeLaminate(doc, element, PARTNER, input.getPartnerUuid());
            }
            XmlValues.add(doc, element, BOLTS, input.getBolts());
            XmlValues.add(doc, element, SHEAR_PLANES, input.getShearPlanes());
            XmlValues.add(doc, element, FASTENER, input.getFastener().getKey());
            laminateElement.appendChild(element);
        }
        for (BondedJointModuleData data : laminate.getLookup().lookupAll(BondedJointModuleData.class)) {
            BondedJointInput input = data.getInput();
            Element element = doc.createElement(BONDED);
            element.setAttribute(NAME, data.getName());
            XmlValues.add(doc, element, JOINT_TYPE, input.getType().getKey());
            List<BondQuantity> quantities = input.getQuantities();
            QuantityStorage.store(doc, element, input, quantities);
            QuantityStorage.storeLaminate(doc, element, PARTNER, input.getPartnerUuid());
            laminateElement.appendChild(element);
        }
    }
}
