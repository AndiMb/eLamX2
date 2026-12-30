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
package de.elamx.clt.springin;

import de.elamx.clt.CLT_Laminate;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.beans.PropertyEditor;
import org.openide.util.NbBundle;

/**
 *
 * @author Andreas Hauffe
 */
public abstract class SpringInModel {

    private String name;

    public static final String PROP_NAME = "name";

    public SpringInModel(String name) {
        this.name = name;
    }

    /**
     * Get the value of name
     *
     * @return the value of name
     */
    public String getName() {
        return name;
    }

    /**
     * Set the value of name
     *
     * @param name new value of name
     */
    public void setName(String name) {
        String oldName = this.name;
        this.name = name;
        propertyChangeSupport.firePropertyChange(PROP_NAME, oldName, name);
    }

    public abstract String getDisplayName();

    public abstract Property[] getPropertyDefinitions();

    public abstract SpringInResult getResult(CLT_Laminate laminate, SpringInInput input);

    /**
     * Dehnung bezogen auf die verformte Dicke.
     *
     * @param change Dehnungsunterschied zwischen Umfang und Dicke
     * @param thicknessStrain Dehnung in Dickenrichtung, bei -1 wäre die Dicke null
     */
    protected static double getRelativeStrain(double change, double thicknessStrain) {
        double strain = change / (1.0 + thicknessStrain);
        if (!(1.0 + thicknessStrain > 0.0) || !Double.isFinite(strain)) {
            throw new ArithmeticException(NbBundle.getMessage(SpringInModel.class, "SpringInModel.error.thickness", 100.0 * thicknessStrain));
        }
        return strain;
    }
    
    public abstract SpringInModel getCopy();
    
    public abstract String checkInput(CLT_Laminate laminat);

    @SuppressWarnings("this-escape")
    protected transient final PropertyChangeSupport propertyChangeSupport = new PropertyChangeSupport(this);

    /**
     * Add PropertyChangeListener.
     *
     * @param listener
     */
    public void addPropertyChangeListener(PropertyChangeListener listener) {
        propertyChangeSupport.addPropertyChangeListener(listener);
    }

    /**
     * Remove PropertyChangeListener.
     *
     * @param listener
     */
    public void removePropertyChangeListener(PropertyChangeListener listener) {
        propertyChangeSupport.removePropertyChangeListener(listener);
    }

    public class Property {

        private final String name;
        private final Class<? extends Object> cl;
        private final String displayName;
        private final Class<? extends PropertyEditor> editorClass;
        private final String shortDescription;

        public Property(String name, Class<? extends Object> cl, String displayName, String shortDescription, Class<? extends PropertyEditor> editorClass) {
            this.name = name;
            this.cl = cl;
            this.displayName = displayName;
            this.editorClass = editorClass;
            this.shortDescription = shortDescription;
        }

        public String getName() {
            return name;
        }

        public Class<? extends Object> getCl() {
            return cl;
        }

        public String getDisplayName() {
            return displayName;
        }

        public Class<? extends PropertyEditor> getEditorClass() {
            return editorClass;
        }

        public String getShortDescription() {
            return shortDescription;
        }
    }

}
