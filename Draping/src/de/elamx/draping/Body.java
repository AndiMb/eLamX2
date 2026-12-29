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
package de.elamx.draping;

import static de.elamx.draping.Dimension.*;

import java.util.List;
import java.util.function.Function;

/** Körper, über die drapiert werden kann, mit ihren Abmessungen */
public enum Body {

    PLANE(v -> new HeightField.Plane(v[0], v[1]),
            new Parameter(LENGTH, 50, 1000, 300), new Parameter(WIDTH, 50, 1000, 300)),
    CYLINDER(v -> new Tube(v[0], v[1], v[1], v[2]),
            new Parameter(LENGTH, 50, 1000, 300), new Parameter(RADIUS, 30, 500, 100), new Parameter(SECTOR, 20, 300, 180)),
    CONE(v -> new Tube(v[0], v[1], v[2], v[3]),
            new Parameter(LENGTH, 50, 1000, 300), new Parameter(RADIUS_START, 10, 500, 50), new Parameter(RADIUS_END, 10, 500, 130),
            new Parameter(SECTOR, 20, 300, 180)),
    HEMISPHERE(v -> new Ellipsoid(v[0], v[0], v[0], 0.0),
            new Parameter(RADIUS, 30, 500, 100)),
    ELLIPSOID(v -> new Ellipsoid(v[0], v[1], v[2], 0.0),
            new Parameter(SEMI_AXIS_X, 30, 500, 160), new Parameter(SEMI_AXIS_Y, 30, 500, 100), new Parameter(SEMI_AXIS_Z, 10, 300, 70)),
    PARABOLOID(v -> new HeightField.Paraboloid(v[0], v[1]),
            new Parameter(RADIUS, 50, 500, 150), new Parameter(HEIGHT, 0, 300, 80)),
    SADDLE(v -> new HeightField.Saddle(v[0], v[1], v[2], v[3]),
            new Parameter(LENGTH, 50, 1000, 300), new Parameter(WIDTH, 50, 1000, 300),
            new Parameter(CURVATURE_RADIUS_X, 80, 2000, 250), new Parameter(CURVATURE_RADIUS_Y, 80, 2000, 250)),
    PIPE_BEND(v -> new Bend(v[0], v[1], v[2]),
            new Parameter(AXIS_RADIUS, 130, 600, 200), new Parameter(PIPE_RADIUS, 20, 100, 70), new Parameter(SECTOR, 20, 180, 90)),
    WAVE(v -> new HeightField.Wave(v[0], v[1], v[2], v[3], v[4]),
            new Parameter(LENGTH, 50, 1000, 300), new Parameter(WIDTH, 50, 1000, 300), new Parameter(AMPLITUDE, 0, 40, 12),
            new Parameter(WAVE_LENGTH_X, 80, 1000, 200), new Parameter(WAVE_LENGTH_Y, 80, 1000, 200)),
    DOME(v -> new HeightField.Dome(v[0], v[1], v[2], 0.0, 0.0, v[3]),
            new Parameter(RADIUS, 30, 300, 100), new Parameter(FILLET, 5, 100, 25), new Parameter(WALL_ANGLE, 10, 85, 70),
            new Parameter(FLANGE, 0, 200, 40)),
    DOUBLE_DOME(v -> new HeightField.Dome(v[0], v[1], v[2], v[3], v[4], v[5]),
            new Parameter(RADIUS, 30, 300, 80), new Parameter(FILLET, 5, 100, 25), new Parameter(WALL_ANGLE, 10, 85, 60),
            new Parameter(DISTANCE, 1, 500, 100), new Parameter(BLEND, 5, 100, 25),
            new Parameter(FLANGE, 0, 200, 40));

    /** Eine Abmessung mit ihren Grenzen und dem Anfangswert */
    public record Parameter(Dimension dimension, double minimum, double maximum, double initial) {
    }

    private final List<Parameter> parameters;
    private final Function<double[], Surface> factory;

    Body(Function<double[], Surface> factory, Parameter... parameters) {
        this.factory = factory;
        this.parameters = List.of(parameters);
    }

    public List<Parameter> getParameters() {
        return parameters;
    }

    public double[] getInitialValues() {
        return parameters.stream().mapToDouble(Parameter::initial).toArray();
    }

    /**
     * @param values Abmessungen in der Reihenfolge von {@link #getParameters}
     * @throws IllegalArgumentException wenn eine Abmessung außerhalb ihrer Grenzen liegt
     */
    public Surface create(double... values) {
        if (values.length != parameters.size()) {
            throw new IllegalArgumentException(this + ": " + values.length);
        }
        for (int i = 0; i < values.length; i++) {
            Parameter p = parameters.get(i);
            if (!(values[i] >= p.minimum && values[i] <= p.maximum)) {
                throw new IllegalArgumentException(this + " " + p.dimension + ": " + values[i]);
            }
        }
        return factory.apply(values.clone());
    }
}
