/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.laminate.addFailureCriteriaMetal;

import de.elamx.laminate.Material;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.Strength;
import java.util.Set;
import org.openide.filesystems.FileObject;
import org.openide.util.NbBundle;

/**
 *
 * @author Andreas Hauffe
 */
public abstract class IsotropCriterion extends Criterion{
    
    private static final Set<Strength> REQUIRED_STRENGTHS = Set.of(Strength.PAR_TEN);

    public IsotropCriterion(FileObject obj) {
        super(obj);
    }

    /** Alle Richtungen verwenden dieselbe Festigkeit. */
    @Override
    protected Set<Strength> getRequiredStrengths() {
        return REQUIRED_STRENGTHS;
    }
    
    /** @return ob das Material isotrop ist, der Schubmodul darf um 1 % abweichen */
    static boolean isIsotropic(Material material) {
        double eps = 0.01;
        double ShearStiff = material.getEpar() / (2.0 * (1.0 + material.getNue12()));
        return material.getRParTen() == material.getRParCom()
                && material.getRNorTen() == material.getRNorCom()
                && material.getRParTen() == material.getRNorTen()
                && material.getEpar() == material.getEnor()
                && material.getNue12() == material.getNue21()
                && material.getG() <= (1.0+eps)*ShearStiff && material.getG() >= (1.0-eps)*ShearStiff;
    }

    /**
     * Name des Versagens. Bei einem nicht isotropen Material enthält er eine
     * Warnung: Der Reservefaktor wird mit der Zugfestigkeit in Faserrichtung
     * berechnet und ist dann nicht verlässlich.
     */
    protected String getFailureName(Material material, String name) {
        if (isIsotropic(material)) {
            return name;
        }
        return name + " - " + NbBundle.getMessage(IsotropCriterion.class, "Warning.nonisotropMaterial", material.getName());
    }
}
