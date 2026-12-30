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

import de.elamx.filesupport.LoadSaveHook;
import de.elamx.filesupport.XmlValues;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.eLamXLookup;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import org.openide.util.lookup.ServiceProvider;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/**
 * Herkunft der Festigkeiten, die aus Versuchen übernommen sind. In der Projektdatei steht sie als Attribute am Material: Unbekannte
 * Elemente mit Text könnte die Web-Version nicht öffnen.
 */
@ServiceProvider(service = LoadSaveHook.class, position = 2210)
public class MaterialOrigin implements LoadSaveHook {

    /**
     * @param source je Festigkeit Versuchsreihe, Wert und Abminderung
     * @param basis je Festigkeit die statistische Grundlage, etwa „RParTen: B“; die übrigen Festigkeiten haben sie nicht
     */
    record Origin(String source, String basis) {
    }

    private static final String SEPARATOR = "; ";

    /** Angaben mit den Festigkeiten, für die sie gelten */
    private record Entry(Origin origin, Map<String, Double> values) {
    }

    private static final Map<DefaultMaterial, Entry> ENTRIES = new WeakHashMap<>();

    /** @return {@code null} ohne Angaben. Für Festigkeiten, die inzwischen geändert sind, gelten sie nicht mehr. */
    static synchronized Origin get(DefaultMaterial material) {
        Entry entry = ENTRIES.get(material);
        if (entry == null) {
            return null;
        }
        Origin origin = entry.origin;
        for (Map.Entry<String, Double> now : getValues(material).entrySet()) {
            if (!now.getValue().equals(entry.values.get(now.getKey()))) {
                origin = new Origin(without(origin.source, now.getKey()), without(origin.basis, now.getKey()));
            }
        }
        return origin.source.isEmpty() ? null : origin;
    }

    static synchronized void set(DefaultMaterial material, Origin origin) {
        ENTRIES.put(material, new Entry(origin, getValues(material)));
    }

    /** @param old Angaben des Ausgangsmaterials oder {@code null}; die zu {@code key} werden ersetzt */
    static Origin add(Origin old, String key, String source, String basis) {
        return new Origin(add(old == null ? "" : old.source, key, source), add(old == null ? "" : old.basis, key, basis));
    }

    private static String add(String list, String key, String text) {
        String rest = without(list, key);
        return (rest.isEmpty() ? "" : rest + SEPARATOR) + key + ": " + text.replace(';', ',');
    }

    private static String without(String list, String key) {
        return Arrays.stream(list.split(SEPARATOR)).filter(part -> !part.startsWith(key + ":")).collect(Collectors.joining(SEPARATOR));
    }

    private static Map<String, Double> getValues(DefaultMaterial material) {
        Map<String, Double> values = new HashMap<>();
        StrengthTarget.of(material).forEach(target -> values.put(target.key(), target.getter().applyAsDouble(material)));
        return values;
    }

    private static Map<String, DefaultMaterial> getMaterials() {
        Map<String, DefaultMaterial> materials = new HashMap<>();
        eLamXLookup.getDefault().lookupAll(DefaultMaterial.class).forEach(material -> materials.put(material.getUUID(), material));
        return materials;
    }

    @Override
    public void load(Element eLamXElement) {
        Map<String, DefaultMaterial> materials = getMaterials();
        for (Element list : XmlValues.getElements(eLamXElement, "materials")) {
            for (Element element : XmlValues.getElements(list, "material")) {
                DefaultMaterial material = materials.get(element.getAttribute("uuid"));
                if (material != null && element.hasAttribute("source")) {
                    set(material, new Origin(element.getAttribute("source"), element.getAttribute("basis")));
                }
            }
        }
    }

    @Override
    public void store(Document doc, Element eLamXElement) {
        Map<String, DefaultMaterial> materials = getMaterials();
        for (Element list : XmlValues.getElements(eLamXElement, "materials")) {
            for (Element element : XmlValues.getElements(list, "material")) {
                DefaultMaterial material = materials.get(element.getAttribute("uuid"));
                if (material != null) {
                    Origin origin = get(material);
                    set(element, "source", origin == null ? "" : origin.source());
                    set(element, "basis", origin == null ? "" : origin.basis());
                }
            }
        }
    }

    private static void set(Element element, String name, String value) {
        if (value.isEmpty()) {
            element.removeAttribute(name);
        } else {
            element.setAttribute(name, value);
        }
    }
}
