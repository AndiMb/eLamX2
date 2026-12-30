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
package de.elamx.clt.pressurevesselui.services;

import de.elamx.clt.pressurevessel.PressureVesselInput;
import de.elamx.clt.pressurevessel.TubeInput;
import de.elamx.clt.pressurevessel.TubeQuantity;
import de.elamx.clt.pressurevessel.optimization.TubeReserveFactorImplementation;
import de.elamx.clt.pressurevesselui.CLT_PressureVesselTopComponent;
import de.elamx.core.propertyeditor.ForcePropertyEditorSupport;
import de.elamx.core.propertyeditor.MoisturePropertyEditorSupport;
import de.elamx.core.propertyeditor.ThicknessPropertyEditorSupport;
import java.awt.Image;
import java.beans.PropertyEditor;
import java.util.List;
import javax.swing.Action;
import org.openide.nodes.AbstractNode;
import org.openide.nodes.Children;
import org.openide.nodes.PropertySupport;
import org.openide.nodes.Sheet;
import org.openide.util.Exceptions;
import org.openide.util.ImageUtilities;
import org.openide.util.NbBundle;
import org.openide.util.Utilities;
import org.openide.util.lookup.Lookups;

/** Eingaben der Nebenbedingung für ein Rohr */
final class TubeConstraintNode extends AbstractNode {

    private final PressureVesselInput input;

    @SuppressWarnings("this-escape")
    TubeConstraintNode(TubeReserveFactorImplementation tube) {
        super(Children.LEAF, Lookups.singleton(tube));
        input = tube.getInput();
        setDisplayName(NbBundle.getMessage(TubeConstraintNode.class, "TubeConstraint.name"));
        setShortDescription(NbBundle.getMessage(TubeConstraintNode.class, "TubeConstraint.tip"));
    }

    @Override
    public Image getIcon(int type) {
        return ImageUtilities.loadImage("de/elamx/clt/pressurevesselui/resources/pressurevessel.png");
    }

    @Override
    protected Sheet createSheet() {
        Sheet.Set set = Sheet.createPropertiesSet();
        try {
            PropertySupport.Reflection<Double> radius = new PropertySupport.Reflection<>(input, double.class, PressureVesselInput.PROP_RADIUS);
            radius.setDisplayName(getLabel(CLT_PressureVesselTopComponent.class, "CLT_PressureVesselTopComponent.radiusLabel.text"));
            radius.setPropertyEditorClass(ForcePropertyEditorSupport.class);
            set.put(radius);
            set.put(new RadiusTypeProperty(input));
            set.put(new QuantityProperty(input.getTube(), TubeQuantity.LENGTH));
            set.put(new QuantityProperty(input.getTube(), TubeQuantity.AXIAL_FORCE));
            set.put(new QuantityProperty(input.getTube(), TubeQuantity.BENDING_MOMENT));
            set.put(new QuantityProperty(input.getTube(), TubeQuantity.TORQUE));
            PropertySupport.Reflection<Double> pressure = new PropertySupport.Reflection<>(input, double.class, PressureVesselInput.PROP_PRESSURE);
            pressure.setDisplayName(getLabel(CLT_PressureVesselTopComponent.class, "CLT_PressureVesselTopComponent.pressureLabel.text"));
            pressure.setShortDescription(NbBundle.getMessage(TubeConstraintNode.class, "TubeConstraint.pressure.tip"));
            pressure.setPropertyEditorClass(MoisturePropertyEditorSupport.class);
            set.put(pressure);
            PropertySupport.Reflection<Boolean> endCaps = new PropertySupport.Reflection<>(input.getTube(), boolean.class, "endCaps");
            endCaps.setDisplayName(getLabel(CLT_PressureVesselTopComponent.class, "TubePanel.endCaps"));
            endCaps.setShortDescription(getLabel(CLT_PressureVesselTopComponent.class, "TubePanel.endCaps.tip"));
            set.put(endCaps);
        } catch (NoSuchMethodException ex) {
            Exceptions.printStackTrace(ex);
        }
        Sheet sheet = Sheet.createDefault();
        sheet.put(set);
        return sheet;
    }

    /** @return Beschriftung des Fensters ohne den Doppelpunkt */
    private static String getLabel(Class<?> source, String key) {
        String label = NbBundle.getMessage(source, key);
        return label.endsWith(":") ? label.substring(0, label.length() - 1) : label;
    }

    @Override
    public Action[] getActions(boolean popup) {
        List<? extends Action> actions = Utilities.actionsForPath("eLamXActions/OptimizationConstraints");
        return actions.toArray(Action[]::new);
    }

    private static final class QuantityProperty extends PropertySupport.ReadWrite<Double> {

        private final TubeInput tube;
        private final TubeQuantity quantity;

        QuantityProperty(TubeInput tube, TubeQuantity quantity) {
            super(quantity.name(), Double.class, getLabel(CLT_PressureVesselTopComponent.class, "InputPanel." + quantity.name()) + " [" + quantity.getUnit() + "]", null);
            this.tube = tube;
            this.quantity = quantity;
        }

        @Override
        public Double getValue() {
            return tube.get(quantity);
        }

        @Override
        public void setValue(Double value) {
            if (value == null || !quantity.isAllowed(value)) {
                throw new IllegalArgumentException(NbBundle.getMessage(TubeConstraintNode.class, "TubeConstraint.invalid", getDisplayName()));
            }
            tube.set(quantity, value);
        }

        @Override
        public PropertyEditor getPropertyEditor() {
            return quantity == TubeQuantity.LENGTH ? new ThicknessPropertyEditorSupport() : new ForcePropertyEditorSupport();
        }
    }
}
