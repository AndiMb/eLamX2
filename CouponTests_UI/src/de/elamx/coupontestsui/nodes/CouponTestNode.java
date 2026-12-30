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
package de.elamx.coupontestsui.nodes;

import de.elamx.coupontestsui.CouponTestData;
import java.awt.Image;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.Action;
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
import org.openide.util.lookup.Lookups;

public class CouponTestNode extends AbstractNode implements PropertyChangeListener {

    private final CouponTestData data;

    @SuppressWarnings("this-escape")
    public CouponTestNode(CouponTestData data) {
        super(Children.LEAF, Lookups.singleton(data));
        this.data = data;
        data.addPropertyChangeListener(WeakListeners.propertyChange(this, data));
    }

    @Override
    public String getDisplayName() {
        return data.getName();
    }

    @Override
    protected Sheet createSheet() {
        Sheet sheet = Sheet.createDefault();
        Sheet.Set general = Sheet.createPropertiesSet();
        general.setName("GeneralProperties");
        general.setDisplayName(NbBundle.getMessage(CouponTestNode.class, "CouponTestNode.GeneralProperties"));
        try {
            PropertySupport.Reflection<String> name = new PropertySupport.Reflection<>(data, String.class, CouponTestData.PROP_NAME);
            name.setDisplayName(NbBundle.getMessage(CouponTestNode.class, "CouponTestNode.Name"));
            general.put(name);
        } catch (NoSuchMethodException ex) {
            Exceptions.printStackTrace(ex);
        }
        sheet.put(general);
        return sheet;
    }

    @Override
    public Image getIcon(int type) {
        return ImageUtilities.loadImage(CouponTestsNode.ICON);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        if (CouponTestData.PROP_NAME.equals(evt.getPropertyName())) {
            fireDisplayNameChange(null, getDisplayName());
        }
    }

    @Override
    public Action[] getActions(boolean context) {
        List<Action> actions = new ArrayList<>(Arrays.asList(super.getActions(context)));
        actions.add(null);
        actions.addAll(Utilities.actionsForPath("eLamXActions/CouponTest"));
        return actions.toArray(new Action[0]);
    }

    @Override
    public Action getPreferredAction() {
        return Actions.forID("CouponTest", "de.elamx.coupontestsui.actions.OpenCouponTestAction");
    }
}
