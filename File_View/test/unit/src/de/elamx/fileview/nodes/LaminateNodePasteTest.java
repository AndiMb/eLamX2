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
package de.elamx.fileview.nodes;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import de.elamx.laminate.Laminat;
import de.elamx.laminate.modules.eLamXModuleData;
import de.elamx.laminate.modules.eLamXModuleDataFlavor;
import java.awt.datatransfer.Transferable;
import java.util.Collection;
import java.util.UUID;
import org.junit.Test;

public class LaminateNodePasteTest {

    private final Laminat source = new Laminat(UUID.randomUUID().toString(), "Quelle", false);
    private final Laminat target = new Laminat(UUID.randomUUID().toString(), "Ziel", false);
    private final eLamXModuleData data = new Data(source);
    private final ModuleDataNode node = new ModuleDataNode(data, "Test", "test", "test.png") {
    };

    {
        source.getLookup().add(data);
    }

    private static class Data extends eLamXModuleData {

        Data(Laminat laminat) {
            super(laminat, "Berechnung");
        }

        @Override
        public eLamXModuleData copy(Laminat laminate) {
            return new Data(laminate);
        }
    }

    private static Collection<? extends eLamXModuleData> calculations(Laminat laminat) {
        return laminat.getLookup().lookupAll(eLamXModuleData.class);
    }

    private Transferable paste(Transferable t) throws Exception {
        return new LaminateNode(target).getDropType(t, 0, 0).paste();
    }

    @Test
    public void pasteAfterCopyKeepsTheOriginal() throws Exception {
        assertTrue(node.canCopy());
        paste(node.clipboardCopy());
        assertEquals(1, calculations(target).size());
        assertTrue(calculations(source).contains(data));
    }

    @Test
    public void pasteAfterCutMovesTheCalculationOnce() throws Exception {
        assertTrue(node.canCut());
        Transferable rest = paste(node.clipboardCut());
        assertEquals(1, calculations(target).size());
        assertTrue(calculations(source).isEmpty());
        assertFalse(rest.isDataFlavorSupported(eLamXModuleDataFlavor.ELAMXMODULEDATA_FLAVOR));
    }
}
