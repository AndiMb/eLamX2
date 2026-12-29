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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import de.elamx.core.RawDataExportService;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.modules.eLamXModuleData;
import java.awt.EventQueue;
import java.io.Writer;
import java.util.UUID;
import org.junit.Test;
import org.openide.windows.TopComponent;

public class ModuleWindowTest {

    private static class Data extends eLamXModuleData {

        Data(Laminat laminat) {
            super(laminat, "Rechnung");
        }

        @Override
        public eLamXModuleData copy(Laminat laminate) {
            return new Data(laminate);
        }
    }

    private static class Export implements RawDataExportService {

        @Override
        public void export(Writer writer) {
        }

        @Override
        public String getFileExtension() {
            return "txt";
        }
    }

    @Test
    public void followsNameAndResult() throws Exception {
        EventQueue.invokeAndWait(() -> {
            Laminat laminat = new Laminat(UUID.randomUUID().toString(), "Laminat", false);
            Data data = new Data(laminat);
            TopComponent window = new TopComponent();
            ModuleWindow moduleWindow = new ModuleWindow(window, data, new Export());
            assertEquals("Rechnung - Laminat", window.getName());
            assertSame(data, moduleWindow.getLookup().lookup(Data.class));
            assertNull(moduleWindow.getLookup().lookup(RawDataExportService.class));

            data.firePropertyChange(ModuleWindow.PROP_RESULT, null, "Ergebnis");
            assertNotNull(moduleWindow.getLookup().lookup(RawDataExportService.class));
            data.firePropertyChange(ModuleWindow.PROP_RESULT, "Ergebnis", null);
            assertNull(moduleWindow.getLookup().lookup(RawDataExportService.class));

            data.setName("Neu");
            laminat.setName("Anders");
            assertEquals("Neu - Anders", window.getName());

            moduleWindow.close();
            data.setName("Zu");
            assertEquals("Neu - Anders", window.getName());
        });
    }
}
