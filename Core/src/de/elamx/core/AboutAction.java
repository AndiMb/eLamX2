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

import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.modules.Places;
import org.openide.util.ImageUtilities;
import org.openide.util.NbBundle;

/**
 * Info-Dialog, in layer.xml anstelle des Dialogs von NetBeans angemeldet. Der
 * nennt die Version aus dem Branding, und das bleibt bei einem Update im
 * Programm alt.
 */
public final class AboutAction extends AbstractAction {

    @SuppressWarnings("this-escape")
    public AboutAction() {
        super(NbBundle.getMessage(AboutAction.class, "CTL_AboutAction"));
        putValue("noIconInMenu", Boolean.TRUE);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        DialogDescriptor descriptor = new DialogDescriptor(createPanel(), NbBundle.getMessage(AboutAction.class, "AboutAction.title"),
                true, new Object[]{DialogDescriptor.CLOSED_OPTION}, DialogDescriptor.CLOSED_OPTION, DialogDescriptor.DEFAULT_ALIGN, null, null);
        Dialog dialog = DialogDisplayer.getDefault().createDialog(descriptor);
        if (dialog instanceof JDialog window) {
            // Daran erkennt NetBeans auf dem Mac, dass der Dialog schon offen ist
            window.getRootPane().putClientProperty("nb.about.dialog", Boolean.TRUE);
        }
        dialog.setVisible(true);
        dialog.dispose();
    }

    private static JComponent createPanel() {
        JEditorPane text = new JEditorPane("text/html", getText());
        text.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        text.setEditable(false);
        text.setCaretPosition(0);
        JScrollPane scrollPane = new JScrollPane(text);
        scrollPane.setPreferredSize(new Dimension(500, 260));
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel(ImageUtilities.loadImageIcon("org/netbeans/core/startup/splash.gif", true)), BorderLayout.NORTH);
        panel.add(scrollPane, BorderLayout.CENTER);
        return panel;
    }

    static String getText() {
        return NbBundle.getMessage(AboutAction.class, "AboutAction.text", ProgramVersion.get(),
                System.getProperty("java.version") + "; " + System.getProperty("java.vm.name"),
                System.getProperty("os.name") + " " + System.getProperty("os.version") + ", " + System.getProperty("os.arch"),
                Places.getUserDirectory(), Places.getCacheDirectory());
    }
}
