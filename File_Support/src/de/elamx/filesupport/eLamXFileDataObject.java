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

import de.elamx.core.FileOutput;
import de.elamx.laminate.eLamXLookup;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyVetoException;
import java.beans.VetoableChangeListener;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import javax.swing.SwingUtilities;
import org.netbeans.spi.actions.AbstractSavable;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.NotifyDescriptor.Confirmation;
import org.openide.awt.NotificationDisplayer;
import org.openide.filesystems.FileObject;
import org.openide.filesystems.FileUtil;
import org.openide.filesystems.MIMEResolver;
import org.openide.loaders.DataNode;
import org.openide.loaders.DataObjectExistsException;
import org.openide.loaders.MultiDataObject;
import org.openide.loaders.MultiFileLoader;
import org.openide.nodes.Children;
import org.openide.nodes.Node;
import org.openide.util.ImageUtilities;
import org.openide.util.Lookup;
import org.openide.util.NbBundle;
import org.openide.util.lookup.AbstractLookup;
import org.openide.util.lookup.InstanceContent;
import org.openide.util.lookup.ProxyLookup;

@MIMEResolver.Registration(
    displayName="de.elamx.filesupport.Bundle#Services/MIMEResolver/eLamXFileResolver.xml",
    position=0,
    resource="eLamXFileResolver.xml"
)
public class eLamXFileDataObject extends MultiDataObject {
    
    private final Lookup lookup;
    private final InstanceContent lookupContents = new InstanceContent();

    private IOException loadError;

    @SuppressWarnings("this-escape")
    public eLamXFileDataObject(FileObject pf, MultiFileLoader loader) throws DataObjectExistsException, IOException {
        super(pf, loader);
        lookup = new ProxyLookup(getCookieSet().getLookup(), new AbstractLookup(lookupContents));
        loadData();
        this.addVetoableChangeListener(new VetoableChangeListener() {

            @Override
            public void vetoableChange(PropertyChangeEvent e) throws PropertyVetoException {
                if (isModified()) {
                    saveBeforeClosing(e);
                }
            }
        });
    }

    @Override
    protected Node createNodeDelegate() {
        return new DataNode(this, Children.LEAF, getLookup());
    }

    @Override
    public Lookup getLookup() {
        return lookup;
    }

    @Override
    public void setModified(final boolean isModified) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(new Runnable() {

                @Override
                public void run() {
                    setModified(isModified);
                }
            });
        } else {
            // I tied the SaveCookie implementation into this such that
            // the Save action is enabled whenever the object is modified.
            if (isModified) {
                if (getLookup().lookup(MySavable.class) == null) {
                    lookupContents.add(new MySavable());
                }
            } else {
                MySavable savable = getLookup().lookup(MySavable.class);
                if (savable != null) {
                    lookupContents.remove(savable);
                    savable.myUnregister();
                }
            }
            super.setModified(isModified);
        }
    }

    private void loadData() {
        // Beim "Speichern unter" steht das Projekt schon im eLamXLookup
        if (!eLamXLookup.getDefault().isChangable()) {
            return;
        }
        try (InputStream is = getPrimaryFile().getInputStream()) {
            ProjectXml.load(is);
        } catch (IOException ex) {
            loadError = ex;
        }
    }

    /** @return Fehler beim Laden der Datei, {@code null}, wenn sie gelesen wurde */
    IOException getLoadError() {
        return loadError;
    }

    /** Fragt vor dem Schließen nach und verhindert es, wenn das Projekt sonst verloren ginge. */
    private void saveBeforeClosing(PropertyChangeEvent e) throws PropertyVetoException {
        Confirmation message = new NotifyDescriptor.Confirmation(NbBundle.getMessage(eLamXFileDataObject.class, "SaveFileMessage", getPrimaryFile().getName()),
                NotifyDescriptor.YES_NO_CANCEL_OPTION,
                NotifyDescriptor.QUESTION_MESSAGE);
        Object result = DialogDisplayer.getDefault().notify(message);
        boolean close = NotifyDescriptor.NO_OPTION.equals(result);
        if (NotifyDescriptor.YES_OPTION.equals(result)) {
            File file = FileUtil.toFile(getPrimaryFile());
            if (file == null) { // neues Projekt, liegt nur im Speicher
                file = SaveAsAction.chooseFile(getPrimaryFile());
            }
            if (file != null) {
                try {
                    writeTo(file);
                    setModified(false);
                    close = true;
                } catch (IOException ex) {
                    SaveAsAction.showError(file, ex);
                }
            }
        }
        if (!close) {
            throw new PropertyVetoException(message.getMessage().toString(), e);
        }
    }

    /** Schreibt das offene Projekt; bei einem Fehler bleibt die vorhandene Datei erhalten. */
    void writeTo(File file) throws IOException {
        ProjectXml.Content content;
        try (InputStream is = getPrimaryFile().getInputStream()) {
            content = ProjectXml.create(is);
        }
        FileOutput.writeFile(file, side -> Files.write(side.toPath(), content.bytes()));
        FileUtil.refreshFor(file);
        if (content.newlyIncompatible()) {
            NotificationDisplayer.getDefault().notify(NbBundle.getMessage(eLamXFileDataObject.class, "FileVersion.raised", file.getName()),
                    ImageUtilities.loadImageIcon("de/elamx/filesupport/resources/save.png", false),
                    NbBundle.getMessage(eLamXFileDataObject.class, "FileVersion.raised.detail"), null);
        }
    }

    private void storeData() throws IOException {
        writeTo(FileUtil.toFile(getPrimaryFile()));
        // Nur nach erfolgreichem Schreiben gilt die Datei als gespeichert.
        setModified(false);
    }

    private class MySavable extends AbstractSavable {

        MySavable() {
            register();
        }

        @Override
        protected String findDisplayName() {
            return eLamXFileDataObject.this.getName();
        }

        @Override
        protected void handleSave() throws IOException {
            storeData();
        }

        @Override
        public boolean equals(Object obj) {
            if (obj instanceof MySavable) {
                return obj == this;
            }
            return false;
        }

        @Override
        public int hashCode() {
            return eLamXFileDataObject.this.hashCode();
        }

        public void myUnregister() {
            this.unregister();
        }
    }
}
