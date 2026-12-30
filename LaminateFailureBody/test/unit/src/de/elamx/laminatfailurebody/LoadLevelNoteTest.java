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
package de.elamx.laminatfailurebody;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.Laminat;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JRadioButton;
import org.junit.Test;

public class LoadLevelNoteTest {

    /** Der Körper für Faserbruch gilt ohne die Lastniveaus, der für Zwischenfaserbruch mit ihnen. */
    @Test
    public void finalFailureTellsThatLoadLevelsAreNotApplied() throws Exception {
        Laminat laminat = new Laminat("l", "Laminat", false);
        DataLayer layer = new DataLayer("1", "", Criteria.cfrp(), 0.0, 0.125, Criteria.get("MaxStress"));
        laminat.addLayer(layer);
        EventQueue.invokeAndWait(() -> {
            LamFailView3DTopComponent window = new LamFailView3DTopComponent(laminat);
            JLabel notes = find(window, JLabel.class).stream().filter(label -> "notes".equals(label.getName())).findFirst().orElseThrow();
            List<JRadioButton> types = find(window, JRadioButton.class);
            assertEquals(2, types.size());
            JRadioButton matrix = types.get(types.get(0).isSelected() ? 0 : 1);
            JRadioButton fibre = types.get(types.get(0).isSelected() ? 1 : 0);
            fibre.doClick();
            assertFalse(notes.isVisible());
            layer.setCriterionLevel(1.5);
            assertTrue(notes.isVisible());
            matrix.doClick();
            assertFalse(notes.isVisible());
            fibre.doClick();
            assertTrue(notes.isVisible());
        });
    }

    private static <T extends Component> List<T> find(Container parent, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component c : parent.getComponents()) {
            if (type.isInstance(c)) {
                found.add(type.cast(c));
            } else if (c instanceof Container container) {
                found.addAll(find(container, type));
            }
        }
        return found;
    }
}
