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
package de.elamx.laminate.addFailureCriteriaAutodesk;

import de.elamx.laminate.Material;
import de.elamx.laminate.failure.QuadraticCriterion;
import org.openide.filesystems.FileObject;

/**
 *
 * @author Tim Dorau
 */


public class AutodeskTsaiWu extends QuadraticCriterion {

    public static final String F12_STAR = AutodeskTsaiWu.class.getName() + ".f12star";
    public static final String SIG_BIAX = AutodeskTsaiWu.class.getName() + ".sigbiax";

    public static AutodeskTsaiWu getDefault(FileObject obj) {
        AutodeskTsaiWu LSDtw = new AutodeskTsaiWu(obj);

        return LSDtw;
    }

    public AutodeskTsaiWu(FileObject obj) {
        super(obj);
    }

    /** Eine gleichachsige Festigkeit hat Vorrang vor f12*. */
    @Override
    protected double getF12(Material material) {
        double sig_biax = material.getAdditionalValue(SIG_BIAX);
        if (sig_biax > 0) {
            return getBiaxialF12(material, sig_biax);
        }
        return getNormalizedF12(material, material.getAdditionalValue(F12_STAR));
    }

    @Override
    public String getInputError(Material material) {
        String error = super.getInputError(material);
        double sig_biax = material.getAdditionalValue(SIG_BIAX);
        return error == null && sig_biax > 0 ? getBiaxialError(material, sig_biax) : error;
    }
}
