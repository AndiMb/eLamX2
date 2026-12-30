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

import de.elamx.utilities.SecureXml;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import org.openide.util.Lookup;
import org.openide.util.NbBundle;
import org.openide.xml.XMLUtil;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

/** Überträgt das offene Projekt über alle {@link LoadSaveHook} in die Projektdatei und zurück. */
public final class ProjectXml {

    private ProjectXml() {
    }

    /**
     * Lädt den Inhalt einer Projektdatei in das offene Projekt. Was dabei nicht
     * übernommen werden konnte, steht danach in {@link LoadReport}.
     *
     * @throws IOException wenn die Datei nicht lesbar ist; das Projekt ist dann
     * möglicherweise nur teilweise geladen
     */
    public static void load(InputStream in) throws IOException {
        LoadReport.drain();
        Document doc = parse(in);
        doc.getDocumentElement().normalize();
        Element root = getRoot(doc);
        try {
            FileVersion.check(root);
            for (LoadSaveHook hook : Lookup.getDefault().lookupAll(LoadSaveHook.class)) {
                hook.load(root);
            }
        } catch (RuntimeException ex) {
            throw new IOException(ex.getLocalizedMessage() == null ? ex.toString() : ex.getLocalizedMessage(), ex);
        }
    }

    /**
     * Liefert den Inhalt der Projektdatei für das offene Projekt.
     *
     * @param in bisherige Datei; was darin zu keinem Modul gehört, bleibt erhalten
     */
    public static byte[] store(InputStream in) throws IOException {
        return create(in).bytes();
    }

    /** @param newlyIncompatible ob eLamX² bis 3.3 die bisherige Datei öffnen konnte, diesen Inhalt aber nicht mehr */
    record Content(byte[] bytes, boolean newlyIncompatible) {
    }

    static Content create(InputStream in) throws IOException {
        Document doc = parse(in);
        Element root = getRoot(doc);
        for (LoadSaveHook hook : Lookup.getDefault().lookupAll(LoadSaveHook.class)) {
            hook.store(doc, root);
        }
        boolean newlyIncompatible = FileVersion.update(root);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        XMLUtil.write(doc, buffer, "UTF-8"); // NOI18N
        return new Content(buffer.toByteArray(), newlyIncompatible);
    }

    private static Document parse(InputStream in) throws IOException {
        try {
            return SecureXml.parse(new InputSource(in));
        } catch (SAXException ex) {
            throw new IOException(ex.getLocalizedMessage(), ex);
        }
    }

    private static Element getRoot(Document doc) throws IOException {
        Element root = (Element) doc.getElementsByTagName("elamx").item(0);
        if (root == null) {
            throw new IOException(NbBundle.getMessage(ProjectXml.class, "ProjectXml.noProject"));
        }
        return root;
    }
}
