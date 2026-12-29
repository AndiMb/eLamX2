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
package de.elamx.clt.optimization;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.Puck;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import java.beans.PropertyChangeEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

public class OptimizationInputTest {

    @Test
    public void eventsHaveNameAndOldValue() throws IOException {
        Criterion criterion = criterion();
        List<PropertyChangeEvent> events = new ArrayList<>();
        OptimizationInput input = new OptimizationInput(new double[]{0.0}, 0.125, null, criterion, new ArrayList<>(), false);
        input.addPropertyChangeListener(events::add);
        input.setThickness(0.25);
        input.setCriterion(null);

        assertEquals(2, events.size());
        assertEquals(OptimizationInput.PROP_THICKNESS, events.get(0).getPropertyName());
        assertEquals(0.125, events.get(0).getOldValue());
        assertEquals(OptimizationInput.PROP_CRITERION, events.get(1).getPropertyName());
        assertSame(criterion, events.get(1).getOldValue());
    }

    @Test
    public void copyHasAllProperties() throws IOException {
        MinimalReserveFactorCalculator calculator = new Constraint();
        OptimizationInput input = new OptimizationInput(new double[]{0.0, 90.0}, 0.125,
                new DefaultMaterial("cfk", "CFK", 140000.0, 9000.0, 0.3, 4600.0, 1.6e-9, false), criterion(),
                new ArrayList<>(Arrays.asList(calculator)), true);
        OptimizationInput copy = input.copy();

        assertNotSame(input.getAngles(), copy.getAngles());
        assertArrayEquals(input.getAngles(), copy.getAngles(), 0.0);
        assertEquals(0.125, copy.getThickness(), 0.0);
        assertSame(input.getMaterial(), copy.getMaterial());
        assertSame(input.getCriterion(), copy.getCriterion());
        assertTrue(copy.isSymmetricLaminat());
        assertEquals(1, copy.getCalculators().size());
        assertNotSame(calculator, copy.getCalculators().get(0));
    }

    private static Criterion criterion() throws IOException {
        FileObject file = FileUtil.createMemoryFileSystem().getRoot().createData("Puck");
        for (String key : new String[]{"color.r", "color.g", "color.b"}) {
            file.setAttribute(key, "0.5");
        }
        return new Puck(file);
    }

    private static final class Constraint implements MinimalReserveFactorCalculator {

        @Override
        public double getMinimalReserveFactor(Laminat laminat) {
            return 1.0;
        }

        @Override
        public boolean isSymmetricLaminateNeeded() {
            return false;
        }

        @Override
        public MinimalReserveFactorCalculator getCopy() {
            return new Constraint();
        }

        @Override
        public String getHtmlString() {
            return "";
        }
    }
}
