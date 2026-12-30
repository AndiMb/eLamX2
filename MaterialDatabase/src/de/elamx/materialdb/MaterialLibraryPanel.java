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
package de.elamx.materialdb;

import de.elamx.core.FileDialogBuilder;
import de.elamx.laminate.Material;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.io.File;
import java.util.prefs.Preferences;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import org.openide.util.NbBundle;
import org.openide.util.NbPreferences;

/** Materialdatenbank mit Auswahl zwischen den mitgelieferten und den eigenen Materialien. */
final class MaterialLibraryPanel extends JPanel {

    private static final String PREF_OWN = "MaterialLibraryPanel.own";
    private static final String PREF_FOLDER = "MaterialLibraryPanel.folder";

    private final MaterialImportPanel materials = new MaterialImportPanel();
    private final JComboBox<String> library = new JComboBox<>(new String[]{text("elamx"), text("own")});
    private final JButton choose = new JButton(text("choose"));
    private final JLabel state = new JLabel(" ");

    MaterialLibraryPanel() {
        super(new BorderLayout());
        library.setName("library");
        choose.setName("choose");
        choose.setToolTipText(text("choose.tip"));
        state.setName("state");
        library.setSelectedIndex(preferences().getBoolean(PREF_OWN, false) ? 1 : 0);
        library.addActionListener(e -> {
            preferences().putBoolean(PREF_OWN, isOwn());
            update();
        });
        choose.addActionListener(e -> choose());
        JLabel label = new JLabel(text("library"));
        label.setLabelFor(library);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEADING));
        top.add(label);
        top.add(library);
        top.add(choose);
        top.add(state);
        add(top, BorderLayout.NORTH);
        add(materials, BorderLayout.CENTER);
        update();
    }

    private static Preferences preferences() {
        return NbPreferences.forModule(ImportAction.class);
    }

    private static String text(String key) {
        return NbBundle.getMessage(MaterialLibraryPanel.class, "MaterialLibraryPanel." + key);
    }

    private boolean isOwn() {
        return library.getSelectedIndex() == 1;
    }

    private void choose() {
        FileDialogBuilder builder = new FileDialogBuilder(PREF_FOLDER);
        builder.setDirectoriesOnly(true);
        builder.setTitle(text("own"));
        File folder = builder.showOpenDialog();
        if (folder != null) {
            preferences().put(PREF_FOLDER, folder.getPath());
            update();
        }
    }

    private void update() {
        choose.setVisible(isOwn());
        state.setVisible(isOwn());
        materials.setMaterials(isOwn() ? readFolder() : readDatabase());
    }

    private static ExtendedDefaultMaterial[] readDatabase() {
        if (NbPreferences.forModule(MaterialsDBOptionsPanel.class).getBoolean("MaterialsDBOptions.useFile", false)) {
            return MaterialDataBase.getMaterialsFromFile(new File(preferences().get("MaterialsDBOptions.path", "")));
        }
        return MaterialDataBase.getMaterials();
    }

    private ExtendedDefaultMaterial[] readFolder() {
        String path = preferences().get(PREF_FOLDER, "");
        File folder = new File(path);
        if (path.isEmpty() || !folder.isDirectory()) {
            state.setText(path.isEmpty() ? text("nofolder") : NbBundle.getMessage(MaterialLibraryPanel.class, "MaterialLibraryPanel.missing", path));
            return new ExtendedDefaultMaterial[0];
        }
        OwnLibrary own = OwnLibrary.read(folder);
        state.setText(own.unreadable().isEmpty() ? path
                : NbBundle.getMessage(MaterialLibraryPanel.class, "MaterialLibraryPanel.unreadable", path, String.join(", ", own.unreadable())));
        return own.materials();
    }

    Material[] getSelectedMaterials() {
        return materials.getSelectedMaterials();
    }
}
