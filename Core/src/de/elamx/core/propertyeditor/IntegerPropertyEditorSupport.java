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
import org.openide.util.NbBundle;

/**
 *
 * @author raedel
 */
public class IntegerPropertyEditorSupport extends NumberPropertyEditorSupport {

    public IntegerPropertyEditorSupport(){
        super(integerFormat());
    }

    @SuppressWarnings("this-escape")
    public IntegerPropertyEditorSupport(Object source){
        super(integerFormat());
        setSource(source);
    }

    private static NumberFormat integerFormat() {
        return new ELamXDecimalFormat("0", new DecimalFormatSymbols(GlobalProperties.getDefault().getActualLocale()));
    }

    @Override
    protected Object toValue(Number number) {
        double value = number.doubleValue();
        if (value != (int) value) {
            throw new IllegalArgumentException(NbBundle.getMessage(ELamXDecimalFormat.class, "IntegerPropertyEditorSupport.noInteger", number));
        }
        return (int) value;
    }
}
