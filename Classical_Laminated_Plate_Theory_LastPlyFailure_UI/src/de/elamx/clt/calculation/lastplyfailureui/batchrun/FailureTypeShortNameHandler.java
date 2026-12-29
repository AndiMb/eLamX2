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
package de.elamx.clt.calculation.lastplyfailureui.batchrun;

import de.elamx.laminate.failure.ReserveFactor;
import java.util.HashMap;
import java.util.Map;

/**
 *
 * @author Andreas Hauffe
 */
public class FailureTypeShortNameHandler {

    private static FailureTypeShortNameHandler instance;

    public static final FailureTypeShortNameHandler getInstance() {
        if (instance == null) {
            instance = new FailureTypeShortNameHandler();
        }
        return instance;
    }
    
    private final Map<Integer, String> shortNameMap = new HashMap<>();

    private FailureTypeShortNameHandler() {
        shortNameMap.put(ReserveFactor.UNDAMAGED, "-");
        shortNameMap.put(ReserveFactor.FIBER_FAILURE, "FF");
        shortNameMap.put(ReserveFactor.MATRIX_FAILURE, "IFF");
        shortNameMap.put(ReserveFactor.GENERAL_MATERIAL_FAILURE, "GMF");
    }
    
    public String getShortNameForFailureType(Integer type){
        return shortNameMap.get(type);
    }
}
