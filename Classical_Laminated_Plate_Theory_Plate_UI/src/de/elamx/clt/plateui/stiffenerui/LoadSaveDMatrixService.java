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
package de.elamx.clt.plateui.stiffenerui;

import de.elamx.clt.plate.dmatrix.DMatrixService;
import de.elamx.clt.plate.dmatrix.SpecialOrthotropicDMatrixServiceImpl;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.elamx.filesupport.SavedClass;
import de.elamx.filesupport.XmlValues;
import java.util.Collection;
import org.openide.util.Lookup;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Liest und schreibt die Wahl der D-Matrix, gemeinsam für Beulen, Verformung und Schwingung. */
public class LoadSaveDMatrixService {

    private static final String DMATRIXSERVICE_TAG = "dmatrixservice";

    public static DMatrixService loadDMatrixService(Element elem) {
        Collection<? extends DMatrixService> services = Lookup.getDefault().lookupAll(DMatrixService.class);
        /*
        Die Prüfung auf wholed ist ausschließlich zur Abwärtskompatibilität.
        */
        if (XmlValues.getText(elem, "wholed") != null) {
            Class<? extends DMatrixService> service = XmlValues.getBoolean(elem, "wholed", true)
                    ? StandardDMatrixServiceImpl.class : SpecialOrthotropicDMatrixServiceImpl.class;
            return SavedClass.find(services, service.getName());
        }
        return SavedClass.read(elem, DMATRIXSERVICE_TAG, services, StandardDMatrixServiceImpl.class);
    }

    public static void storeDMatrixService(Document doc, Element dataElement, DMatrixService service) {
        XmlValues.add(doc, dataElement, DMATRIXSERVICE_TAG, service.getClass().getName());
    }
}
