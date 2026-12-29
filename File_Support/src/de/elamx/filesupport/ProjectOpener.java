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
package de.elamx.filesupport;

import de.elamx.laminate.eLamXLookup;
import java.io.IOException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.filesystems.FileObject;
import org.openide.util.NbBundle;

/** Öffnet eine Projektdatei anstelle des offenen Projekts. */
public final class ProjectOpener {

    private static final int MAX_MESSAGES = 20;

    private ProjectOpener() {
    }

    /** Öffnet die Datei und zeigt Fehler und Hinweise in einem Dialog. */
    public static void open(FileObject file) {
        try {
            load(file);
        } catch (IOException ex) {
            showError(file.getNameExt(), ex);
        }
        showReport();
    }

    public static void showError(String fileName, IOException ex) {
        Logger.getLogger(ProjectOpener.class.getName()).log(Level.INFO, fileName, ex);
        DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(
                NbBundle.getMessage(ProjectOpener.class, "ProjectOpener.failed", fileName, ex.getLocalizedMessage()),
                NotifyDescriptor.ERROR_MESSAGE));
    }

    /** Zeigt, was beim Lesen einer Datei nicht übernommen wurde. */
    public static void showReport() {
        List<String> messages = LoadReport.drain();
        if (!messages.isEmpty()) {
            DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(
                    NbBundle.getMessage(LoadReport.class, "LoadReport.title") + "\n\n" + join(messages),
                    NotifyDescriptor.WARNING_MESSAGE));
        }
    }

    static String join(List<String> messages) {
        String text = String.join("\n", messages.subList(0, Math.min(messages.size(), MAX_MESSAGES)));
        int rest = messages.size() - MAX_MESSAGES;
        return rest > 0 ? text + "\n" + NbBundle.getMessage(LoadReport.class, "LoadReport.more", rest) : text;
    }

    /**
     * Öffnet die Datei ohne Dialog. Bricht der Nutzer die Frage nach dem
     * Speichern ab, bleibt das bisherige Projekt offen.
     *
     * @throws IOException wenn die Datei nicht lesbar ist; offen ist dann ein
     * neues, leeres Projekt
     */
    public static void load(FileObject file) throws IOException {
        eLamXLookup lookup = eLamXLookup.getDefault();
        lookup.setFileObject(file);
        if (lookup.getFileObject() != file) {
            return;
        }
        IOException error = null;
        if (lookup.getDataObject() == null) {
            error = new IOException(NbBundle.getMessage(ProjectXml.class, "ProjectXml.noProject"));
        } else if (lookup.getDataObject() instanceof eLamXFileDataObject) {
            error = ((eLamXFileDataObject) lookup.getDataObject()).getLoadError();
        }
        if (error != null) {
            NewFileCreator.create();
            throw error;
        }
    }
}
