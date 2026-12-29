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
package de.elamx.drapingui;

import de.elamx.draping.Body;
import de.elamx.draping.DrapingInput;
import de.elamx.draping.Fabric;
import de.elamx.draping.StartLine;
import de.elamx.draping.Surface;
import java.util.EnumMap;
import java.util.Map;
import org.openide.util.NbBundle;

/** Eine Einstellung im Vergleich: Körper mit Abmessungen und Lage der Lage. Nur auf dem EDT benutzen. */
final class Variant {

    /** Anfangswert der Maschenweite im Verhältnis zur Körpergröße */
    private static final double CELLS = 60.0;

    private Body body;
    /** Abmessungen je Körper, damit sie beim Wechseln erhalten bleiben */
    private final Map<Body, double[]> values = new EnumMap<>(Body.class);
    double startU;
    double startV;
    double warpAngle;
    double weaveAngle = 90.0;
    private double spacing;
    Fabric fabric = Fabric.WOVEN;
    StartLine startLine = StartLine.GEODESIC;

    Variant(Body body) {
        setBody(body);
    }

    Variant(Variant other) {
        set(other);
    }

    /** Übernimmt alle Angaben. */
    void set(Variant other) {
        body = other.body;
        values.clear();
        other.values.forEach((b, v) -> values.put(b, v.clone()));
        startU = other.startU;
        startV = other.startV;
        warpAngle = other.warpAngle;
        weaveAngle = other.weaveAngle;
        spacing = other.spacing;
        fabric = other.fabric;
        startLine = other.startLine;
    }

    Body getBody() {
        return body;
    }

    /** Wechselt den Körper; die Maschenweite passt sich seiner Größe an. */
    void setBody(Body body) {
        this.body = body;
        values.computeIfAbsent(body, Body::getInitialValues);
        double wanted = createSurface().getSize() / CELLS;
        spacing = Math.clamp(Math.rint(2.0 * wanted) / 2.0, getMinimumSpacing(), getMaximumSpacing());
    }

    double getValue(int index) {
        return values.get(body)[index];
    }

    void setValue(int index, double value) {
        values.get(body)[index] = value;
        setSpacing(spacing);
    }

    double getSpacing() {
        return spacing;
    }

    void setSpacing(double spacing) {
        this.spacing = Math.clamp(spacing, getMinimumSpacing(), getMaximumSpacing());
    }

    /** Auf Zehntel gerundet, damit die Grenzen im Eingabefeld stehen können */
    double getMinimumSpacing() {
        return Math.ceil(10.0 * DrapingInput.getMinimumSpacing(createSurface())) / 10.0;
    }

    double getMaximumSpacing() {
        return Math.floor(10.0 * DrapingInput.getMaximumSpacing(createSurface())) / 10.0;
    }

    private Surface createSurface() {
        return body.create(values.get(body));
    }

    DrapingInput createInput() {
        return new DrapingInput(createSurface(), startU, startV, warpAngle, weaveAngle, spacing, fabric, startLine);
    }

    static String getName(Body body) {
        return NbBundle.getMessage(Variant.class, "Body." + body.name());
    }
}
