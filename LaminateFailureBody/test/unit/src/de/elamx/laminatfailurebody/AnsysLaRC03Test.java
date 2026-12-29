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

import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.Loads;
import de.elamx.clt.Strains;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.LayerMaterial;
import de.elamx.laminate.addFailureCriteriaAnsys.AnsysLaRC03;
import de.elamx.laminate.failure.Criterion;
import org.junit.Before;
import org.junit.Test;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** Die In-situ-Festigkeit hängt von der Dicke des ganzen Blocks gleicher Lagen ab, nicht von seiner Aufteilung. Das Kriterium ist in der layer.xml noch nicht freigegeben. */
public class AnsysLaRC03Test {

    private final LayerMaterial material = (LayerMaterial) Criteria.cfrp();

    private Criterion criterion;

    @Before
    public void createCriterion() throws Exception {
        FileObject file = FileUtil.createMemoryFileSystem().getRoot().createData("larc03");
        for (String name : new String[]{"displayName", "description"}) {
            file.setAttribute(name, "LaRC03");
        }
        for (String name : new String[]{"color.r", "color.g", "color.b"}) {
            file.setAttribute(name, "0.5");
        }
        criterion = AnsysLaRC03.getDefault(file);
    }

    private Laminat laminate(boolean symmetric, boolean middle, double... angleAndThickness) {
        Laminat laminate = new Laminat("l", "l", false);
        for (int ii = 0; ii < angleAndThickness.length; ii += 2) {
            laminate.addLayer(new DataLayer("" + ii, "", material, angleAndThickness[ii], angleAndThickness[ii + 1], criterion));
        }
        laminate.setSymmetric(symmetric);
        laminate.setWithMiddleLayer(middle);
        return laminate;
    }

    /** Reservefaktor der 90°-Lagen bei Zug in x-Richtung, er muss in allen gleich sein */
    private static double reserve(Laminat laminate) {
        Loads loads = new Loads();
        loads.setN_x(100.0);
        CLT_Laminate clt = new CLT_Laminate(laminate);
        Strains strains = new Strains();
        CLT_Calculator.determineValues(clt, loads, strains, new boolean[6]);
        return reserve(CLT_Calculator.getLayerResults(clt, loads, strains));
    }

    private static double reserve(CLT_LayerResult[] results) {
        double reserve = Double.NaN;
        for (CLT_LayerResult r : results) {
            if (Math.abs(r.getLayer().getAngle()) == 90.0) {
                double value = r.getRr_lower().getMinimalReserveFactor();
                assertEquals(value, Double.isNaN(reserve) ? value : reserve, 1E-9 * value);
                reserve = value;
            }
        }
        assertTrue("" + reserve, reserve > 0.0 && reserve < 1000.0);
        return reserve;
    }

    @Test
    public void equalPliesCountAsOneBlock() {
        double block = reserve(laminate(false, false, 0.0, 0.25, 90.0, 0.5, 0.0, 0.25));
        assertEquals(block, reserve(laminate(false, false, 0.0, 0.25, 90.0, 0.125, 90.0, 0.125, -90.0, 0.125, 90.0, 0.125, 0.0, 0.25)), 1E-9 * block);
        // An der Symmetrieebene liegen zwei gleiche Lagen aneinander, eine Mittellage zählt einmal
        assertEquals(block, reserve(laminate(true, false, 0.0, 0.25, 90.0, 0.125, 90.0, 0.125)), 1E-9 * block);
        assertEquals(block, reserve(laminate(true, false, 0.0, 0.25, 90.0, 0.25)), 1E-9 * block);
        assertEquals(block, reserve(laminate(true, true, 0.0, 0.25, 90.0, 0.125, 90.0, 0.25)), 1E-9 * block);
    }

    /** Ein Block am Rand ist als Ganzes nicht eingebettet. */
    @Test
    public void outerBlockIsNotEmbedded() {
        double block = reserve(laminate(true, false, 90.0, 0.25, 0.0, 0.25));
        assertEquals(block, reserve(laminate(true, false, 90.0, 0.125, 90.0, 0.125, 0.0, 0.25)), 1E-9 * block);
    }

    /** Eine Änderung an einer Lage ändert auch die Blöcke. */
    @Test
    public void changedPliesAreGroupedAnew() {
        Laminat changed = laminate(true, false, 0.0, 0.25, 90.0, 0.125, 45.0, 0.0625, 90.0, 0.0625);
        changed.getOriginalLayers().get(2).setAngle(90.0);
        assertEquals(reserve(laminate(true, false, 0.0, 0.25, 90.0, 0.25)), reserve(changed), 1E-9);
        changed.getOriginalLayers().get(2).setThickness(0.125);
        assertEquals(reserve(laminate(true, false, 0.0, 0.25, 90.0, 0.3125)), reserve(changed), 1E-9);
    }

    /** Last-Ply-Failure rechnet mit einer Kopie des Laminats. */
    @Test
    public void lastPlyFailureUsesTheBlocks() {
        CLT_LayerResult[][] block = lastPlyFailure(laminate(false, false, 0.0, 0.25, 90.0, 0.5, 0.0, 0.25));
        CLT_LayerResult[][] plies = lastPlyFailure(laminate(false, false, 0.0, 0.25, 90.0, 0.25, 90.0, 0.25, 0.0, 0.25));
        assertEquals(reserve(block[0]), reserve(plies[0]), 1E-9);
    }

    private static CLT_LayerResult[][] lastPlyFailure(Laminat laminate) {
        Loads loads = new Loads();
        loads.setN_x(100.0);
        return CLT_Calculator.determineValuesLastPlyFailure(new CLT_Laminate(laminate), loads, new Strains(), new boolean[6], 1E-6, 0.01, 1.0, false).getLayerResult();
    }
}
