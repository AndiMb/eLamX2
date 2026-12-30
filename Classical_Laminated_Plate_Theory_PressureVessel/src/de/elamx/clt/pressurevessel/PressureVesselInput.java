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
package de.elamx.clt.pressurevessel;

import de.elamx.clt.*;
import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import org.openide.util.NbBundle;

/**
 *
 * @author Andreas Hauffe
 */
public class PressureVesselInput {
    
    public static final String PROP_PRESSURE = "Pressure";
    public static final String PROP_RADIUS = "Radius";
    public static final String PROP_RADIUSTYPE = "RadiusType";
    /** Eine der weiteren Lasten hat sich geändert, siehe {@link #getTube()} */
    public static final String PROP_TUBE = "Tube";
    
    public static final int RADIUSTYPE_INNER = 1;
    public static final int RADIUSTYPE_MEAN  = 2;
    public static final int RADIUSTYPE_OUTER = 4;
    
    private final Loads load = new Loads();
    private final Strains strains = new Strains();
    private boolean[] useStrains = new boolean[]{false, false, false, true, true, true};
    
    private double pressure = 0.0;
    private double radius = 1.0;
    private int radiusType = RADIUSTYPE_MEAN;
    private final TubeInput tube = new TubeInput();
    
    @SuppressWarnings("this-escape")
    public PressureVesselInput() {
        tube.addPropertyChangeListener(evt -> firePropertyChange(PROP_TUBE, null, null));
    }

    /** @return weitere Lasten und Länge des Rohres */
    public TubeInput getTube() {
        return tube;
    }

    public double getPressure() {
        return pressure;
    }

    public void setPressure(double pressure) {
        double oldval = this.pressure;
        this.pressure = pressure;
        firePropertyChange(PROP_PRESSURE, oldval, this.pressure);
    }

    public double getRadius() {
        return radius;
    }

    public void setRadius(double radius) {
        double oldval = this.radius;
        this.radius = radius;
        firePropertyChange(PROP_RADIUS, oldval, this.radius);
    }
    
    public void setRadiusType(int type){
        int oldval = this.radiusType;
        this.radiusType = type;
        firePropertyChange(PROP_RADIUSTYPE, oldval, this.radiusType);
    }
    
    public int getRadiusType(){
        return radiusType;
    }
    
    public double getMeanRadius(double thickness){
        double meanRadius = radius;
        if (radiusType == RADIUSTYPE_INNER){
            meanRadius += thickness/2.0;
        }else if (radiusType == RADIUSTYPE_OUTER){
            meanRadius -= thickness/2.0;
        }
        return meanRadius;
    }
    
    /**
     * @throws ArithmeticException mit einer Meldung, wenn die Wand dicker ist als
     * der Radius. Lasten und Dehnungen wären sonst sinnlos oder unendlich.
     */
    public void checkInput(double thickness){
        if (!(getMeanRadius(thickness) > thickness/2.0 && Double.isFinite(radius) && Double.isFinite(pressure))){
            throw new ArithmeticException(NbBundle.getMessage(PressureVesselInput.class, "PressureVesselInput.error.radius"));
        }
    }

    /**
     * Setzt die Schnittkräfte in der Wand.
     *
     * @param side 1 für die Seite, auf der die Biegung zieht, -1 für die andere
     */
    void setLoads(Loads loads, double thickness, int side){
        double meanRadius = getMeanRadius(thickness);
        double nx = tube.isEndCaps() ? (pressure * meanRadius)/2.0 : 0.0;
        double nxy = 0.0;
        if (tube.isUsed()){
            double area = Math.PI*meanRadius*meanRadius;
            nx += tube.get(TubeQuantity.AXIAL_FORCE)/(2.0*Math.PI*meanRadius) + side*Math.abs(tube.get(TubeQuantity.BENDING_MOMENT))/area;
            nxy = tube.get(TubeQuantity.TORQUE)/(2.0*area);
        }
        loads.setN_x(nx);
        loads.setN_y(pressure * meanRadius);
        loads.setN_xy(nxy);
    }

    /** @return ob die Wand Außendruck trägt, das Beulen ohne Länge aber nicht geprüft wird */
    public boolean isBucklingUnchecked(){
        return pressure < 0.0 && !tube.isGiven(TubeQuantity.LENGTH);
    }

    private void recalcLoads(double thickness){
        setLoads(load, thickness, 1);
        strains.setKappa_x(0.0);
        strains.setKappa_y(0.0);
        strains.setKappa_xy(0.0);
    }

    @SuppressWarnings("this-escape")
    private transient final PropertyChangeSupport propertyChangeSupport = new PropertyChangeSupport(this);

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
    
    private void firePropertyChange(String propertyName, Object oldValue, Object newValue){
        propertyChangeSupport.firePropertyChange(propertyName, oldValue, newValue);
    }
    
    public void fireIndexedPropertyChange(String propertyName, int index, boolean oldValue, boolean newValue) {
        propertyChangeSupport.fireIndexedPropertyChange(propertyName, index, oldValue, newValue);
    }
    
    public PressureVesselInput copy(){
        PressureVesselInput input = new PressureVesselInput();
        
        input.setPressure(pressure);
        input.setRadius(radius);
        input.setRadiusType(radiusType);
        tube.copyTo(input.tube);
        
        return input;
    }
    
    public Loads getLoad(double thickness){
        recalcLoads(thickness);
        return load;
    }
    
    public Strains getStrains(){
        return strains;
    }

    /**
     * Get the value of useStrains
     *
     * @return the value of useStrains
     */
    public boolean[] isUseStrains() {
        return useStrains;
    }
}
