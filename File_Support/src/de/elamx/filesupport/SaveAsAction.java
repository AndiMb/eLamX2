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
package de.elamx.filesupport;

import de.elamx.core.FileIconView;
import de.elamx.laminate.eLamXLookup;
import java.awt.event.ActionEvent;
import java.beans.PropertyVetoException;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.AbstractAction;
import javax.swing.JFileChooser;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.awt.ActionID;
import org.openide.awt.ActionReference;
import org.openide.awt.ActionReferences;
import org.openide.awt.ActionRegistration;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.loaders.DataObject;
import org.openide.util.Exceptions;
import org.openide.util.NbBundle;
import org.openide.util.NbPreferences;
import org.openide.windows.WindowManager;

@ActionID(
        category = "File",
        id = "de.elamx.filesupport.SaveAsAction"
)
@ActionRegistration(
        displayName = "#CTL_SaveAsAction"
)
@ActionReferences({
    @ActionReference(path = "Menu/File", position = 1460)
})
public final class SaveAsAction extends AbstractAction {

    public SaveAsAction() {
        super();
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        saveAs();
    }

    public void saveAs() {
        DataObject project = eLamXLookup.getDefault().getDataObject();
        if (!(project instanceof eLamXFileDataObject)) {
            return;
        }
        File file = chooseFile(project.getPrimaryFile());
        if (file != null) {
            try {
                saveTo((eLamXFileDataObject) project, file);
            } catch (IOException ex) {
                showError(file, ex);
            }
        }
    }

    /** Schreibt das offene Projekt in die Datei und arbeitet mit ihr weiter. */
    static void saveTo(eLamXFileDataObject project, File file) throws IOException {
        Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
        project.writeTo(file);

        eLamXLookup lookup = eLamXLookup.getDefault();
        // Der Inhalt ist schon geladen, nur die Datei dahinter wechselt
        lookup.setChangable(false);
        try {
            FileObject target = FileUtil.toFileObject(FileUtil.normalizeFile(file));
            if (target == null) {
                throw new FileNotFoundException(file.getPath());
            }
            lookup.setDataObject(DataObject.find(target));
        } finally {
            lookup.setChangable(true);
        }
        lookup.setModified(false);
        project.setModified(false);
        try {
            project.setValid(false);
        } catch (PropertyVetoException ex) {
            Exceptions.printStackTrace(ex);
        }
    }

    static void showError(File file, IOException ex) {
        Logger.getLogger(SaveAsAction.class.getName()).log(Level.INFO, file.getPath(), ex);
        DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(
                NbBundle.getMessage(SaveAsAction.class, "SaveAsAction.failed", file.getPath(), ex.getLocalizedMessage()),
                NotifyDescriptor.ERROR_MESSAGE));
    }

    /** Ergänzt die Endung, damit alle Prüfungen die Datei betreffen, die wirklich geschrieben wird. */
    static File withExtension(File file) {
        return file.getName().toLowerCase(Locale.ROOT).endsWith(".elamx") ? file : new File(file.getPath() + ".elamx");
    }

    /**
     * Show file 'save as' dialog window to ask user for a new file name.
     *
     * @return File selected by the user or null if no file was selected.
     */
    static File chooseFile(FileObject currentFileObject) {
        File newFile = null;
        File currentFile = null;
        if (null != currentFileObject) {
            newFile = FileUtil.toFile(currentFileObject);
            currentFile = newFile;
            if (null == newFile) {
                newFile = new File(currentFileObject.getNameExt());
            }
        }

        JFileChooser chooser = new JFileChooser();
        FileIconView.install(chooser);
        chooser.setDialogTitle(NbBundle.getMessage(DataObject.class, "LBL_SaveAsTitle")); //NOI18N
        chooser.setMultiSelectionEnabled(false);
        if (null != newFile) {
            chooser.setSelectedFile(newFile);
            chooser.setCurrentDirectory(newFile.getParentFile());
        }
        File initialFolder = getInitialFolderFrom(newFile);
        if (null != initialFolder) {
            chooser.setCurrentDirectory(initialFolder);
        }
        File origFile = newFile;
        while (true) {
            if (JFileChooser.APPROVE_OPTION != chooser.showSaveDialog(WindowManager.getDefault().getMainWindow())) {
                return null;
            }
            newFile = chooser.getSelectedFile();
            if (null == newFile) {
                break;
            }
            newFile = withExtension(newFile);
            if (newFile.equals(origFile)) {
                NotifyDescriptor nd = new NotifyDescriptor(
                        NbBundle.getMessage(DataObject.class, "MSG_SaveAs_SameFileSelected"), //NOI18N
                        NbBundle.getMessage(DataObject.class, "MSG_SaveAs_SameFileSelected_Title"), //NOI18N
                        NotifyDescriptor.DEFAULT_OPTION,
                        NotifyDescriptor.INFORMATION_MESSAGE,
                        new Object[]{NotifyDescriptor.OK_OPTION}, NotifyDescriptor.OK_OPTION);
                DialogDisplayer.getDefault().notify(nd);
            } else if (newFile.exists()) {
                NotifyDescriptor nd = new NotifyDescriptor(
                        NbBundle.getMessage(DataObject.class, "MSG_SaveAs_OverwriteQuestion", newFile.getName()), //NOI18N
                        NbBundle.getMessage(DataObject.class, "MSG_SaveAs_OverwriteQuestion_Title"), //NOI18N
                        NotifyDescriptor.YES_NO_OPTION,
                        NotifyDescriptor.QUESTION_MESSAGE,
                        new Object[]{NotifyDescriptor.NO_OPTION, NotifyDescriptor.YES_OPTION}, NotifyDescriptor.NO_OPTION);
                if (NotifyDescriptor.YES_OPTION == DialogDisplayer.getDefault().notify(nd)) {
                    break;
                }
            } else {
                break;
            }
        }
        if (isFromUserDir(currentFile)) {
            File lastUsedDir = chooser.getCurrentDirectory();
            NbPreferences.forModule(SaveAction.class).put("lastUsedDir", lastUsedDir.getAbsolutePath()); //NOI18N
        }

        return newFile;
    }

    /**
     * @param newFile File being 'saved as'
     * @return Initial folder selected in file chooser. If the file is in
     * netbeans user dir then user's os-dependent home dir or last used folder
     * will be used instead of file's parent folder.
     */
    private static File getInitialFolderFrom(File newFile) {
        File res = new File(System.getProperty("user.home")); //NOI18N
        if (null != newFile) {
            File parent = newFile.getParentFile();
            if (isFromUserDir(parent)) {
                String strLastUsedDir = NbPreferences.forModule(SaveAction.class).get("lastUsedDir", res.getAbsolutePath()); //NOI18N
                res = new File(strLastUsedDir);
                if (!res.exists() || !res.isDirectory()) {
                    res = new File(System.getProperty("user.home")); //NOI18N
                }
            } else {
                res = parent;
            }
        }
        return res;
    }

    /**
     * @param file
     * @return True if given file is netbeans user dir.
     */
    private static boolean isFromUserDir(File file) {
        if (null == file) {
            return false;
        }
        File nbUserDir = new File(System.getProperty("netbeans.user")); //NOI18N
        return file.getAbsolutePath().startsWith(nbUserDir.getAbsolutePath());
    }
}
