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
package de.elamx.clt.cutout;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertThrows;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import de.elamx.laminate.DefaultMaterial;

public class CutoutInputTest {

    @Test
    public void eventsHaveTheNameOfTheProperty() {
        List<String> names = new ArrayList<>();
        CutoutInput input = new CutoutInput();
        input.addPropertyChangeListener(evt -> names.add(evt.getPropertyName()));
        input.setValues(181);
        input.setMXY(5.0);
        assertEquals(Arrays.asList(CutoutInput.PROP_VALUES, CutoutInput.PROP_MXY), names);
    }

    @Test
    public void copyHasAllProperties() {
        CutoutInput input = new CutoutInput(new CircularCutoutGeometry("Kreis", 12.5), 1, 2, 3, 4, 5, 6, 361);
        CutoutInput copy = input.copy();
        assertArrayEquals(input.getLoads(), copy.getLoads(), 0.0);
        assertEquals(361, copy.getValues());
        assertNotSame(input.getCutoutGeometry(), copy.getCutoutGeometry());
        assertEquals("Kreis", copy.getCutoutGeometry().getName());
        assertEquals(12.5, copy.getCutoutGeometry().getA(), 0.0);

        copy.setNXX(7.0);
        assertEquals(1.0, input.getNXX(), 0.0);
    }

    @Test
    public void inadmissibleInputIsReported() {
        for (double radius : new double[]{0.0, -5.0, Double.NaN}) {
            assertThrows(ArithmeticException.class, () -> Sample.calc(Sample.cfrp(0.0, 90.0, 90.0, 0.0), new CircularCutoutGeometry("Kreis", radius), 1, 0, 0, 0, 0, 0));
        }
        assertThrows(ArithmeticException.class, () -> Sample.calc(Sample.cfrp(0.0, 90.0, 90.0, 0.0), Sample.circle(), Double.NaN, 0, 0, 0, 0, 0));
        DefaultMaterial swapped = new DefaultMaterial("cfk", "CFK", Sample.E2, Sample.E1, Sample.NUE12, Sample.G12, 1.6e-9, false);
        assertThrows(ArithmeticException.class, () -> Sample.calc(Sample.laminate(swapped, 0.0), Sample.circle(), 1, 0, 0, 0, 0, 0));
    }
}
