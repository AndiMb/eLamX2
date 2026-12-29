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
package de.elamx.failureview3d;

import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Material;
import java.util.prefs.Preferences;

/**
 * Werte des Materials, mit dem die Kriterien gezeichnet werden. Neben den
 * Festigkeiten gehören die Steifigkeiten dazu, einige Kriterien verwenden sie.
 */
final class MaterialValues {

    private static final String PREFIX = "FailureView3DPropertiesTopComponent.";

    private MaterialValues() {
    }

    static void copy(Material from, DefaultMaterial to) {
        to.setEpar(from.getEpar());
        to.setEnor(from.getEnor());
        to.setNue12(from.getNue12());
        to.setG(from.getG());
        to.setRParTen(from.getRParTen());
        to.setRParCom(from.getRParCom());
        to.setRNorTen(from.getRNorTen());
        to.setRNorCom(from.getRNorCom());
        to.setRShear(from.getRShear());
        for (String key : from.getAdditionalValueKeySet()) {
            to.putAdditionalValue(key, from.getAdditionalValue(key));
        }
    }

    static DefaultMaterial load(Preferences preferences, String name) {
        DefaultMaterial material = new DefaultMaterial("1", name,
                preferences.getDouble(PREFIX + "Epar", 141000.0),
                preferences.getDouble(PREFIX + "Enor", 10000.0),
                preferences.getDouble(PREFIX + "Nue12", 0.28),
                preferences.getDouble(PREFIX + "G", 4500.0), 1.65, false);
        material.setRParTen(preferences.getDouble(PREFIX + "RParTen", 1500.0));
        material.setRParCom(preferences.getDouble(PREFIX + "RParCom", 1000.0));
        material.setRNorTen(preferences.getDouble(PREFIX + "RNorTen", 180.0));
        material.setRNorCom(preferences.getDouble(PREFIX + "RNorCom", 240.0));
        material.setRShear(preferences.getDouble(PREFIX + "RShear", 150.0));
        return material;
    }

    static void store(Material material, Preferences preferences) {
        preferences.putDouble(PREFIX + "Epar", material.getEpar());
        preferences.putDouble(PREFIX + "Enor", material.getEnor());
        preferences.putDouble(PREFIX + "Nue12", material.getNue12());
        preferences.putDouble(PREFIX + "G", material.getG());
        preferences.putDouble(PREFIX + "RParTen", material.getRParTen());
        preferences.putDouble(PREFIX + "RParCom", material.getRParCom());
        preferences.putDouble(PREFIX + "RNorTen", material.getRNorTen());
        preferences.putDouble(PREFIX + "RNorCom", material.getRNorCom());
        preferences.putDouble(PREFIX + "RShear", material.getRShear());
    }
}
