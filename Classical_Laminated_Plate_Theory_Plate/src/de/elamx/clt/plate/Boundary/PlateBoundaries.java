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
package de.elamx.clt.plate.Boundary;

import de.elamx.clt.plate.DeformationInput;
import de.elamx.clt.plate.Input;
import de.elamx.clt.plate.Mechanical.PointLoad;
import de.elamx.clt.plate.Mechanical.TransverseLoad;
import de.elamx.clt.plate.Stiffener.Properties.StiffenerProperties;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Ansatzfunktionen einer Platte in x- und y-Richtung.
 * <p>
 * Die Zusatzfunktionen der Legendre-Polynome hängen nur von Geometrie, Lagerung,
 * Steifen und Einzellasten ab. Vom Laminat dürfen sie nicht abhängen, sonst wäre
 * die Schranke der Optimierung nicht gültig, die zwei Laminate mit denselben
 * Funktionen vergleicht. Von der Anzahl der Terme dürfen sie nicht abhängen,
 * sonst könnte die Beullast mit mehr Termen steigen.
 */
public record PlateBoundaries(Boundary x, Boundary y) {

    private static final int CC = 1;
    private static final int CF = 2;
    private static final int FF = 3;
    private static final int SF = 5;

    /** Kleinster Abstand zweier Stellen mit Zusatzfunktionen, bezogen auf die Länge. */
    private static final double MIN_GAP = 0.01;

    /** So viele Polynome kommen bei einer quadratischen Platte vor den Randfunktionen. */
    private static final int EDGE_START = 12;

    /** Ansatz für m x n Terme statt der in der Eingabe genannten. */
    public static PlateBoundaries create(Input input, int m, int n) {
        double length = input.getLength();
        double width = input.getWidth();
        int bcx = input.getBcx();
        int bcy = input.getBcy();
        if (input.getAnsatz() == Ansatz.BEAM) {
            return new PlateBoundaries(createBeam(bcx, length, m), createBeam(bcy, width, n));
        }
        double[] x = getNodes(input, StiffenerProperties.Y_DIRECTION, length);
        double[] y = getNodes(input, StiffenerProperties.X_DIRECTION, width);
        boolean edges = hasSingularCorner(bcx, bcy);
        return new PlateBoundaries(new Boundary_Legendre(length, m, bcx, x, edges ? getEdgeStart(length / width) : Boundary_Legendre.NO_EDGES),
                new Boundary_Legendre(width, n, bcy, y, edges ? getEdgeStart(width / length) : Boundary_Legendre.NO_EDGES));
    }

    private static Boundary createBeam(int boundaryCondition, double length, int terms) {
        return switch (boundaryCondition) {
            case CC -> new Boundary_CC_200(length, terms);
            case CF -> new Boundary_CF_200(length, terms);
            case FF -> new Boundary_FF_200(length, terms);
            case 4 -> new Boundary_SC_200(length, terms);
            case SF -> new Boundary_SF_200(length, terms);
            default -> new Boundary_SS_200(length, terms);
        };
    }

    /**
     * Die Platte lässt sich als Ganzes ohne Verformung bewegen: alle Ränder
     * frei oder nur ein Rand gelenkig gelagert.
     */
    public static boolean isMovable(int bcx, int bcy) {
        return bcx == FF && (bcy == FF || bcy == SF) || bcx == SF && bcy == FF;
    }

    /**
     * In einer Ecke aus einem gelenkigen und einem gelenkigen oder freien Rand
     * werden die Momente mit D16 oder D26 unendlich. Dort konvergieren Polynome
     * nur langsam.
     */
    private static boolean hasSingularCorner(int bcx, int bcy) {
        boolean clamped = bcx == CC || bcy == CC;
        boolean free = (bcx == CF || bcx == FF) && (bcy == CF || bcy == FF);
        return !clamped && !free;
    }

    /** Quer zur kurzen Seite beult die Platte in vielen Halbwellen, dafür sind erst Polynome nötig. */
    private static int getEdgeStart(double ratio) {
        return (int) Math.min(EDGE_START + Math.ceil(2.0 * (Math.max(1.0, ratio) - 1.0)), Boundary_Legendre.NO_EDGES / 2);
    }

    /**
     * Stellen der Steifen quer zu dieser Richtung und danach der Einzelkräfte, an
     * denen Moment und Querkraft der Platte springen.
     */
    private static double[] getNodes(Input input, int stiffenerDirection, double size) {
        List<Double> positions = new ArrayList<>();
        // Von der Mitte nach außen, damit das Spiegelbild einer Platte denselben Ansatz bekommt
        Comparator<Double> fromTheMiddle = Comparator.comparingLong(p -> Math.round(1.0E9 * Math.abs(p - 0.5)));
        for (StiffenerProperties s : input.getStiffenerProperties()) {
            if ((s.getDirection() == StiffenerProperties.Y_DIRECTION) == (stiffenerDirection == StiffenerProperties.Y_DIRECTION)) {
                add(positions, s.getPosition() / size + 0.5);
            }
        }
        positions.sort(fromTheMiddle);
        int stiffeners = positions.size();
        if (input instanceof DeformationInput deformation) {
            for (TransverseLoad load : deformation.getLoads()) {
                if (load instanceof PointLoad point) {
                    add(positions, (stiffenerDirection == StiffenerProperties.Y_DIRECTION ? point.getX() : point.getY()) / size + 0.5);
                }
            }
        }
        positions.subList(stiffeners, positions.size()).sort(fromTheMiddle);
        return positions.stream().mapToDouble(d -> d).toArray();
    }

    private static void add(List<Double> positions, double position) {
        if (position > MIN_GAP && position < 1.0 - MIN_GAP && positions.stream().noneMatch(p -> Math.abs(p - position) < MIN_GAP)) {
            positions.add(position);
        }
    }
}
