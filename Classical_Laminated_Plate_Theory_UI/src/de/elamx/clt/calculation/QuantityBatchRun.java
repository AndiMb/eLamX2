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
package de.elamx.clt.calculation;

import de.elamx.clt.CLT_Laminate;
import de.elamx.core.QuantityInput;
import de.elamx.core.RawResult;
import de.elamx.hdf5.HDF5Writer;
import de.elamx.laminate.Laminat;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import org.openide.util.NbBundle;

/** Rechnet im Batchlauf alle Berechnungen einer Art an einem Laminat. */
public final class QuantityBatchRun {

    private QuantityBatchRun() {
    }

    /**
     * @param title englische Überschrift der Textausgabe
     * @param group Gruppe im HDF5 unter dem Laminat
     * @return Meldungen zu ungelösten Berechnungen
     */
    public static <M extends QuantityModuleData<?, ?>> List<String> run(Class<M> type, Laminat laminate, PrintStream out, HDF5Writer hdf5, String title, String group) {
        List<String> unsolved = new ArrayList<>();
        for (QuantityModuleData<?, ?> data : laminate.getLookup().lookupAll(type)) {
            try {
                RawResult result = calculate(data);
                result.write(out, title, data.getName());
                if (hdf5 != null) {
                    result.write(hdf5, laminate, group, data.getName());
                }
            } catch (ArithmeticException ex) {
                unsolved.add(data.getName() + ": " + ex.getLocalizedMessage());
            }
        }
        return unsolved;
    }

    private static <I extends QuantityInput<?>, R> RawResult calculate(QuantityModuleData<I, R> data) {
        CLT_Laminate laminate = new LaminateSnapshot(data.getLaminat()).getLaminate();
        if (laminate.getCLTLayers().length == 0) {
            throw new ArithmeticException(NbBundle.getMessage(QuantityBatchRun.class, "Warning.nolaminate"));
        }
        String uuid = data.getSecondLaminate();
        return data.getRaw(data.calculate(laminate, uuid == null ? laminate : SecondLaminate.resolve(uuid), data.copyInput()));
    }
}
