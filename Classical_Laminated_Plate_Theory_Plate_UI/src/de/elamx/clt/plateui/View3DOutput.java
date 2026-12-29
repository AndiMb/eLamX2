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
package de.elamx.clt.plateui;

import de.elamx.core.RawDataExportService;
import de.elamx.core.SnapshotService;
import de.view3d.View3D;
import java.io.File;
import java.io.IOException;
import java.io.Writer;

/** Bild und VTK-Datei der 3D-Ansicht eines Fensters. */
public final class View3DOutput {

    private View3DOutput() {
    }

    public static SnapshotService snapshot(View3D view3D) {
        return (File file) -> view3D.saveScreenshot(file, "png");
    }

    public static RawDataExportService vtkExport(View3D view3D) {
        return new RawDataExportService() {
            @Override
            public void export(Writer fw) throws IOException {
                view3D.exportQuadArrays(fw);
            }

            @Override
            public String getFileExtension() {
                return "vtk";
            }
        };
    }
}
