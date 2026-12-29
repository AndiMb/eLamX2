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
package de.elamx.sandwich;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.EnumMap;
import java.util.Map;

/** Eingabe ohne die Deckschichten. */
public final class SandwichInput {

    /** Zahl der Ränder: x = min, x = max, y = min, y = max */
    public static final int EDGES = 4;

    private final Map<Quantity, Double> values = new EnumMap<>(Quantity.class);
    private final EdgeSupport[] edges = {EdgeSupport.SIMPLE, EdgeSupport.SIMPLE, EdgeSupport.SIMPLE, EdgeSupport.SIMPLE};
    private Structure structure = Structure.PLATE;
    private MeshQuality mesh = MeshQuality.MEDIUM;
    private final PropertyChangeSupport changes = new PropertyChangeSupport(this);

    public SandwichInput() {
        for (Quantity quantity : Quantity.values()) {
            values.put(quantity, quantity.getDefault());
        }
    }

    /** @return Kopie ohne die Listener */
    public SandwichInput copy() {
        SandwichInput copy = new SandwichInput();
        copy.values.putAll(values);
        System.arraycopy(edges, 0, copy.edges, 0, EDGES);
        copy.structure = structure;
        copy.mesh = mesh;
        return copy;
    }

    public double get(Quantity quantity) {
        return values.get(quantity);
    }

    public void set(Quantity quantity, double value) {
        if (!quantity.isAllowed(value)) {
            throw new IllegalArgumentException(quantity + " = " + value);
        }
        Double old = values.put(quantity, value);
        changes.firePropertyChange(quantity.name(), old, (Double) value);
    }

    public Structure getStructure() {
        return structure;
    }

    public void setStructure(Structure structure) {
        Structure old = this.structure;
        this.structure = structure;
        changes.firePropertyChange("structure", old, structure);
    }

    public MeshQuality getMesh() {
        return mesh;
    }

    public void setMesh(MeshQuality mesh) {
        MeshQuality old = this.mesh;
        this.mesh = mesh;
        changes.firePropertyChange("mesh", old, mesh);
    }

    public EdgeSupport getEdge(int edge) {
        return edges[edge];
    }

    public void setEdge(int edge, EdgeSupport support) {
        EdgeSupport old = edges[edge];
        edges[edge] = support;
        changes.fireIndexedPropertyChange("edge", edge, old, support);
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public void removePropertyChangeListener(PropertyChangeListener listener) {
        changes.removePropertyChangeListener(listener);
    }
}
