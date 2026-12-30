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
package de.elamx.coupontestsui;

import de.elamx.coupontests.CouponEvaluation;
import de.elamx.coupontests.CouponResult;
import de.elamx.coupontests.CouponValues;
import de.elamx.laminate.ELamXObject;
import java.util.UUID;
import org.openide.util.NbBundle;

/** Versuchsreihe im Projekt. Das Ergebnis folgt sofort aus jeder Eingabe. */
public final class CouponTestData extends ELamXObject {

    /** Eingabe und damit das Ergebnis haben sich geändert */
    public static final String PROP_INPUT = "PROP_INPUT";

    private String text = "";
    private String unit = "MPa";
    private boolean modifiedCv;
    private CouponResult result;
    private String error;

    @SuppressWarnings("this-escape")
    public CouponTestData() {
        super(UUID.randomUUID().toString(), NbBundle.getMessage(CouponTestData.class, "CouponTestData.name"), false);
        evaluate();
    }

    public CouponTestData copy() {
        CouponTestData copy = new CouponTestData();
        copy.setText(text);
        copy.setUnit(unit);
        copy.setModifiedCv(modifiedCv);
        copy.setName(getName());
        return copy;
    }

    /** @return Zahlenliste, wie sie eingegeben ist */
    public String getText() {
        return text;
    }

    public void setText(String text) {
        if (!text.equals(this.text)) {
            this.text = text;
            evaluate();
        }
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        if (!unit.equals(this.unit)) {
            this.unit = unit;
            evaluate();
        }
    }

    public boolean isModifiedCv() {
        return modifiedCv;
    }

    public void setModifiedCv(boolean modifiedCv) {
        if (modifiedCv != this.modifiedCv) {
            this.modifiedCv = modifiedCv;
            evaluate();
        }
    }

    private void evaluate() {
        try {
            result = CouponEvaluation.evaluate(CouponValues.parse(text), unit, modifiedCv);
            error = null;
        } catch (IllegalArgumentException ex) {
            result = null;
            error = ex.getLocalizedMessage();
        }
        firePropertyChange(PROP_INPUT, null, text);
    }

    /** @return {@code null}, solange die Eingabe nicht auswertbar ist */
    public CouponResult getResult() {
        return result;
    }

    /** @return warum es kein Ergebnis gibt, sonst {@code null} */
    public String getError() {
        return error;
    }

    @Override
    public int getUpdatePriority() {
        return 0;
    }
}
