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
package de.elamx.clt.cutoutui;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.calculation.LaminateSnapshot;
import de.elamx.clt.cutout.CutoutInput;
import de.elamx.clt.cutout.NotchResult;
import de.elamx.clt.cutout.NotchStrength;
import de.elamx.core.BatchRunService;
import de.elamx.hdf5.HDF5Writer;
import de.elamx.laminate.Laminat;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import org.openide.util.NbBundle;
import org.openide.util.lookup.ServiceProvider;

/** Kerbfestigkeit im Batchlauf für alle Ausschnitte, bei denen sie verlangt ist. */
@ServiceProvider(service = BatchRunService.class)
public final class NotchBatchRunService implements BatchRunService {

    @Override
    public List<String> performBatchTasksAndOutput(Laminat laminate, PrintStream out, HDF5Writer hdf5, String outputType) {
        List<String> unsolved = new ArrayList<>();
        for (CutoutModuleData data : laminate.getLookup().lookupAll(CutoutModuleData.class)) {
            CutoutInput input = data.getCutoutInput();
            if (!input.getNotch().isUsed()) {
                continue;
            }
            try {
                CLT_Laminate copy = new LaminateSnapshot(laminate).getLaminate();
                if (copy.getCLTLayers().length == 0) {
                    throw new ArithmeticException(NbBundle.getMessage(NotchBatchRunService.class, "NotchPanel.noLaminate"));
                }
                NotchResult result = NotchStrength.calc(copy, input);
                if (result.problem() != null) {
                    throw new ArithmeticException(result.problem());
                }
                result.raw().write(out, "NOTCHED STRENGTH", data.getName());
                if (hdf5 != null) {
                    result.raw().write(hdf5, laminate, "notched strength", data.getName());
                }
            } catch (ArithmeticException ex) {
                unsolved.add(data.getName() + ": " + ex.getLocalizedMessage());
            }
        }
        return unsolved;
    }
}
