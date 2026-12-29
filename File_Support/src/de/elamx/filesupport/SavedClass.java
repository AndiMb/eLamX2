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
package de.elamx.filesupport;

import java.util.Collection;
import java.util.Map;
import org.w3c.dom.Element;

/**
 * Findet zu einem Klassennamen aus der Projektdatei die heutige Klasse. Die
 * Datei nennt Kriterien, Modelle, Optimierer usw. mit vollem Klassennamen. Wer
 * eine solche Klasse umbenennt oder verschiebt, trägt sie in {@link #ALIASES}
 * ein, sonst sind ältere Dateien nicht mehr lesbar. Geschrieben wird weiter der
 * alte Name, damit auch ältere Programme neue Dateien lesen.
 */
public final class SavedClass {

    /** alter Klassenname -&gt; neuer Klassenname */
    private static final Map<String, String> ALIASES = Map.of(
            "de.elamx.clt.optimization.MinimalReserveFactorImplementation", "de.elamx.clt.reservefactor.MinimalReserveFactorImplementation");

    private SavedClass() {
    }

    /** @return heutiger Name der gespeicherten Klasse */
    public static String getCurrentName(String savedName) {
        return getCurrentName(savedName, ALIASES);
    }

    static String getCurrentName(String savedName, Map<String, String> aliases) {
        return savedName == null ? null : aliases.getOrDefault(savedName, savedName);
    }

    /** @return Name, unter dem die Klasse in der Projektdatei steht */
    public static String getSavedName(Class<?> savedClass) {
        return getSavedName(savedClass.getName(), ALIASES);
    }

    static String getSavedName(String currentName, Map<String, String> aliases) {
        for (Map.Entry<String, String> alias : aliases.entrySet()) {
            if (alias.getValue().equals(currentName)) {
                return alias.getKey();
            }
        }
        return currentName;
    }

    /** @return das Objekt der gespeicherten Klasse, {@code null}, wenn keines dabei ist */
    public static <T> T find(Collection<? extends T> candidates, String savedName) {
        String name = getCurrentName(savedName);
        for (T candidate : candidates) {
            if (candidate.getClass().getName().equals(name)) {
                return candidate;
            }
        }
        return null;
    }

    /**
     * Liest einen Klassennamen und liefert das passende Objekt. Fehlt der Wert,
     * gilt die Vorgabe; ist die Klasse unbekannt, wird das zusätzlich gemeldet.
     */
    public static <T> T read(Element parent, String tag, Collection<? extends T> candidates, Class<? extends T> defaultClass) {
        String savedName = XmlValues.getText(parent, tag);
        T found = find(candidates, savedName);
        if (found == null) {
            found = find(candidates, defaultClass.getName());
            if (savedName != null) {
                LoadReport.addReplaced(parent, savedName, defaultClass.getSimpleName());
            }
        }
        return found;
    }
}
