/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.micromechanicsui;

import de.elamx.filesupport.SavedClass;
import de.elamx.filesupport.XmlValues;
import de.elamx.laminate.eLamXLookup;
import de.elamx.micromechanics.Matrix;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 *
 * @author Andreas
 */
public class MatrixLoadSaveImpl {

    public void load(Element eLamXElement) {
        for (Element section : XmlValues.getElements(eLamXElement, "matrices")) {
            for (Element matrixElem : XmlValues.getElements(section, "matrix")) {
                if (!Matrix.class.getName().equals(SavedClass.getCurrentName(matrixElem.getAttribute("class")))) {
                    continue;
                }
                Matrix mat = new Matrix(matrixElem.getAttribute("uuid"), matrixElem.getAttribute("name"),
                        XmlValues.getDouble(matrixElem, "E"), XmlValues.getDouble(matrixElem, "nue"), XmlValues.getDouble(matrixElem, "rho"), true);
                mat.setAlpha(XmlValues.getDouble(matrixElem, "alpha"));
                mat.setBeta(XmlValues.getDouble(matrixElem, "beta"));
            }
        }
    }

    public void store(Document doc, Element eLamXElement) {
        Element section = XmlValues.getOrCreate(doc, eLamXElement, "matrices");
        for (Element matrixElem : XmlValues.getElements(section, "matrix")) {
            section.removeChild(matrixElem);
        }

        for (Matrix matrix : eLamXLookup.getDefault().lookupAll(Matrix.class)) {
            Element matrixElem = doc.createElement("matrix");
            matrixElem.setAttribute("class", Matrix.class.getName());
            matrixElem.setAttribute("name", matrix.getName());
            matrixElem.setAttribute("uuid", matrix.getUUID());
            XmlValues.add(doc, matrixElem, "E", matrix.getE());
            XmlValues.add(doc, matrixElem, "nue", matrix.getNue());
            XmlValues.add(doc, matrixElem, "rho", matrix.getRho());
            XmlValues.add(doc, matrixElem, "alpha", matrix.getAlpha());
            XmlValues.add(doc, matrixElem, "beta", matrix.getBeta());
            section.appendChild(matrixElem);
        }
    }
}
