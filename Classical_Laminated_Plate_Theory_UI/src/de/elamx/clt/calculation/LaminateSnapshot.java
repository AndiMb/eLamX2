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
package de.elamx.clt.calculation;

import de.elamx.clt.CLT_Laminate;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Material;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Stand eines Laminats für eine Rechnung im Hintergrund: eine unabhängige Kopie
 * zum Rechnen und die Werte, an denen sich erkennen lässt, ob das Laminat noch
 * dasselbe ist. Nur auf dem EDT anlegen und vergleichen.
 */
public final class LaminateSnapshot {

    private final CLT_Laminate laminate;
    private final List<Object> values;

    public LaminateSnapshot(Laminat laminat) {
        Laminat copy = laminat.getCopyWithoutListener(false);
        copy.setInvertZ(laminat.isInvertZ());
        copy.setOffset(laminat.getOffset());
        laminate = new CLT_Laminate(copy);
        values = getValues(laminat);
    }

    /**
     * @return die Kopie, mit der gerechnet wird
     */
    public CLT_Laminate getLaminate() {
        return laminate;
    }

    /**
     * Ein Laminat meldet auch dann eine Änderung, wenn nur sein Name wechselt oder
     * eine Berechnung hinzukommt. Verglichen wird daher, was in Rechnungen eingeht.
     */
    public boolean matches(Laminat laminat) {
        return values.equals(getValues(laminat));
    }

    private static List<Object> getValues(Laminat laminat) {
        List<Object> list = new ArrayList<>();
        list.addAll(Arrays.asList(laminat.isSymmetric(), laminat.isWithMiddleLayer(), laminat.isInvertZ(), laminat.getOffset()));
        for (DataLayer layer : laminat.getOriginalLayers()) {
            Material m = layer.getMaterial();
            list.addAll(Arrays.asList(layer.getAngle(), layer.getThickness(), layer.getCriterion(),
                    m.getEpar(), m.getEnor(), m.getNue12(), m.getNue21(), m.getG(), m.getG13(), m.getG23(), m.getRho(),
                    m.getAlphaTPar(), m.getAlphaTNor(), m.getBetaPar(), m.getBetaNor(),
                    m.getRParTen(), m.getRParCom(), m.getRNorTen(), m.getRNorCom(), m.getRShear()));
            list.addAll(Arrays.asList(layer.getCriterionLevel(), layer.getSecondCriterion(), layer.getSecondCriterionLevel()));
            TreeMap<String, Double> additionalValues = new TreeMap<>();
            for (String key : new TreeSet<>(m.getAdditionalValueKeySet())) {
                additionalValues.put(key, m.getAdditionalValue(key));
            }
            list.add(additionalValues);
        }
        return list;
    }
}
