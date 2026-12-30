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
package de.elamx.coupontestsui;

import de.elamx.core.ProjectBatchRunService;
import de.elamx.core.RawQuantity;
import de.elamx.core.RawResult;
import de.elamx.hdf5.HDF5Writer;
import de.elamx.laminate.eLamXLookup;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import org.openide.util.lookup.ServiceProvider;

/** Wertet im Batchlauf alle Versuchsreihen des Projekts aus. */
@ServiceProvider(service = ProjectBatchRunService.class)
public class CouponBatchRunService implements ProjectBatchRunService {

    private static final String GROUP = "/coupon tests";

    @Override
    public List<String> performBatchTasksAndOutput(PrintStream out, HDF5Writer hdf5writer, String outputType) {
        List<String> unsolved = new ArrayList<>();
        for (CouponTestData data : eLamXLookup.getDefault().lookupAll(CouponTestData.class)) {
            if (data.getResult() == null) {
                unsolved.add(data.getName() + ": " + data.getError());
                continue;
            }
            RawResult raw = data.getResult().raw();
            raw.write(out, "TEST DATA EVALUATION", data.getName());
            if (hdf5writer != null) {
                write(hdf5writer, data.getName(), raw);
            }
        }
        return unsolved;
    }

    private static void write(HDF5Writer hdf5, String name, RawResult raw) {
        if (!hdf5.exists(GROUP)) {
            hdf5.createGroup(GROUP);
        }
        String group = hdf5.createUniqueGroup(GROUP + "/" + HDF5Writer.toPathName(name));
        for (RawQuantity quantity : raw.quantities()) {
            String dataset = group + "/" + quantity.id();
            hdf5.write(dataset, quantity.rows().isEmpty() ? (Object) quantity.values()[0][0] : quantity.values());
            if (!quantity.unit().isEmpty()) {
                hdf5.setAttribute(dataset, "unit", quantity.unit());
            }
        }
        hdf5.write(group + "/notes", String.join("\n", raw.notes()));
    }
}
