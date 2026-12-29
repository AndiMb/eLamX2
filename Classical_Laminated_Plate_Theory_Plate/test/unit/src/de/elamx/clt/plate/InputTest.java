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
package de.elamx.clt.plate;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;

import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.plate.Mechanical.PointLoad;
import de.elamx.clt.plate.Mechanical.SurfaceLoad_const_full;
import de.elamx.clt.plate.Stiffener.Properties.DefaultStiffenerProperties;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import de.elamx.clt.plate.dmatrix.DtildeDMatrixServiceImpl;
import java.beans.Introspector;
import java.beans.PropertyDescriptor;
import java.util.List;
import org.junit.Test;

public class InputTest {

    /** Alle Eigenschaften mit get/is und set. Eine neue, beim Kopieren vergessene fällt so auf. */
    @Test
    public void copiesHaveAllProperties() throws Exception {
        DtildeDMatrixServiceImpl service = new DtildeDMatrixServiceImpl();
        BucklingInput buckling = new BucklingInput(500.0, 300.0, 1.0, 2.0, 3.0, service, 1, 2, 7, 8);
        VibrationInput vibration = new VibrationInput(500.0, 300.0, service, 1, 2, 7, 8);
        DeformationInput deformation = new DeformationInput(500.0, 300.0, service, 1, 2, 7, 8);
        deformation.setMaxDisplacementInZ(9.0);
        deformation.addLoad(new PointLoad("Kraft", 10.0, 20.0, 30.0));
        deformation.addLoad(new SurfaceLoad_const_full("Druck", 0.4));

        buckling.setStiffenerLoad(true);

        for (Input input : new Input[]{buckling, vibration, deformation}) {
            input.setAnsatz(Ansatz.LEGENDRE);
            input.addStiffenerProperty(new DefaultStiffenerProperties("Steife", StiffenerProperties.Y_DIRECTION, 1.0, 2.0, 3.0, 4.0, 5.0, 6.0, 7.0, 8.0));
            Input copy = input.copy();
            checkProperties(input, copy);
            assertEquals(1, copy.getStiffenerProperties().size());
            assertNotSame(input.getStiffenerProperties().get(0), copy.getStiffenerProperties().get(0));
            checkProperties(input.getStiffenerProperties().get(0), copy.getStiffenerProperties().get(0));
        }
        DeformationInput copy = (DeformationInput) deformation.copy();
        assertEquals(2, copy.getLoads().size());
        for (int i = 0; i < 2; i++) {
            assertNotSame(deformation.getLoads().get(i), copy.getLoads().get(i));
            checkProperties(deformation.getLoads().get(i), copy.getLoads().get(i));
        }
    }

    private static void checkProperties(Object expected, Object actual) throws Exception {
        assertEquals(expected.getClass(), actual.getClass());
        List<PropertyDescriptor> properties = List.of(Introspector.getBeanInfo(expected.getClass()).getPropertyDescriptors());
        for (PropertyDescriptor p : properties) {
            // Die Kopie einer Steife gehört zu einer anderen Eingabe.
            if (p.getReadMethod() != null && p.getWriteMethod() != null && !p.getName().equals("parent")) {
                assertEquals(expected.getClass().getSimpleName() + "." + p.getName(), p.getReadMethod().invoke(expected), p.getReadMethod().invoke(actual));
            }
        }
    }
}
