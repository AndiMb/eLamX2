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
package de.elamx.actions;

import static org.junit.Assert.assertEquals;

import de.elamx.core.RawDataExportService;
import java.awt.Dialog;
import java.io.File;
import java.io.Writer;
import java.util.ArrayList;
import java.util.List;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;

public class SnapshotActionTest {

    /** Angemeldet in META-INF/services. */
    public static class Answer extends DialogDisplayer {

        private static Object answer;
        private static int questions = 0;

        @Override
        public Object notify(NotifyDescriptor descriptor) {
            questions++;
            return answer;
        }

        @Override
        public Dialog createDialog(DialogDescriptor descriptor) {
            throw new UnsupportedOperationException();
        }
    }

    @Rule
    public final TemporaryFolder folder = new TemporaryFolder();

    @Test
    public void existingImagesAreReplacedOnlyOnRequest() throws Exception {
        int before = Answer.questions;
        List<File> saved = new ArrayList<>();
        SnapshotAction action = new SnapshotAction(saved::add);
        File file = folder.newFile("bild.png");
        Answer.answer = NotifyDescriptor.NO_OPTION;
        action.save(file);
        assertEquals(List.of(), saved);
        Answer.answer = NotifyDescriptor.YES_OPTION;
        action.save(file);
        assertEquals(List.of(file), saved);
        assertEquals(before + 2, Answer.questions);
        action.save(new File(folder.getRoot(), "neu.png"));
        assertEquals(before + 2, Answer.questions);
        assertEquals(2, saved.size());
    }

    @Test
    public void failedRawDataExportShowsAMessage() {
        RawDataExportAction action = new RawDataExportAction(new RawDataExportService() {
            @Override
            public void export(Writer writer) {
            }

            @Override
            public String getFileExtension() {
                return "txt";
            }
        });
        int before = Answer.questions;
        action.save(new File(folder.getRoot(), "fehlt/daten.txt"));
        assertEquals(before + 1, Answer.questions);
    }
}
