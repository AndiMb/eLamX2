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
package de.elamx.sandwichui;

import de.elamx.core.ProjectBatchRunService;
import de.elamx.hdf5.HDF5Writer;
import de.elamx.laminate.eLamXLookup;
import de.elamx.sandwich.Check;
import de.elamx.sandwich.Quantity;
import de.elamx.sandwich.Reserve;
import de.elamx.sandwich.SandwichCalculator;
import de.elamx.sandwich.SandwichInput;
import de.elamx.sandwich.SandwichResult;
import de.elamx.sandwich.Structure;
import de.elamx.utilities.Utilities;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.openide.util.NbBundle;
import org.openide.util.lookup.ServiceProvider;

/** Rechnet im Batchlauf alle Sandwiches des Projekts. Die Ausgabe ist wie bei den übrigen Modulen englisch. */
@ServiceProvider(service = ProjectBatchRunService.class)
public class SandwichBatchRunService implements ProjectBatchRunService {

    @Override
    public List<String> performBatchTasksAndOutput(PrintStream out, HDF5Writer hdf5writer, String outputType) {
        List<String> unsolved = new ArrayList<>();
        for (SandwichModuleData data : eLamXLookup.getDefault().lookupAll(SandwichModuleData.class)) {
            if (!data.isComplete()) {
                unsolved.add(data.getName() + ": " + NbBundle.getMessage(SandwichBatchRunService.class, "Error.nolaminate"));
                continue;
            }
            try {
                String error = SandwichCalculator.getInputError(data.getInput());
                if (error != null) {
                    throw new ArithmeticException(error);
                }
                SandwichResult result = Faces.of(data).calculate(data.getInput());
                write(out, data, result);
                if (hdf5writer != null) {
                    write(hdf5writer, data, result);
                }
            } catch (ArithmeticException ex) {
                unsolved.add(data.getName() + ": " + ex.getLocalizedMessage());
            }
        }
        return unsolved;
    }

    private static boolean isUsed(Quantity quantity, Structure structure) {
        return switch (quantity) {
            case PRESSURE, NX, NY, NXY -> structure == Structure.PLATE;
            case SUPPORT_SPAN, LOAD_SPAN, FORCE, PAD_WIDTH -> structure == Structure.BENDING;
            default -> true;
        };
    }

    private static void write(PrintStream out, SandwichModuleData data, SandwichResult result) {
        SandwichInput input = result.getInput();
        out.println("********************************************************************************");
        out.println(Utilities.centeredText("SANDWICH", 80));
        out.println(Utilities.centeredText(data.getName(), 80));
        out.println("********************************************************************************");
        out.println();
        out.println("Upper face: " + data.getUpperLaminate().getName());
        out.println("Lower face: " + (data.isMirrored() ? "upper face mirrored" : data.getLowerLaminate().getName()));
        out.println();
        out.println("Input:");
        line(out, "structure", input.getStructure().name());
        line(out, "mesh", input.getMesh().name());
        if (input.getStructure() == Structure.PLATE) {
            String[] names = {"edge x min", "edge x max", "edge y min", "edge y max"};
            for (int e = 0; e < names.length; e++) {
                line(out, names[e], input.getEdge(e).name());
            }
        }
        for (Quantity quantity : Quantity.values()) {
            if (isUsed(quantity, input.getStructure())) {
                line(out, quantity.name().toLowerCase(Locale.ROOT), input.get(quantity));
            }
        }
        out.println();
        out.println("Results:");
        line(out, "unknowns", Integer.toString(result.getUnknowns()));
        line(out, "deflection", result.getDeflection());
        line(out, "mass per area", result.getAreaWeight());
        double[] eigenvalues = result.getEigenvalues();
        for (int m = 0; m < eigenvalues.length; m++) {
            line(out, "buckling factor " + (m + 1), eigenvalues[m]);
        }
        out.println();
        out.println("Reserve factors:");
        for (Map.Entry<Check, Reserve> entry : result.getReserves().entrySet()) {
            Reserve reserve = entry.getValue();
            String place = Double.isNaN(reserve.x()) ? "" : String.format(Locale.ENGLISH, "   at x = %.4g, y = %.4g", reserve.x(), reserve.y());
            line(out, entry.getKey().name().toLowerCase(Locale.ROOT),
                    (Double.isInfinite(reserve.value()) ? "not loaded" : String.format(Locale.ENGLISH, "%17.10E", reserve.value())) + place);
        }
        Check critical = result.getCriticalCheck();
        line(out, "critical", critical == null ? "none" : critical.name().toLowerCase(Locale.ROOT));
        for (String warning : result.getWarnings()) {
            out.println("  " + warning);
        }
        out.println();
        out.println();
    }

    private static void line(PrintStream out, String name, String value) {
        out.printf(Locale.ENGLISH, "  %-26s = %s%n", name, value);
    }

    private static void line(PrintStream out, String name, double value) {
        line(out, name, String.format(Locale.ENGLISH, "%17.10E", value));
    }

    private static void write(HDF5Writer hdf5, SandwichModuleData data, SandwichResult result) {
        if (!hdf5.exists("/sandwiches")) {
            hdf5.createGroup("/sandwiches");
        }
        String group = hdf5.createUniqueGroup("/sandwiches/" + HDF5Writer.toPathName(data.getName()));
        SandwichInput input = result.getInput();
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("upper face", data.getUpperLaminate().getName());
        values.put("lower face", data.isMirrored() ? "mirrored" : data.getLowerLaminate().getName());
        values.put("structure", input.getStructure().name());
        values.put("mesh", input.getMesh().name());
        for (int e = 0; e < SandwichInput.EDGES; e++) {
            values.put("edge " + (e + 1), input.getEdge(e).name());
        }
        for (Quantity quantity : Quantity.values()) {
            values.put(quantity.name().toLowerCase(Locale.ROOT), input.get(quantity));
        }
        hdf5.writeCompound(group + "/input", values);

        Map<String, Object> results = new LinkedHashMap<>();
        results.put("deflection", result.getDeflection());
        results.put("mass per area", result.getAreaWeight());
        result.getReserves().forEach((check, reserve) -> results.put(check.name().toLowerCase(Locale.ROOT), reserve.value()));
        hdf5.writeCompound(group + "/results", results);
        if (result.getEigenvalues().length > 0) {
            hdf5.write(group + "/buckling factors", result.getEigenvalues());
        }
    }
}
