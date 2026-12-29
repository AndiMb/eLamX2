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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import de.elamx.clt.CLT_Laminate;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javax.swing.JButton;
import org.junit.Before;
import org.junit.Test;

public class LaminateCalculationTest {

    private final DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), "Mat", 141000.0, 9340.0, 0.35, 4500.0, 1.7E-9, false);
    private final DataLayer layer = new DataLayer(UUID.randomUUID().toString(), "Lage", material, 45.0, 0.125);
    private final Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Laminat", false);
    private final JButton button = new JButton();
    /** Wird auf dem EDT gefüllt; {@code null} steht für „verworfen“. */
    private final List<Double> results = new ArrayList<>();
    private final CountDownLatch delivered = new CountDownLatch(1);
    private LaminateCalculation<Double> calculation;

    @Before
    public void setUp() throws Exception {
        laminat.addLayers(List.of(layer));
        EventQueue.invokeAndWait(() -> calculation = new LaminateCalculation<>(laminat, button, r -> {
            results.add(r);
            delivered.countDown();
        }));
    }

    private void calculate() throws Exception {
        EventQueue.invokeAndWait(() -> {
            calculation.start("Test", CLT_Laminate::getTges);
            assertFalse(button.isEnabled());
        });
        assertTrue(delivered.await(10, TimeUnit.SECONDS));
        EventQueue.invokeAndWait(() -> {
            assertTrue(button.isEnabled());
            assertEquals(List.of(0.125), results);
            results.clear();
        });
    }

    private void change(Runnable change, Double... expected) throws Exception {
        EventQueue.invokeAndWait(() -> {
            change.run();
            assertEquals(Arrays.asList(expected), results);
        });
    }

    @Test
    public void discardsTheResultAfterALaminateChange() throws Exception {
        calculate();
        change(() -> layer.setAngle(30.0), (Double) null);
        change(() -> layer.setAngle(20.0), (Double) null);
    }

    @Test
    public void discardsTheResultAfterAMaterialChange() throws Exception {
        calculate();
        change(() -> material.setEpar(100000.0), (Double) null);
    }

    @Test
    public void discardsTheResultAfterAnInputChange() throws Exception {
        calculate();
        change(() -> calculation.propertyChange(null), (Double) null);
    }

    @Test
    public void keepsTheResultWhenOnlyTheNameChanges() throws Exception {
        calculate();
        change(() -> laminat.setName("Neuer Name"));
        change(() -> material.setName("Neuer Name"));
    }

    @Test
    public void calculatesWithACopyAndDropsTheRunningCalculation() throws Exception {
        CountDownLatch running = new CountDownLatch(1);
        CountDownLatch interrupted = new CountDownLatch(1);
        CLT_Laminate[] used = new CLT_Laminate[1];
        EventQueue.invokeAndWait(() -> calculation.start("Test", laminate -> {
            used[0] = laminate;
            running.countDown();
            while (!Thread.currentThread().isInterrupted()) {
                Thread.onSpinWait();
            }
            interrupted.countDown();
            return 1.0;
        }));
        assertTrue(running.await(10, TimeUnit.SECONDS));
        EventQueue.invokeAndWait(() -> {
            layer.setThickness(1.0);
            assertTrue(button.isEnabled());
        });
        assertTrue(interrupted.await(10, TimeUnit.SECONDS));
        change(() -> {
        }, (Double) null);
        assertNotSame(calculation.getLaminate(), used[0]);
        assertEquals(0.125, used[0].getTges(), 0.0);
    }

    @Test
    public void closingStopsAndUnregisters() throws Exception {
        calculate();
        change(() -> calculation.close(), (Double) null);
        change(() -> layer.setAngle(30.0), (Double) null);
    }

    @Test
    public void snapshotCopiesEverythingThatMatters() throws Exception {
        EventQueue.invokeAndWait(() -> {
            laminat.setOffset(0.3);
            laminat.setInvertZ(true);
            laminat.setSymmetric(true);
            LaminateSnapshot snapshot = new LaminateSnapshot(laminat);
            assertTrue(snapshot.matches(laminat));
            CLT_Laminate expected = new CLT_Laminate(laminat);
            for (int i = 0; i < 3; i++) {
                assertArrayEquals(expected.getAMatrix()[i], snapshot.getLaminate().getAMatrix()[i], 0.0);
                assertArrayEquals(expected.getBMatrix()[i], snapshot.getLaminate().getBMatrix()[i], 0.0);
                assertArrayEquals(expected.getDMatrix()[i], snapshot.getLaminate().getDMatrix()[i], 0.0);
            }
            laminat.setOffset(0.0);
            assertFalse(snapshot.matches(laminat));
        });
    }
}
