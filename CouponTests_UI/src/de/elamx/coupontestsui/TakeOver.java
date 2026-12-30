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

import de.elamx.core.GlobalProperties;
import de.elamx.coupontests.CouponResult;
import de.elamx.coupontests.StrengthBasis;
import de.elamx.coupontests.StrengthUnit;
import de.elamx.laminate.DefaultMaterial;
import java.util.Locale;
import org.openide.util.NbBundle;

/**
 * Übernimmt einen Versuchswert in die Kopie eines Materials. Er ersetzt die Festigkeit, statt die vorhandene abzumindern: So wirkt der
 * Faktor nur einmal, auch wenn das Ausgangsmaterial schon abgemindert ist.
 *
 * @param factor Abminderung, größer als 0 und höchstens 1
 */
record TakeOver(CouponTestData data, DefaultMaterial material, StrengthTarget target, StrengthBasis basis, double factor) {

    /** @return warum die Übernahme nicht möglich ist, sonst {@code null} */
    String getError() {
        if (material == null || target == null) {
            return text("nomaterial");
        }
        if (data.getResult() == null) {
            return data.getError();
        }
        if (StrengthUnit.find(data.getUnit()) == null) {
            return NbBundle.getMessage(TakeOver.class, "TakeOver.unit", data.getUnit());
        }
        if (!(factor > 0.0 && factor <= 1.0)) {
            return text("factor");
        }
        double value = data.getResult().get(basis);
        return Double.isNaN(value) ? text("nobasis") : value > 0.0 ? null : text("notpositive");
    }

    /** @return neue Festigkeit in MPa */
    double getValue() {
        return StrengthUnit.find(data.getUnit()).toMPa(data.getResult().get(basis)) * factor;
    }

    /** @return Name des neuen Materials. Der Zusatz zeigt in jeder Auswahl, dass und wie weit die Festigkeit abgemindert ist. */
    String getName() {
        String reduction = factor == 1.0 ? "" : " × " + GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_DOUBLE).format(factor);
        return material.getName() + " [" + target.name() + ": " + getName(basis) + reduction + "]";
    }

    /** Erzeugt das Material und nimmt es ins Projekt auf. Das Ausgangsmaterial bleibt, wie es ist. */
    DefaultMaterial apply() {
        String error = getError();
        if (error != null) {
            throw new IllegalStateException(error);
        }
        CouponResult result = data.getResult();
        // getCopy nimmt die Kopie schon ins Projekt auf
        DefaultMaterial copy = (DefaultMaterial) material.getCopy();
        copy.setName(getName());
        target.setter().accept(copy, getValue());
        String source = String.format(Locale.ROOT, "%s, %s %.6g %s x %s, n = %d%s", data.getName(), basis.getKey(), result.get(basis),
                data.getUnit(), Double.toString(factor), result.count(), data.isModifiedCv() ? ", modified CV" : "");
        MaterialOrigin.set(copy, MaterialOrigin.add(MaterialOrigin.get(material), target.key(), source, factor == 1.0 ? basis.getKey() : basis.getKey() + " x " + factor));
        return copy;
    }

    static String getName(StrengthBasis basis) {
        return text("basis." + basis.name());
    }

    private static String text(String key) {
        return NbBundle.getMessage(TakeOver.class, "TakeOver." + key);
    }
}
