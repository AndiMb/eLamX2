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
package de.elamx.core.propertyeditor;

import java.beans.PropertyEditorSupport;
import java.text.NumberFormat;
import java.text.ParseException;

/**
 * Grundlage der Zahleneditoren. Unlesbarer Text ist ein Fehler, den das
 * Eigenschaftsblatt anzeigt; der bisherige Wert bleibt dann erhalten.
 */
public abstract class NumberPropertyEditorSupport extends PropertyEditorSupport {

    private final NumberFormat format;

    protected NumberPropertyEditorSupport(NumberFormat format) {
        this.format = format;
    }

    @Override
    public String getAsText() {
        Number number = (Number) getValue();
        // + 0.0 macht aus -0.0 die 0.0
        return format.format(number == null ? 0.0 : number.doubleValue() + 0.0);
    }

    @Override
    public void setAsText(String text) {
        try {
            setValue(toValue(format.parse(text)));
        } catch (ParseException ex) {
            throw new IllegalArgumentException(ex.getLocalizedMessage(), ex);
        }
    }

    /** Wandelt die gelesene Zahl in den Typ der Eigenschaft um und prüft sie. */
    protected Object toValue(Number number) {
        return number.doubleValue();
    }
}
