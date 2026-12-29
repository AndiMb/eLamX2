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
package de.elamx.laminate.addFailureCriteriaAbaqus;

import de.elamx.laminate.failure.TsaiHillCriterion;
import org.openide.filesystems.FileObject;

/**
 * Diese Klasse ist die Implementierung des Azzi-Tsai-Hill-Kriteriums.
 *
 * @author Andres Hauffe modifiziert Tim Dorau
 */
public class AbaqusAzziTsaiHill extends TsaiHillCriterion {

    public static AbaqusAzziTsaiHill getDefault(FileObject obj) {
        AbaqusAzziTsaiHill ath = new AbaqusAzziTsaiHill(obj);

        return ath;
    }

    public AbaqusAzziTsaiHill(FileObject obj) {
        super(obj);
    }

    @Override
    protected double getInteraction(double F12, double sigmaPar, double sigmaNor) {
        return 2.0 * F12 * Math.abs(sigmaPar * sigmaNor);
    }
}
