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
package de.elamx.micromechanics;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.beans.IntrospectionException;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import org.junit.Test;

public class MicroMechanicMaterialTest {

    /** Setzt jede Zahl auf einen eigenen Wert und vergleicht sie in der Kopie, damit auch neue Eigenschaften auffallen. */
    @Test
    public void copyHasAllProperties() throws ReflectiveOperationException, IntrospectionException {
        Fiber fibre = new Fiber("faser", "Faser", 230000.0, 15000.0, 0.2, 50000.0, 1.8e-9, false);
        Matrix matrix = new Matrix("matrix", "Matrix", 3500.0, 0.35, 1.2e-9, false);
        MicroMechanicMaterial material = new MicroMechanicMaterial("material", "Material", fibre, matrix, 0.6, false);
        PropertyDescriptor[] properties = Introspector.getBeanInfo(MicroMechanicMaterial.class).getPropertyDescriptors();
        double value = 0.01;
        for (PropertyDescriptor property : properties) {
            if (property.getPropertyType() == double.class && property.getWriteMethod() != null) {
                property.getWriteMethod().invoke(material, value += 0.01);
            }
        }
        material.putAdditionalValue("zusatz", 7.0);

        MicroMechanicMaterial copy = (MicroMechanicMaterial) material.getCopy();
        int compared = 0;
        for (PropertyDescriptor property : properties) {
            if (property.getPropertyType() == double.class && property.getReadMethod() != null) {
                assertEquals(property.getName(), property.getReadMethod().invoke(material), property.getReadMethod().invoke(copy));
                compared++;
            }
        }
        assertTrue("" + compared, compared >= 17);
        assertEquals("Material", copy.getName());
        assertEquals(fibre, copy.getFibre());
        assertEquals(matrix, copy.getMatrix());
        assertEquals(7.0, copy.getAdditionalValue("zusatz"), 0.0);
    }
}
