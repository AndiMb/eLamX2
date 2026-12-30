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

import de.elamx.clt.calculation.QuantityStorage;
import de.elamx.filesupport.LoadSaveLaminateHook;
import de.elamx.filesupport.XmlValues;
import de.elamx.laminate.Laminat;
import de.elamx.profile.ProfileInput;
import de.elamx.profile.ProfileShape;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Speichert Profile im Element des Laminats ihrer Stege. */
@ServiceProvider(service = LoadSaveLaminateHook.class)
public final class ProfileLoadSaveHook implements LoadSaveLaminateHook {

    static final String PROFILE = "profile";
    private static final String NAME = "name";
    private static final String SHAPE = "shape";
    private static final String FLANGE = "flange";

    @Override
    public void load(Element laminateElement, Laminat laminate) {
        for (Element element : XmlValues.getElements(laminateElement, PROFILE)) {
            ProfileInput input = new ProfileInput();
            QuantityStorage.load(element, input);
            input.setShape(QuantityStorage.load(element, SHAPE, ProfileShape.values(), input.getShape()));
            input.setFlangeUuid(QuantityStorage.loadLaminate(element, FLANGE));
            ProfileModuleData data = new ProfileModuleData(laminate, input);
            data.setName(element.getAttribute(NAME));
            laminate.getLookup().add(data);
        }
    }

    @Override
    public void store(Document doc, Element laminateElement, Laminat laminate) {
        for (ProfileModuleData data : laminate.getLookup().lookupAll(ProfileModuleData.class)) {
            ProfileInput input = data.getInput();
            Element element = doc.createElement(PROFILE);
            element.setAttribute(NAME, data.getName());
            XmlValues.add(doc, element, SHAPE, input.getShape().getKey());
            QuantityStorage.store(doc, element, input, input.getQuantities());
            QuantityStorage.storeLaminate(doc, element, FLANGE, input.getFlangeUuid());
            laminateElement.appendChild(element);
        }
    }
}
