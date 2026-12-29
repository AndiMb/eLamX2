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
package de.elamx.laminate.optimization;

import de.elamx.laminate.Laminat;

/**
 *
 * @author Andreas Hauffe
 */
public interface MinimalReserveFactorCalculator {
    
    public double getMinimalReserveFactor(Laminat laminat);
    
    /**
     * Obere Schranke des Reservefaktors für alle Laminate, die mit den Lagen
     * des übergebenen Laminats beginnen. Eine Suche darf damit ganze Zweige
     * auslassen. Die Schranke muss für jede Wahl der weiteren Winkel gelten; 
     * ist keine bekannt, ist sie unendlich.
     * 
     * @param begin Laminat mit den schon festgelegten Lagen, mindestens einer
     * @param numberOfFurtherLayers Anzahl der Lagen, die noch folgen
     * @param angles Winkel, die für die weiteren Lagen erlaubt sind
     * @return kein Laminat dieses Zweigs hat einen größeren Reservefaktor
     */
    public default double getReserveFactorBound(Laminat begin, int numberOfFurtherLayers, double[] angles) {
        return Double.POSITIVE_INFINITY;
    }
    
    public boolean isSymmetricLaminateNeeded();
    
    public MinimalReserveFactorCalculator getCopy();
    
    public String getHtmlString();
}
