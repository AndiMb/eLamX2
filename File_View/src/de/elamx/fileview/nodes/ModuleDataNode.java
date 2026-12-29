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
package de.elamx.fileview.nodes;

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

/**
 * Knoten einer Berechnung unterhalb eines Laminats.
 *
 * @author Andreas Hauffe
 */
public abstract class ModuleDataNode extends AbstractNode implements PropertyChangeListener {

    private final eLamXModuleData data;
    private final String category;
    private final String openActionId;
    private final String icon;

    /**
     * @param category Kategorie der Aktionen, zugleich ihr Ordner unter {@code eLamXActions}
     * @param openActionId Aktion beim Doppelklick
     * @param icon Pfad des Symbols
     */
    @SuppressWarnings("this-escape")
    protected ModuleDataNode(eLamXModuleData data, String category, String openActionId, String icon) {
        super(Children.LEAF, Lookups.singleton(data));
        this.data = data;
        this.category = category;
        this.openActionId = openActionId;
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
        return actions.toArray(new Action[actions.size()]);
    }

    @Override
    protected Sheet createSheet() {
        Sheet sheet = Sheet.createDefault();

        Sheet.Set generalProp = Sheet.createPropertiesSet();
        generalProp.setName("GeneralProperties");
        generalProp.setDisplayName(NbBundle.getMessage(ModuleDataNode.class, "LaminateNode.GeneralProperties"));

        try {
            PropertySupport.Reflection<String> nameProp = new PropertySupport.Reflection<>(data, String.class, eLamXModuleData.PROP_NAME);
            nameProp.setDisplayName(NbBundle.getMessage(ModuleDataNode.class, "LaminateNode.Name"));
            generalProp.put(nameProp);
        } catch (NoSuchMethodException ex) {
            Exceptions.printStackTrace(ex);
        }

        sheet.put(generalProp);

        return sheet;
    }

    @Override
    public Action getPreferredAction() {
        return Actions.forID(category, openActionId);
    }

    @Override
    public Image getIcon(int type) {
        return ImageUtilities.loadImage(icon);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        this.fireDisplayNameChange(null, getDisplayName());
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
        return withModuleData(super.clipboardCopy());
    }

    @Override
    public Transferable clipboardCut() throws IOException {
        return withModuleData(super.clipboardCut());
    }

    private Transferable withModuleData(Transferable transferable) {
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
