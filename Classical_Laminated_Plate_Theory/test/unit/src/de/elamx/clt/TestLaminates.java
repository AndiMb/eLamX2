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
package de.elamx.clt;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Material;
import de.elamx.laminate.failure.Puck;
import java.io.IOException;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;

/** Laminate mit Puck als Versagenskriterium. */
final class TestLaminates {

    static final double E_PAR = 141000.0;
    static final double E_NOR = 9340.0;
    static final double THICKNESS = 0.5;

    static {
        // meldet sonst das Modul Laminate beim Start an
        Material.putDefaultAdditionlValue(Puck.PSPD, 0.3, "", "", "", 0.0, 1.0);
        Material.putDefaultAdditionlValue(Puck.PSPZ, 0.35, "", "", "", 0.0, 1.0);
        Material.putDefaultAdditionlValue(Puck.A0, 0.5, "", "", "", 0.0, 1.0);
        Material.putDefaultAdditionlValue(Puck.LAMBDA_MIN, 0.5, "", "", "", 0.0, 1.0);
    }

    private TestLaminates() {
    }

    static DefaultMaterial material() {
        DefaultMaterial material = new DefaultMaterial("m", "CFK", E_PAR, E_NOR, 0.35, 4500.0, 1.6e-9, false);
        material.setRParTen(2000.0);
        material.setRParCom(1500.0);
        material.setRNorTen(50.0);
        material.setRNorCom(200.0);
        material.setRShear(80.0);
        return material;
    }

    static Laminat laminat(DefaultMaterial material, double... angles) {
        Laminat laminat = new Laminat("l", "Laminat", false);
        for (double angle : angles) {
            laminat.addLayer(new DataLayer("s" + laminat.getNumberofLayers(), "Lage", material, angle, THICKNESS, puck()));
        }
        return laminat;
    }

    static Puck puck() {
        return new Puck(criterionFile());
    }

    /** Beschreibung eines Kriteriums wie aus der Konfiguration des Moduls */
    static FileObject criterionFile() {
        try {
            FileObject file = FileUtil.createMemoryFileSystem().getRoot().createData("puck");
            for (String color : new String[]{"color.r", "color.g", "color.b"}) {
                file.setAttribute(color, "0.5");
            }
            return file;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
