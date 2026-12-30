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
package de.elamx.clt.calculation.calc;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.calculation.CalculationModuleData;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.ReserveFactor;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import org.junit.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

public class MiddleNoteTest {

    /** Wie LaRC03 und Hashin nicht konvex: Zwischen zwei zulässigen Spannungen liegt eine schlechtere. */
    private static class NotConvex extends Criterion {

        NotConvex(FileObject file) {
            super(file);
        }

        @Override
        public ReserveFactor getReserveFactor(Material material, Layer layer, StressStrainState state) {
            // Randspannung ±60 MPa, in der Mitte null
            return new ReserveFactor("", Math.abs(state.getStress()[0]) < 50.0 ? 1.5 : 2.0);
        }
    }

    /** Ist die Schichtmitte maßgebend, darf die Tabelle ohne sie das nicht verschweigen. */
    @Test
    public void tellsIfTheMiddleOfALayerIsDecisive() throws Exception {
        FileObject file = FileUtil.createMemoryFileSystem().getRoot().createData("criterion");
        file.setAttribute("displayName", "K");
        file.setAttribute("description", "");
        for (String color : new String[]{"color.r", "color.g", "color.b"}) {
            file.setAttribute(color, "0.5");
        }
        DefaultMaterial material = new DefaultMaterial("m", "M", 141000.0, 9340.0, 0.35, 4500.0, 0.0, false);
        material.setRParTen(100.0);
        material.setRParCom(100.0);
        material.setRNorTen(100.0);
        material.setRNorCom(100.0);
        material.setRShear(100.0);
        Laminat laminat = new Laminat("l", "Laminat", false);
        laminat.addLayer(new DataLayer("1", "", material, 0.0, 1.0, new NotConvex(file)));
        CalculationModuleData data = new CalculationModuleData(laminat);
        EventQueue.invokeAndWait(() -> {
            CLT_CalculationTopComponent window = new CLT_CalculationTopComponent(data);
            // Ohne Last sind alle Stellen gleich
            assertEquals(List.of(), notes(window));
            data.getDataHolder().getLoad().setM_x(10.0);
            assertEquals(1, notes(window).size());
            assertTrue(notes(window).toString(), notes(window).get(0).replace(',', '.').contains("1.5"));
            for (Component c : all(window)) {
                if (c instanceof JCheckBox box && "middle".equals(box.getName())) {
                    box.doClick();
                }
            }
            assertEquals(List.of(), notes(window));
        });
    }

    private static List<String> notes(Container window) {
        return all(window).stream().filter(c -> "notes".equals(c.getName()) && c.isVisible()).map(c -> ((JLabel) c).getText()).toList();
    }

    private static List<Component> all(Container parent) {
        List<Component> found = new ArrayList<>();
        for (Component c : parent.getComponents()) {
            found.add(c);
            if (c instanceof Container container) {
                found.addAll(all(container));
            }
        }
        return found;
    }
}
