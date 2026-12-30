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
package de.elamx.failureview3d;

import static org.junit.Assert.assertEquals;

import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Input;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.calculation.LayerResultContainer;
import de.elamx.failureview3d.stressstateview.StressStateViewTopComponent;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.ReserveFactor;
import java.awt.Component;
import java.awt.EventQueue;
import org.junit.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

public class StressStateViewTest {

    private static class Sphere extends Criterion {

        Sphere(FileObject file) {
            super(file);
        }

        @Override
        public ReserveFactor getReserveFactor(Material material, Layer layer, StressStrainState state) {
            double[] s = state.getStress();
            return new ReserveFactor("", 100.0 / Math.sqrt(s[0] * s[0] + s[1] * s[1] + s[2] * s[2]));
        }
    }

    /** Der Körper zeigt das erste Kriterium bei voller Last; ist mehr nachzuweisen, muss es dabeistehen. */
    @Test
    public void tellsWhatTheBodyLeavesOut() throws Exception {
        FileObject file = FileUtil.createMemoryFileSystem().getRoot().createData("sphere");
        file.setAttribute("displayName", "Sphere");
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
        assertEquals(false, isNoteVisible(new DataLayer("1", "", material, 0.0, 1.0, new Sphere(file))));
        DataLayer layer = new DataLayer("1", "", material, 0.0, 1.0, new Sphere(file));
        layer.setCriterionLevel(1.5);
        assertEquals(true, isNoteVisible(layer));
    }

    private static boolean isNoteVisible(DataLayer layer) throws Exception {
        Laminat laminat = new Laminat("l", "Laminat", false);
        laminat.addLayer(layer);
        CLT_Input input = new CLT_Input();
        input.getLoad().setN_x(10.0);
        CLT_Laminate laminate = new CLT_Laminate(laminat);
        CLT_Calculator.determineValues(laminate, input.getLoad(), input.getStrains(), input.isUseStrains());
        LayerResultContainer result = new LayerResultContainer(
                CLT_Calculator.getLayerResults(laminate, input.getLoad(), input.getStrains(), input.isUseStrains(), false)[0]);
        boolean[] visible = new boolean[1];
        EventQueue.invokeAndWait(() -> {
            StressStateViewTopComponent window = new StressStateViewTopComponent(result);
            for (Component c : window.getComponents()) {
                visible[0] |= "notes".equals(c.getName()) && c.isVisible();
            }
        });
        return visible[0];
    }
}
