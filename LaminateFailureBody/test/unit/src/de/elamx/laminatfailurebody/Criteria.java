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

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileSystem;
import org.openide.filesystems.XMLFileSystem;

/**
 * Alle registrierten Versagenskriterien und die Vorgaben ihrer Zusatzwerte,
 * gelesen aus den layer.xml der Module.
 */
final class Criteria {

    private static final String[] PACKAGES = {"", "/addFailureCriteria", "/addFailureCriteriaMetal",
        "/addFailureCriteriaAbaqus", "/addFailureCriteriaAnsys", "/addFailureCriteriaAutodesk", "/addFailureCriteriaLSDYNA"};

    private static final Map<String, Criterion> CRITERIA = new TreeMap<>();

    static {
        try {
            for (String p : PACKAGES) {
                FileSystem fs = new XMLFileSystem(Criteria.class.getResource("/de/elamx/laminate" + p + "/layer.xml"));
                for (FileObject fo : fs.findResource("elamx/failurecriteria").getChildren()) {
                    CRITERIA.put(fo.getName(), (Criterion) fo.getAttribute("instanceCreate"));
                }
                FileObject values = fs.findResource("elamx/additionalMaterialValues");
                if (values != null) {
                    for (FileObject fo : values.getChildren()) {
                        Double value = Double.valueOf((String) fo.getAttribute("defaultValue"));
                        Material.putDefaultAdditionlValue(fo.getName(), value, "", "", "", null, null);
                    }
                }
            }
        } catch (Exception ex) {
            throw new ExceptionInInitializerError(ex);
        }
    }

    private Criteria() {
    }

    static Collection<String> names() {
        return CRITERIA.keySet();
    }

    static Criterion get(String name) {
        return CRITERIA.get(name);
    }

    static boolean isMetal(String name) {
        return name.equals("vonMises") || name.equals("Tresca");
    }

    /** CFK, für die Kriterien für Metalle ein isotropes Material */
    static DefaultMaterial material(String name) {
        return isMetal(name) ? isotropic() : cfrp();
    }

    static DefaultMaterial cfrp() {
        return material(141000.0, 9340.0, 0.35, 4500.0, 2080.0, 1250.0, 60.0, 140.0, 110.0);
    }

    static DefaultMaterial isotropic() {
        return material(70000.0, 70000.0, 0.3, 70000.0 / 2.6, 300.0, 300.0, 300.0, 300.0, 170.0);
    }

    private static DefaultMaterial material(double ePar, double eNor, double nue, double g, double xt, double xc, double yt, double yc, double s) {
        DefaultMaterial m = new DefaultMaterial("1", "Test", ePar, eNor, nue, g, 0.0, false);
        m.setRParTen(xt);
        m.setRParCom(xc);
        m.setRNorTen(yt);
        m.setRNorCom(yc);
        m.setRShear(s);
        return m;
    }

    static StressStrainState state(Material m, double... stress) {
        double[] strain = {
            stress[0] / m.getEpar() - m.getNue12() * stress[1] / m.getEpar(),
            stress[1] / m.getEnor() - m.getNue12() * stress[0] / m.getEpar(),
            stress[2] / m.getG()};
        return new StressStrainState(stress, strain);
    }

    static ReserveFactor evaluate(String name, Material m, double... stress) {
        return get(name).getReserveFactor(m, null, state(m, stress));
    }

    static double rf(String name, Material m, double... stress) {
        return get(name).getCheckedReserveFactor(m, null, state(m, stress)).getMinimalReserveFactor();
    }
}
