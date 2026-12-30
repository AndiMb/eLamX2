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
package de.elamx.reducedinput.dataobjects;

import de.elamx.laminate.DataLayer;
import de.elamx.laminate.failure.Criterion;

/** Lastniveau und zweites Kriterium eines Werkstoffs oder einer Lage; nicht Angegebenes ist {@code null}. */
public class CriteriaData {

    private Double level;
    private Criterion second;
    private Double secondLevel;

    public void setLevel(Double level) {
        this.level = level;
    }

    public void setSecond(Criterion second) {
        this.second = second;
    }

    public void setSecondLevel(Double secondLevel) {
        this.secondLevel = secondLevel;
    }

    /** Setzt nur, was angegeben ist. */
    public void applyTo(DataLayer layer) {
        if (level != null) {
            layer.setCriterionLevel(level);
        }
        if (second != null) {
            layer.setSecondCriterion(second);
        }
        if (secondLevel != null) {
            layer.setSecondCriterionLevel(secondLevel);
        }
    }
}
