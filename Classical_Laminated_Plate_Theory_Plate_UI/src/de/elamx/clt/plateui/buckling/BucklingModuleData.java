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
package de.elamx.clt.plateui.buckling;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.plate.BucklingInput;
import de.elamx.clt.plate.BucklingResult;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.eLamXLookup;
import de.elamx.laminate.modules.eLamXModuleData;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import org.openide.util.NbBundle;
import org.openide.util.WeakListeners;

/**
 *
 * @author Andreas Hauffe
 */
public class BucklingModuleData extends eLamXModuleData implements PropertyChangeListener{
    
    private final BucklingInput input;
    
    private BucklingResult result = null;
    public static final String PROP_RESULT = "PROP_RESULT";
    
    public BucklingModuleData(Laminat laminat){
        this(laminat, new BucklingInput());
    }

    @SuppressWarnings("this-escape")
    public BucklingModuleData(Laminat laminat, BucklingInput input) {
        super(laminat, NbBundle.getMessage(BucklingModuleData.class, "BucklingModule.name"));
        this.input = input;
        this.input.addPropertyChangeListener(WeakListeners.propertyChange(this, this.input));
    }

    public BucklingInput getBucklingInput() {
        return input;
    }

    public Double getAlphaBar() {
        if (this.getBucklingInput().getStiffenerProperties().isEmpty()) {
            CLT_Laminate clt_lam = this.getLaminat().getLookup().lookup(CLT_Laminate.class);
            if (clt_lam == null) {
                clt_lam = new CLT_Laminate(this.getLaminat());
            }
            double D11 = clt_lam.getDMatrix()[0][0];
            double D22 = clt_lam.getDMatrix()[1][1];

            return this.getBucklingInput().getLength()/this.getBucklingInput().getWidth()*Math.pow((D22/D11),0.25);
        } else {
            return null;
        }
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        eLamXLookup.getDefault().setModified(true);
    }

    /**
     * @return the result
     */
    public BucklingResult getResult() {
        return result;
    }

    /**
     * @param result the result to set
     */
    public void setResult(BucklingResult result) {
        BucklingResult oldResult = this.result;
        this.result = result;
        firePropertyChange(PROP_RESULT, oldResult, result);
    }

    @Override
    public eLamXModuleData copy(Laminat laminate) {
        BucklingModuleData copy = new BucklingModuleData(laminate, (BucklingInput)input.copy());
        copy.setName(getName());
        return copy;
    }
}
