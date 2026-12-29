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

import de.elamx.laminate.DefaultMaterial;
import java.awt.EventQueue;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.prefs.AbstractPreferences;
import java.util.prefs.Preferences;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class MaterialValuesTest {

    /** Die Steifigkeiten blieben auf den Vorgaben, Kriterien wie maximale Dehnung wurden damit falsch gezeichnet. */
    @Test
    public void copyTakesStiffnessesAndStrengths() {
        DefaultMaterial target = MaterialValues.load(new MemoryPreferences(), "target");
        MaterialValues.copy(material(), target);
        check(target);
    }

    @Test
    public void storedValuesAreRestored() {
        Preferences preferences = new MemoryPreferences();
        MaterialValues.store(material(), preferences);
        check(MaterialValues.load(preferences, "restored"));
    }

    @Test
    public void manyChangesUpdateOnce() throws Exception {
        AtomicInteger count = new AtomicInteger();
        CollectedUpdate update = new CollectedUpdate(count::incrementAndGet);
        EventQueue.invokeAndWait(() -> {
            for (int ii = 0; ii < 20; ii++) {
                update.request();
            }
        });
        EventQueue.invokeAndWait(() -> assertEquals(1, count.get()));
        update.request();
        EventQueue.invokeAndWait(() -> assertEquals(2, count.get()));
    }

    private static DefaultMaterial material() {
        DefaultMaterial m = new DefaultMaterial("2", "source", 1.0, 2.0, 0.3, 4.0, 5.0, false);
        m.setRParTen(6.0);
        m.setRParCom(7.0);
        m.setRNorTen(8.0);
        m.setRNorCom(9.0);
        m.setRShear(10.0);
        return m;
    }

    private static void check(DefaultMaterial m) {
        assertEquals(1.0, m.getEpar(), 0.0);
        assertEquals(2.0, m.getEnor(), 0.0);
        assertEquals(0.3, m.getNue12(), 0.0);
        assertEquals(4.0, m.getG(), 0.0);
        assertEquals(6.0, m.getRParTen(), 0.0);
        assertEquals(7.0, m.getRParCom(), 0.0);
        assertEquals(8.0, m.getRNorTen(), 0.0);
        assertEquals(9.0, m.getRNorCom(), 0.0);
        assertEquals(10.0, m.getRShear(), 0.0);
    }

    /** Hält die Werte nur im Speicher. */
    private static class MemoryPreferences extends AbstractPreferences {

        private final Map<String, String> values = new HashMap<>();

        MemoryPreferences() {
            super(null, "");
        }

        @Override
        protected void putSpi(String key, String value) {
            values.put(key, value);
        }

        @Override
        protected String getSpi(String key) {
            return values.get(key);
        }

        @Override
        protected void removeSpi(String key) {
            values.remove(key);
        }

        @Override
        protected void removeNodeSpi() {
        }

        @Override
        protected String[] keysSpi() {
            return values.keySet().toArray(String[]::new);
        }

        @Override
        protected String[] childrenNamesSpi() {
            return new String[0];
        }

        @Override
        protected AbstractPreferences childSpi(String name) {
            throw new UnsupportedOperationException();
        }

        @Override
        protected void syncSpi() {
        }

        @Override
        protected void flushSpi() {
        }
    }

    /** NetBeans schreibt sonst für jede unbekannte Eigenschaft eine Ausnahme in das Protokoll. */
    @Test
    public void nodeReportsOnlyItsOwnProperties() {
        DefaultMaterial shown = new DefaultMaterial("a", "", 1.0, 1.0, 0.1, 1.0, 1.0, false);
        StrengthNode node = new StrengthNode(shown);
        java.util.Set<String> known = new java.util.HashSet<>();
        for (org.openide.nodes.Node.PropertySet set : node.getPropertySets()) {
            for (org.openide.nodes.Node.Property<?> property : set.getProperties()) {
                known.add(property.getName());
            }
        }
        java.util.List<String> reported = new java.util.ArrayList<>();
        node.addPropertyChangeListener(event -> reported.add(event.getPropertyName()));
        DefaultMaterial source = new DefaultMaterial("b", "", 2.0, 3.0, 0.2, 4.0, 1.0, false);
        source.setRParTen(5.0);
        MaterialValues.copy(source, shown);

        org.junit.Assert.assertTrue(reported.contains(DefaultMaterial.PROP_RPARTEN));
        reported.removeAll(known);
        org.junit.Assert.assertEquals(java.util.List.of(), reported);
    }
}
