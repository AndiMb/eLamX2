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
package de.elamx.core.propertyeditor;

import de.elamx.core.ELamXDecimalFormat;
import de.elamx.core.GlobalProperties;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;

/**
 *
 * @author Andreas Hauffe
 */
public class FiberVolumeFractionPropertyEditorSupport extends NumberPropertyEditorSupport {

    public FiberVolumeFractionPropertyEditorSupport() {
        super(new ELamXDecimalFormat("0.######", new DecimalFormatSymbols(GlobalProperties.getDefault().getActualLocale())));
    }

    @Override
    public String getAsText() {
        Double d = (Double) getValue();
        NumberFormat percent = NumberFormat.getPercentInstance(GlobalProperties.getDefault().getActualLocale());
        percent.setGroupingUsed(false);
        percent.setMaximumFractionDigits(6);
        return percent.format(d == null ? 0.0 : d + 0.0);
    }

    /** Das Prozentzeichen und jeder Leerraum davor dürfen fehlen. */
    @Override
    public void setAsText(String s) {
        super.setAsText(s.replaceAll("[%\\s\\h]", ""));
    }

    @Override
    protected Object toValue(Number number) {
        return number.doubleValue() / 100.0;
    }
}
