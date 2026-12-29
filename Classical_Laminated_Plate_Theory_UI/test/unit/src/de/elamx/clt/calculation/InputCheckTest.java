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
package de.elamx.clt.calculation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.awt.Dialog;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.Test;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;

public class InputCheckTest {

    private static final List<Integer> MESSAGES = new ArrayList<>();

    public static class Displayer extends DialogDisplayer {

        @Override
        public Object notify(NotifyDescriptor descriptor) {
            MESSAGES.add(descriptor.getMessageType());
            return NotifyDescriptor.OK_OPTION;
        }

        @Override
        public Dialog createDialog(DialogDescriptor descriptor) {
            throw new UnsupportedOperationException();
        }
    }

    private static CLT_Laminate laminate(double... angles) {
        DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "Mat", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
        List<DataLayer> layers = new ArrayList<>();
        for (double angle : angles) {
            layers.add(new DataLayer(UUID.randomUUID().toString(), "Lage", material, angle, 0.125));
        }
        Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Laminat", false);
        laminat.addLayers(layers);
        return new CLT_Laminate(laminat);
    }

    @Test
    public void onlyErrorsPreventTheCalculation() {
        MESSAGES.clear();
        assertFalse(InputCheck.checkLaminate(laminate(), true));
        assertTrue(InputCheck.checkLaminate(laminate(0.0, 90.0), true));
        assertTrue(InputCheck.checkLaminate(laminate(0.0, 90.0), false));
        assertTrue(InputCheck.checkLaminate(laminate(0.0, 0.0), true));
        assertEquals(List.of(NotifyDescriptor.ERROR_MESSAGE, NotifyDescriptor.WARNING_MESSAGE), MESSAGES);
    }
}
