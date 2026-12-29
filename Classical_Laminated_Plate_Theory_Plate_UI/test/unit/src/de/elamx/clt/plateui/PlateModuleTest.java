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
package de.elamx.clt.plateui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.plate.BucklingInput;
import de.elamx.clt.plate.DeformationInput;
import de.elamx.clt.plateui.buckling.BucklingModuleData;
import de.elamx.clt.plateui.deformation.DeformationDataNode;
import de.elamx.clt.plateui.deformation.DeformationModuleData;
import de.elamx.clt.plateui.stiffenerui.DefaultStiffenerProperties;
import de.elamx.clt.plateui.vibration.VibrationDataNode;
import de.elamx.clt.plateui.vibration.VibrationModuleData;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.modules.eLamXModuleData;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.Test;
import org.openide.nodes.Node;

public class PlateModuleTest {

    private final Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Laminat", false);

    @Test
    public void copyKeepsTheName() {
        for (eLamXModuleData data : List.of(new BucklingModuleData(laminat), new DeformationModuleData(laminat), new VibrationModuleData(laminat))) {
            data.setName("Mein Name");
            assertEquals("Mein Name", data.copy(laminat).getName());
        }
    }

    @Test
    public void inputDoesNotHoldTheModuleData() {
        BucklingInput buckling = new BucklingInput();
        DeformationInput deformation = new DeformationInput();
        assertCollected(new WeakReference<>(new BucklingModuleData(laminat, buckling)));
        assertCollected(new WeakReference<>(new DeformationModuleData(laminat, deformation)));
        // Die Eingaben leben bis hierher
        buckling.setLength(1.0);
        deformation.setLength(1.0);
    }

    private static void assertCollected(WeakReference<?> reference) {
        List<byte[]> pressure = new ArrayList<>();
        for (int i = 0; i < 50 && reference.get() != null; i++) {
            pressure.add(new byte[1 << 20]);
            System.gc();
        }
        assertNull(reference.get());
    }

    @Test
    public void densityOfAStiffenerIsReported() {
        DefaultStiffenerProperties properties = new DefaultStiffenerProperties();
        List<Object> old = new ArrayList<>();
        double rho = properties.getRho();
        properties.addPropertyChangeListener(evt -> old.add(evt.getOldValue()));
        properties.setRho(rho + 1.0);
        assertEquals(List.of(rho), old);
    }

    @Test
    public void nodesCanBeCopied() {
        for (Node node : List.of(new DeformationDataNode(new DeformationModuleData(laminat)), new VibrationDataNode(new VibrationModuleData(laminat)))) {
            assertTrue(node.canCopy());
            assertTrue(node.canCut());
        }
    }

    @Test
    public void actionIsRegisteredUnderItsOwnName() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/META-INF/generated-layer.xml")) {
            assertTrue(new String(in.readAllBytes(), StandardCharsets.UTF_8).contains("de-elamx-clt-plateui-actions-EditPointLoad.instance"));
        }
    }
}
