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
package de.elamx.core;

import java.util.List;
import javax.swing.JLabel;

/** Hinweise und Warnungen zu einem Ergebnis, umbrochen auf die Breite der Bedienspalte. Ohne Hinweise braucht sie keinen Platz. */
public final class NotesLabel extends JLabel {

    private final int textWidth;

    public NotesLabel() {
        this(285);
    }

    /** @param textWidth Breite des Textes, für schmalere Bedienspalten */
    public NotesLabel(int textWidth) {
        this.textWidth = textWidth;
        setName("notes");
        setVisible(false);
    }

    public void show(List<String> notes) {
        setVisible(!notes.isEmpty());
        StringBuilder html = new StringBuilder("<html><table cellpadding=0 cellspacing=0 width=").append(textWidth).append('>');
        for (String note : notes) {
            html.append("<tr><td>\u26a0 ").append(note.replace("&", "&amp;").replace("<", "&lt;")).append("</td></tr>");
        }
        setText(html.append("</table></html>").toString());
    }
}
