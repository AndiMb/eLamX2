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
package de.elamx.sandwich;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_Layer;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.Puck;
import java.util.concurrent.CancellationException;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.Before;
import org.junit.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

import static org.junit.Assert.*;
import static org.junit.Assume.assumeTrue;

/** Vergleicht die Nachweise mit Laminattheorie und Handformeln. */
public class SandwichCalculatorTest {

    private static final double STRENGTH = 200.0;
    private static final double E = 70000.0;
    private static final double NUE = 0.3;

    private final SandwichInput input = new SandwichInput();
    private Criterion criterion;

    @Before
    public void setUp() throws Exception {
        // In der CI muss der Kern da sein, sonst würde sein Fehlen nicht auffallen
        assumeTrue("Rust-Kern nicht gebaut", SandwichCalculator.isAvailable() || System.getenv("CI") != null);
        FileObject file = FileUtil.createMemoryFileSystem().getRoot().createData("criterion");
        file.setAttribute("displayName", "Puck");
        file.setAttribute("description", "");
        for (String color : new String[]{"color.r", "color.g", "color.b"}) {
            file.setAttribute(color, "0.5");
        }
        criterion = new Puck(file);
        input.set(Quantity.PRESSURE, 0.0);
        input.setMesh(MeshQuality.COARSE);
    }

    private static DefaultMaterial strengths(DefaultMaterial m, double parallel, double normal, double shear) {
        m.setRParTen(parallel);
        m.setRParCom(parallel);
        m.setRNorTen(normal);
        m.setRNorCom(normal);
        m.setRShear(shear);
        m.putAdditionalValue(Puck.PSPD, 0.3);
        m.putAdditionalValue(Puck.PSPZ, 0.35);
        m.putAdditionalValue(Puck.A0, 0.5);
        m.putAdditionalValue(Puck.LAMBDA_MIN, 0.5);
        return m;
    }

    private static DefaultMaterial metal() {
        return strengths(new DefaultMaterial("iso", "Blech", E, E, NUE, E / 2.0 / (1.0 + NUE), 2.7e-9, false), STRENGTH, STRENGTH, STRENGTH / Math.sqrt(3.0));
    }

    private static DefaultMaterial carbon() {
        return strengths(new DefaultMaterial("cfk", "CFK", 140000.0, 9000.0, 0.3, 4600.0, 1.6e-9, false), 1500.0, 50.0, 70.0);
    }

    private Laminat laminat(DefaultMaterial material, double thickness, double... angles) {
        Laminat laminat = new Laminat("laminat", "Laminat", false);
        for (double angle : angles) {
            DataLayer layer = new DataLayer("layer", "Lage", material, angle, thickness);
            layer.setCriterion(criterion);
            laminat.addLayer(layer);
        }
        return laminat;
    }

    private CLT_Laminate laminate(DefaultMaterial material, double thickness, double... angles) {
        return new CLT_Laminate(laminat(material, thickness, angles));
    }

    private double reserve(SandwichResult result, Check check) {
        return result.getReserves().get(check).value();
    }

    private void core(CoreTemplate template) {
        template.getValues().forEach(input::set);
    }

    /** Reihenfolge der Schichten wie in der Laminattheorie: die erste liegt oben. */
    @Test
    public void faceStiffnessMatchesLaminateTheory() {
        CLT_Laminate laminate = laminate(carbon(), 0.25, 0.0, 30.0, 90.0);
        Face face = new Face(laminate, false);
        Face mirrored = new Face(laminate, true);
        for (int i = 0; i < 3; i++) {
            assertArrayEquals(laminate.getAMatrix()[i], face.a[i], 1.0E-6);
            assertArrayEquals(laminate.getBMatrix()[i], face.b[i], 1.0E-6);
            assertArrayEquals(laminate.getDMatrix()[i], face.d[i], 1.0E-6);
            for (int j = 0; j < 3; j++) {
                assertEquals(-face.b[i][j], mirrored.b[i][j], 1.0E-6);
            }
        }
        assertTrue(Math.abs(face.b[0][0]) > 100.0);
    }

    /** Lasten in der Ebene: gleiche Reservefaktoren wie ein Laminat mit dem Kern als Schicht. */
    @Test
    public void membraneLoadsMatchLaminateTheory() {
        CLT_Laminate top = laminate(carbon(), 0.25, 0.0, 45.0, -45.0, 90.0);
        double[] n = {-60.0, 25.0, 15.0};
        input.set(Quantity.NX, n[0]);
        input.set(Quantity.NY, n[1]);
        input.set(Quantity.NXY, n[2]);
        SandwichResult result = SandwichCalculator.calculate(input, top, null);

        Laminat whole = laminat(carbon(), 0.25, 0.0, 45.0, -45.0, 90.0);
        DefaultMaterial core = new DefaultMaterial("kern", "Kern", 70.0, 70.0, 0.3, 20.0, 0.0, false);
        whole.addLayer(new DataLayer("kern", "Kern", core, 0.0, 10.0));
        whole.setSymmetric(true);
        CLT_Laminate reference = new CLT_Laminate(whole);
        double[] strain = new double[6];
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                strain[i] += reference.getInvABDMatrix()[i][j] * n[j];
            }
        }
        double expected = Double.POSITIVE_INFINITY;
        for (CLT_Layer layer : reference.getCLTLayers()) {
            if (layer.getLayer().getMaterial() != core) {
                expected = Math.min(expected, criterion.getReserveFactor(layer.getLayer().getMaterial(), layer.getLayer(),
                        layer.getStressState(strain, 0.0, 0.0, CLT_Layer.POSITION_MIDDLE, false)[0]).getMinimalReserveFactor());
            }
        }
        assertEquals(expected, reserve(result, Check.FACE_TOP), 1.0E-6 * expected);
        assertEquals(expected, reserve(result, Check.FACE_BOTTOM), 1.0E-6 * expected);
        assertEquals(Double.POSITIVE_INFINITY, reserve(result, Check.CORE_SHEAR), 0.0);
        assertEquals(0.0, result.getDeflection(), 0.0);
        assertEquals(2.0 * 1.6e-9 + 20.0 * 6.0e-11, result.getAreaWeight(), 1.0E-15);
    }

    /** Vierpunktbiegung: zwischen den Stempeln M/(d t), außen Schub Q/d */
    @Test
    public void fourPointBending() {
        double b = 60.0;
        double force = 400.0;
        double d = 21.0;
        double span = 400.0;
        double loadSpan = 200.0;
        input.setStructure(Structure.BENDING);
        input.setMesh(MeshQuality.MEDIUM);
        input.set(Quantity.WIDTH, b);
        input.set(Quantity.SUPPORT_SPAN, span);
        input.set(Quantity.LOAD_SPAN, loadSpan);
        input.set(Quantity.FORCE, force);
        input.set(Quantity.CORE_SHEAR_L, 1.0);
        SandwichResult result = SandwichCalculator.calculate(input, laminate(metal(), 1.0, 0.0), null);

        double bending = E * (d * d / 2.0 + 1.0 / 6.0) + 70.0 * Math.pow(20.0, 3) / 12.0;
        double shear = 20.0 * d * d / 20.0;
        double a = (span - loadSpan) / 2.0;
        double line = force / 2.0 / b;
        double deflection = -(line * a * (3.0 * span * span - 4.0 * a * a) / 24.0 / bending + line * a / shear);
        assertEquals(deflection, result.getDeflection(), 0.04 * Math.abs(deflection));

        int nx = result.getX().length;
        int ny = result.getY().length;
        double stress = line * a / d;
        // Größte Faserspannung der dünnen Deckschicht liegt nur wenig über dem Mittelwert
        assertEquals(STRENGTH / stress, result.getFieldReserve(SandwichResult.BOTTOM, nx / 2, ny / 2), 0.1 * STRENGTH / stress);
        int quarter = 0;
        while (result.getX()[quarter] < -(span + loadSpan) / 4.0) {
            quarter++;
        }
        assertEquals(d / line, result.getFieldReserve(SandwichResult.MIDDLE, quarter, ny / 2), 0.05 * d / line);
        // Der Kern steht unter den Stempeln unter Druck
        double pressure = force / 2.0 / (b * 10.0);
        double crushing = 0.9 / pressure;
        // Die Deckschicht verteilt den Druck über die Stempelbreite hinaus
        assertTrue(reserve(result, Check.CORE_NORMAL) > crushing && reserve(result, Check.CORE_NORMAL) < 3.0 * crushing);
        assertFalse(result.getReserves().containsKey(Check.BUCKLING));
    }

    /** Bild und Legende zeigten die Verschiebung ab den Ecken der Probe, nicht ab den Auflagern. */
    @Test
    public void bendingSpecimenRestsOnItsSupports() {
        input.setStructure(Structure.BENDING);
        input.set(Quantity.WIDTH, 60.0);
        input.set(Quantity.SUPPORT_SPAN, 400.0);
        input.set(Quantity.LOAD_SPAN, 200.0);
        input.set(Quantity.FORCE, 400.0);
        SandwichResult result = SandwichCalculator.calculate(input, laminate(carbon(), 0.25, 0.0, 45.0), laminate(carbon(), 0.25, 0.0, 90.0));
        double[] x = result.getX();
        double[] y = result.getY();
        int middle = y.length / 2;
        double deflection = result.getDeflection();
        assertTrue(deflection < -0.1);
        double small = 1.0E-9 * Math.abs(deflection);
        double smallest = 0.0;
        for (int i = 0; i < x.length; i++) {
            double w = result.getDisplacement(SandwichResult.MIDDLE, i, middle, 2);
            smallest = Math.min(smallest, w);
            if (Math.abs(Math.abs(x[i]) - 200.0) < 1.0E-9) {
                assertEquals(0.0, w, small);
            } else if (x[i] == 0.0) {
                assertEquals(deflection, w, small);
            } else if (Math.abs(x[i]) > 200.0) {
                // Der Überstand hebt sich
                assertTrue(w > 0.0);
            }
        }
        // Mit diesem Wert beschriftet die Legende die Farben
        assertEquals(deflection, smallest, 0.01 * Math.abs(deflection));
        // Die Verschiebung ist eine Starrkörperbewegung: An den Auflagern kippt die Probe im Mittel nicht um die x-Achse
        double tilt = 0.0;
        for (int i = 0; i < x.length; i++) {
            if (Math.abs(Math.abs(x[i]) - 200.0) < 1.0E-9) {
                tilt += result.getDisplacement(SandwichResult.MIDDLE, i, y.length - 1, 2) - result.getDisplacement(SandwichResult.MIDDLE, i, 0, 2);
            }
        }
        assertEquals(0.0, tilt, small);
    }

    /** Beulwert der schubweichen Platte, Knittern und Zellbeulen unter reinem Druck */
    @Test
    public void stabilityOfACompressedPlate() {
        core(CoreTemplate.ALUMINIUM_HONEYCOMB);
        input.set(Quantity.NX, -100.0);
        double t = 0.5;
        SandwichResult result = SandwichCalculator.calculate(input, laminate(metal(), t, 0.0), null);
        double stress = 100.0 / (2.0 * t + 0.1 * 20.0 / E);
        double plate = E / (1.0 - NUE * NUE);
        assertEquals(2.0 * plate * Math.pow(t / 4.8, 2) / stress, reserve(result, Check.DIMPLING_TOP), 1.0E-3 * plate / stress);
        double honeycomb = Math.sqrt(plate * 1000.0 * t / 20.0) / stress;
        assertEquals(0.33 * honeycomb, reserve(result, Check.WRINKLING_FORMULA_TOP), 1.0E-3 * honeycomb);
        // Die ideale Struktur knittert erst später
        assertEquals(0.82 * honeycomb, reserve(result, Check.WRINKLING_TOP), 0.06 * honeycomb);
        assertEquals(reserve(result, Check.WRINKLING_TOP), reserve(result, Check.WRINKLING_BOTTOM), 1.0E-3 * honeycomb);
        assertTrue(reserve(result, Check.BUCKLING) > 1.0);
        assertTrue(result.getWarnings().toString(), result.getWarnings().isEmpty());
        assertEquals(result.getEigenvalues()[0], reserve(result, Check.BUCKLING), 0.0);
    }

    /** Schaum: Hoff mit 0,5, die ideale Struktur liegt bei etwa 0,9 */
    @Test
    public void wrinklingOnFoam() {
        input.set(Quantity.NX, -100.0);
        input.set(Quantity.CORE_THICKNESS, 40.0);
        double t = 0.5;
        SandwichResult result = SandwichCalculator.calculate(input, laminate(metal(), t, 0.0), null);
        double stress = 100.0 / (2.0 * t + 70.0 * 40.0 / E);
        double hoff = Math.cbrt(E / (1.0 - NUE * NUE) * 70.0 * 20.0) / stress;
        assertEquals(0.5 * hoff, reserve(result, Check.WRINKLING_FORMULA_TOP), 1.0E-3 * hoff);
        double factor = reserve(result, Check.WRINKLING_TOP) / hoff;
        assertTrue("" + factor, factor > 0.75 && factor < 1.0);
        assertFalse(result.getReserves().containsKey(Check.DIMPLING_TOP));
    }

    /** Last, Lagen und Kern um 90 Grad gedreht: gleiches Knittern */
    @Test
    public void wrinklingDoesNotDependOnTheCoordinates() {
        core(CoreTemplate.ALUMINIUM_HONEYCOMB);
        input.set(Quantity.LENGTH, 400.0);
        input.set(Quantity.WIDTH, 400.0);
        input.set(Quantity.NX, -100.0);
        SandwichResult first = SandwichCalculator.calculate(input, laminate(carbon(), 0.125, 0.0, 45.0, -45.0), null);
        input.set(Quantity.NX, 0.0);
        input.set(Quantity.NY, -100.0);
        input.set(Quantity.CORE_ANGLE, 90.0);
        SandwichResult second = SandwichCalculator.calculate(input, laminate(carbon(), 0.125, 90.0, -45.0, 45.0), null);
        for (Check check : first.getReserves().keySet()) {
            double value = reserve(first, check);
            assertEquals(check.name(), value, reserve(second, check), 1.0E-3 * Math.abs(value));
        }
    }

    /** Die gespiegelte Deckschicht ist dieselbe wie ein eigenes Laminat mit umgekehrter Folge. */
    @Test
    public void ownLaminateForTheLowerFace() {
        input.set(Quantity.PRESSURE, 0.005);
        SandwichResult mirrored = SandwichCalculator.calculate(input, laminate(carbon(), 0.25, 0.0, 45.0), null);
        SandwichResult own = SandwichCalculator.calculate(input, laminate(carbon(), 0.25, 0.0, 45.0), laminate(carbon(), 0.25, 45.0, 0.0));
        SandwichResult other = SandwichCalculator.calculate(input, laminate(carbon(), 0.25, 0.0, 45.0), laminate(carbon(), 0.25, 0.0, 45.0));
        assertTrue(mirrored.getDeflection() > 0.0);
        assertEquals(mirrored.getDeflection(), own.getDeflection(), 1.0E-9);
        assertEquals(reserve(mirrored, Check.FACE_BOTTOM), reserve(own, Check.FACE_BOTTOM), 1.0E-6);
        assertNotEquals(reserve(mirrored, Check.FACE_BOTTOM), reserve(other, Check.FACE_BOTTOM), 1.0E-3);
    }

    @Test
    public void withoutLoadNothingIsCritical() {
        SandwichResult result = SandwichCalculator.calculate(input, laminate(metal(), 1.0, 0.0), null);
        assertNull(result.getCriticalCheck());
        assertEquals(0.0, result.getDeflection(), 0.0);
    }

    /** Unter Zug liegen die Beulwerte sehr hoch. Früher brach die ganze Berechnung ab, weil keiner genau genug war. */
    @Test
    public void tensionLeavesAllChecks() {
        input.set(Quantity.NX, 0.22660457);
        input.set(Quantity.PRESSURE, 0.00798802);
        input.setEdge(0, EdgeSupport.CLAMPED);
        input.setEdge(2, EdgeSupport.CLAMPED);
        SandwichResult result = SandwichCalculator.calculate(input, laminate(carbon(), 0.0855308489480157, 22.889111880831607), null);
        assertTrue(result.getReserves().containsKey(Check.FACE_TOP) && result.getReserves().containsKey(Check.CORE_SHEAR));
        assertTrue("" + reserve(result, Check.BUCKLING), reserve(result, Check.BUCKLING) > 1.0E4);
        assertTrue(result.getDeflection() > 0.0);
    }

    @Test
    public void inadmissibleFaceIsRefused() {
        DefaultMaterial swapped = strengths(new DefaultMaterial("cfk", "CFK", 9000.0, 140000.0, 0.3, 4600.0, 1.6e-9, false), 1500.0, 50.0, 70.0);
        input.set(Quantity.PRESSURE, 0.01);
        assertThrows(ArithmeticException.class, () -> SandwichCalculator.calculate(input, laminate(swapped, 0.25, 0.0), null));
        assertThrows(ArithmeticException.class, () -> SandwichCalculator.calculate(input, laminate(carbon(), 0.25, 0.0), laminate(swapped, 0.25, 0.0)));
    }

    @Test
    public void missingStrengthIsReported() {
        DefaultMaterial material = metal();
        material.setRShear(0.0);
        input.set(Quantity.PRESSURE, 0.01);
        SandwichResult result = SandwichCalculator.calculate(input, laminate(material, 1.0, 0.0), null);
        assertFalse(result.getReserves().containsKey(Check.FACE_TOP));
        assertEquals(2, result.getWarnings().size());
        assertTrue(Double.isNaN(result.getFieldReserve(SandwichResult.TOP, 0, 0)));
        assertEquals(Check.CORE_SHEAR, result.getCriticalCheck());
    }

    private void assertRefused(String key) {
        try {
            SandwichCalculator.calculate(input, laminate(metal(), 1.0, 0.0), null);
            fail();
        } catch (ArithmeticException ex) {
            assertEquals(org.openide.util.NbBundle.getMessage(SandwichCalculator.class, key), ex.getMessage());
        }
    }

    @Test
    public void impossibleInputIsRefused() {
        for (int edge = 1; edge < SandwichInput.EDGES; edge++) {
            input.setEdge(edge, EdgeSupport.FREE);
        }
        assertRefused("Error.support");
        input.setEdge(0, EdgeSupport.CLAMPED);
        assertNull(SandwichCalculator.getInputError(input));
        input.set(Quantity.CORE_NULW, 5.0);
        assertRefused("KernelException.INPUT");
        input.setStructure(Structure.BENDING);
        input.set(Quantity.SUPPORT_SPAN, 495.0);
        assertRefused("Error.span");
        input.set(Quantity.SUPPORT_SPAN, 400.0);
        input.set(Quantity.LOAD_SPAN, 5.0);
        assertRefused("Error.loadspan");
    }

    @Test
    public void interruptCancels() throws Exception {
        input.setMesh(MeshQuality.FINE);
        input.set(Quantity.NX, -1.0);
        CLT_Laminate face = laminate(metal(), 1.0, 0.0);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Thread thread = new Thread(() -> {
            try {
                SandwichCalculator.calculate(input, face, null);
            } catch (Throwable ex) {
                failure.set(ex);
            }
        });
        thread.start();
        Thread.sleep(200);
        thread.interrupt();
        thread.join(60000);
        assertTrue("" + failure.get(), failure.get() instanceof CancellationException);
    }
}
