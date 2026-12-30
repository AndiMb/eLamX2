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
package de.elamx.micromechanicsui;

import static de.elamx.micromechanicsui.PlyInput.text;

import de.elamx.core.FormPanel;
import de.elamx.core.InputForm;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.ELamXObject;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.LayerMaterial;
import de.elamx.laminate.eLamXLookup;
import de.elamx.micromechanics.MicroMechanicMaterial;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import org.openide.DialogDescriptor;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;

/** Übernimmt Lagendicke und Faservolumenanteil in Laminate und Materialien des Projekts. */
final class PlyTakeOver {

    private PlyTakeOver() {
    }

    static void setThickness(Collection<? extends DataLayer> layers, double thickness) {
        layers.forEach(layer -> layer.setThickness(thickness));
    }

    /** @return Lagen aus dem Material; Lagen aus anderen Werkstoffen haben eine andere Dicke */
    static List<DataLayer> getLayers(Laminat laminate, Object material) {
        return laminate.getOriginalLayers().stream().filter(layer -> layer.getMaterial() == material).toList();
    }

    /** Fragt nach Laminat und Material und setzt die Dicke dieser Lagen. */
    static void askForLaminate(PlyInput input) {
        List<Laminat> laminates = getAll(Laminat.class);
        laminates.removeIf(laminate -> laminate.getOriginalLayers().isEmpty());
        if (laminates.isEmpty()) {
            reject("nolaminate");
            return;
        }
        JComboBox<LayerMaterial> material = InputForm.choice(new LayerMaterial[0], null, LayerMaterial::getName, m -> {
        });
        JComboBox<Laminat> laminate = InputForm.choice(laminates.toArray(new Laminat[0]), laminates.get(0), Laminat::getName, l -> showMaterials(l, material));
        showMaterials(laminates.get(0), material);
        FormPanel panel = new FormPanel();
        panel.addWideRow(new JLabel(text("laminate")), laminate);
        panel.addWideRow(new JLabel(text("material")), material);
        if (ask(panel, "takethickness.title")) {
            setThickness(getLayers(laminates.get(laminate.getSelectedIndex()), material.getSelectedItem()), input.calculate().thickness());
        }
    }

    private static void showMaterials(Laminat laminate, JComboBox<LayerMaterial> box) {
        LayerMaterial[] materials = laminate.getOriginalLayers().stream().map(DataLayer::getMaterial).distinct().toArray(LayerMaterial[]::new);
        box.setModel(new DefaultComboBoxModel<>(materials));
    }

    /** Fragt nach einem mikromechanischen Material und setzt seinen Faservolumenanteil. */
    static void askForMaterial(PlyInput input) {
        List<MicroMechanicMaterial> materials = getAll(MicroMechanicMaterial.class);
        if (materials.isEmpty()) {
            reject("nomaterial");
            return;
        }
        JComboBox<MicroMechanicMaterial> material = InputForm.choice(materials.toArray(new MicroMechanicMaterial[0]), materials.get(0), MicroMechanicMaterial::getName, m -> {
        });
        FormPanel panel = new FormPanel();
        panel.addWideRow(new JLabel(text("material")), material);
        if (ask(panel, "takephi.title")) {
            materials.get(material.getSelectedIndex()).setPhi(input.calculate().phi());
        }
    }

    private static <T extends ELamXObject> List<T> getAll(Class<T> type) {
        List<T> all = new ArrayList<>(eLamXLookup.getDefault().lookupAll(type));
        all.sort(Comparator.comparing(ELamXObject::getName, String.CASE_INSENSITIVE_ORDER));
        return all;
    }

    private static boolean ask(FormPanel panel, String title) {
        panel.arrange();
        return DialogDisplayer.getDefault().notify(new DialogDescriptor(panel, text(title))) == NotifyDescriptor.OK_OPTION;
    }

    private static void reject(String key) {
        DialogDisplayer.getDefault().notify(new NotifyDescriptor.Message(text(key), NotifyDescriptor.INFORMATION_MESSAGE));
    }
}
