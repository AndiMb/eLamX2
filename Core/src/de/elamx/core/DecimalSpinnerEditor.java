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
package de.elamx.core;

import java.text.DecimalFormatSymbols;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.text.DefaultFormatterFactory;
import javax.swing.text.NumberFormatter;

/**
 * Eingabefeld für Zahlen-Spinner mit dem eingestellten Dezimaltrennzeichen. Wie
 * die übrigen Zahlenfelder liest es nur vollständige Zahlen.
 */
public class DecimalSpinnerEditor extends JSpinner.NumberEditor {

    @SuppressWarnings("this-escape")
    public DecimalSpinnerEditor(JSpinner spinner) {
        super(spinner);
        SpinnerNumberModel model = (SpinnerNumberModel) spinner.getModel();
        ELamXDecimalFormat format = new ELamXDecimalFormat(getFormat().toPattern(),
                new DecimalFormatSymbols(GlobalProperties.getDefault().getActualLocale()));
        // Sonst wird aus „1.5“ bei deutschem Format 15
        format.setGroupingUsed(false);
        format.setParseIntegerOnly(model.getValue() instanceof Integer);
        NumberFormatter formatter = new NumberFormatter(format);
        formatter.setValueClass(model.getValue().getClass());
        formatter.setMinimum(model.getMinimum());
        formatter.setMaximum(model.getMaximum());
        getTextField().setFormatterFactory(new DefaultFormatterFactory(formatter));
    }
}
