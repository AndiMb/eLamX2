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
package de.elamx.clt.calculation;

import de.elamx.laminate.modules.eLamXModuleData;
import de.elamx.laminate.modules.eLamXModuleDataFlavor;
import java.awt.Image;
import java.awt.datatransfer.Transferable;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.Action;
import org.openide.actions.CopyAction;
import org.openide.awt.Actions;
import org.openide.nodes.AbstractNode;
import org.openide.nodes.Children;
import org.openide.nodes.PropertySupport;
import org.openide.nodes.Sheet;
import org.openide.util.Exceptions;
import org.openide.util.ImageUtilities;
import org.openide.util.NbBundle;
import org.openide.util.Utilities;
import org.openide.util.WeakListeners;
import org.openide.util.datatransfer.ExTransferable;
import org.openide.util.lookup.Lookups;

/** Eintrag einer {@link QuantityModuleData} im Projektbaum. */
public final class QuantityModuleNode extends AbstractNode implements PropertyChangeListener {

    private final eLamXModuleData data;
    private final String category;
    private final String openAction;
    private final String icon;

    /**
     * @param category Kategorie der Aktionen, zugleich ihr Ordner unter {@code eLamXActions}
     * @param openAction Aktion beim Doppelklick
     */
    @SuppressWarnings("this-escape")
    public QuantityModuleNode(eLamXModuleData data, String category, String openAction, String icon) {
        super(Children.LEAF, Lookups.singleton(data));
        this.data = data;
        this.category = category;
        this.openAction = openAction;
        this.icon = icon;
        data.addPropertyChangeListener(WeakListeners.propertyChange(this, data));
    }

    @Override
    public String getDisplayName() {
        return data.getName();
    }

    @Override
    public Action[] getActions(boolean context) {
        List<Action> actions = new ArrayList<>(Arrays.asList(super.getActions(context)));
        actions.add(CopyAction.get(CopyAction.class));
        actions.add(null);
        actions.addAll(Utilities.actionsForPath("eLamXActions/" + category));
        return actions.toArray(Action[]::new);
    }

    @Override
    public Action getPreferredAction() {
        return Actions.forID(category, openAction);
    }

    @Override
    protected Sheet createSheet() {
        Sheet sheet = Sheet.createDefault();
        Sheet.Set general = Sheet.createPropertiesSet();
        general.setName("GeneralProperties");
        general.setDisplayName(NbBundle.getMessage(QuantityModuleNode.class, "QuantityModuleNode.general"));
        try {
            PropertySupport.Reflection<String> name = new PropertySupport.Reflection<>(data, String.class, eLamXModuleData.PROP_NAME);
            name.setDisplayName(NbBundle.getMessage(QuantityModuleNode.class, "QuantityModuleNode.name"));
            general.put(name);
        } catch (NoSuchMethodException ex) {
            Exceptions.printStackTrace(ex);
        }
        sheet.put(general);
        return sheet;
    }

    @Override
    public Image getIcon(int type) {
        return ImageUtilities.loadImage(icon);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        fireDisplayNameChange(null, getDisplayName());
    }

    @Override
    public boolean canCopy() {
        return true;
    }

    @Override
    public boolean canCut() {
        return true;
    }

    @Override
    public Transferable clipboardCopy() throws IOException {
        return withData(super.clipboardCopy());
    }

    @Override
    public Transferable clipboardCut() throws IOException {
        return withData(super.clipboardCut());
    }

    private Transferable withData(Transferable transferable) {
        ExTransferable added = ExTransferable.create(transferable);
        added.put(new ExTransferable.Single(eLamXModuleDataFlavor.ELAMXMODULEDATA_FLAVOR) {
            @Override
            protected eLamXModuleData getData() {
                return data;
            }
        });
        return added;
    }
}
