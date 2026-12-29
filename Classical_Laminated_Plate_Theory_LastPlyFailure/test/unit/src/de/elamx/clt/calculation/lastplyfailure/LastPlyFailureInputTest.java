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
package de.elamx.clt.calculation.lastplyfailure;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

import de.elamx.clt.Loads;
import java.beans.Introspector;
import java.beans.PropertyChangeListener;
import java.beans.PropertyDescriptor;
import java.util.List;
import org.junit.Test;

public class LastPlyFailureInputTest {

    /** Alle Eigenschaften mit get/is und set. Eine neue, beim Kopieren vergessene fällt so auf. */
    @Test
    public void copyHasAllProperties() throws Exception {
        LastPlyFailureInput input = new LastPlyFailureInput();
        input.setDegradeAllOnFibreFailure(false);
        input.setKeepHygrothermalConstant(true);
        setNumbers(input);
        setNumbers(input.getLoad());

        LastPlyFailureInput copy = input.copy();
        assertEquals(5, checkProperties(input, copy) - 1);     // dazu notify
        assertEquals(8, checkProperties(input.getLoad(), copy.getLoad()));
        assertArrayEquals(input.isUseStrains(), copy.isUseStrains());
    }

    @Test
    public void listenerCanBeRemovedWhileMuted() {
        LastPlyFailureInput input = new LastPlyFailureInput();
        int[] events = new int[1];
        PropertyChangeListener listener = evt -> events[0]++;
        input.addPropertyChangeListener(listener);
        input.setNotify(false);
        input.removePropertyChangeListener(listener);
        input.setNotify(true);
        input.setJ_a(2.0);
        assertEquals(0, events[0]);
    }

    private static void setNumbers(Object object) throws Exception {
        double value = 0.1;
        for (PropertyDescriptor p : properties(object)) {
            if (p.getPropertyType() == double.class) {
                p.getWriteMethod().invoke(object, value);
                value += 0.1;
            }
        }
    }

    private static int checkProperties(Object expected, Object actual) throws Exception {
        List<PropertyDescriptor> properties = properties(expected);
        for (PropertyDescriptor p : properties) {
            assertEquals(p.getName(), p.getReadMethod().invoke(expected), p.getReadMethod().invoke(actual));
        }
        return properties.size();
    }

    private static List<PropertyDescriptor> properties(Object object) throws Exception {
        // Die Lasten sind eine anonyme Klasse, deren Methoden sich nicht direkt aufrufen lassen.
        Class<?> type = object instanceof Loads ? Loads.class : object.getClass();
        return List.of(Introspector.getBeanInfo(type).getPropertyDescriptors()).stream()
                .filter(p -> p.getReadMethod() != null && p.getWriteMethod() != null).toList();
    }
}
