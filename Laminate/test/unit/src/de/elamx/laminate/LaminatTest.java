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
package de.elamx.laminate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotSame;

import java.beans.BeanInfo;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class LaminatTest {

    private final DefaultMaterial material = new DefaultMaterial("m", "CFK", 140000.0, 9000.0, 0.3, 4600.0, 1.6e-9, false);

    /** Alle Eigenschaften mit get/is und set. Eine neue, beim Kopieren vergessene fällt so auf. */
    @Test
    public void copiesHaveAllProperties() throws Exception {
        Laminat laminat = new Laminat("l", "Laminat", false);
        laminat.addLayer(new DataLayer("a", "Lage A", material, 45.0, 0.125));
        laminat.addLayer(new DataLayer("b", "Lage B", material, -30.0, 0.25));
        laminat.setSymmetric(true);
        laminat.setWithMiddleLayer(true);
        laminat.setInvertZ(true);
        laminat.setOffset(1.5);

        for (Laminat copy : new Laminat[]{laminat.getCopy(false), laminat.getCopyWithoutListener(false)}) {
            checkProperties(laminat, copy, Set.of("changed"));
            List<Layer> expected = laminat.getAllLayers();
            List<Layer> actual = copy.getAllLayers();
            assertEquals(expected.size(), actual.size());
            for (int i = 0; i < expected.size(); i++) {
                assertNotSame(expected.get(i), actual.get(i));
                assertEquals(expected.get(i).getAngle(), actual.get(i).getAngle(), 0.0);
                assertEquals(expected.get(i).getThickness(), actual.get(i).getThickness(), 0.0);
                assertEquals(expected.get(i).getNumber(), actual.get(i).getNumber());
                assertEquals(expected.get(i).isEmbedded(), actual.get(i).isEmbedded());
            }
        }
    }

    @Test
    public void copyOfMaterialHasAllProperties() throws Exception {
        DefaultMaterial original = new DefaultMaterial("m", "CFK", 1.0, 2.0, 3.0, 4.0, 5.0, false);
        double value = 6.0;
        for (PropertyDescriptor p : properties(DefaultMaterial.class)) {
            if (p.getPropertyType() == double.class) {
                p.getWriteMethod().invoke(original, value++);
            }
        }
        original.putAdditionalValue("Zusatzwert", 0.7);
        Material copy = original.getCopy();
        checkProperties(original, copy, Set.of("changed"));
        assertEquals(0.7, copy.getAdditionalValue("Zusatzwert"), 0.0);
        assertNotEquals(original.getUUID(), copy.getUUID());
    }

    private static void checkProperties(Object expected, Object actual, Set<String> ignored) throws Exception {
        int count = 0;
        for (PropertyDescriptor p : properties(expected.getClass())) {
            if (!ignored.contains(p.getName())) {
                assertEquals(p.getName(), p.getReadMethod().invoke(expected), p.getReadMethod().invoke(actual));
                count++;
            }
        }
        assertNotEquals(0, count);
    }

    private static List<PropertyDescriptor> properties(Class<?> type) throws Exception {
        BeanInfo info = Introspector.getBeanInfo(type);
        return List.of(info.getPropertyDescriptors()).stream().filter(p -> p.getReadMethod() != null && p.getWriteMethod() != null).toList();
    }
}
