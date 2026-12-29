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
package de.elamx.core;

import de.elamx.hdf5.HDF5Writer;
import de.elamx.laminate.Laminat;
import java.io.PrintStream;
import java.util.List;

/**
 *
 * @author Andreas Hauffe
 */
public interface BatchRunService {
    /**
     * Rechnet alle Aufgaben des Moduls für ein Laminat und schreibt sie heraus.
     * Eine Aufgabe ohne Lösung hält die übrigen nicht auf.
     *
     * @return je Aufgabe ohne Lösung ihr Name und der Grund
     */
    public List<String> performBatchTasksAndOutput(Laminat laminate, PrintStream ps, HDF5Writer hdf5writer, String outputType);
}
