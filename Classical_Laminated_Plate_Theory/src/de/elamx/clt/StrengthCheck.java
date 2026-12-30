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
package de.elamx.clt;

import de.elamx.core.RawQuantity;
import de.elamx.core.RawResult;
import de.elamx.laminate.failure.ReserveFactor;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import org.openide.util.NbBundle;

/**
 * Festigkeitsnachweis aller Lagen in der Ebene mit der maßgebenden Stelle.
 *
 * @param results Lagenergebnisse in der Reihenfolge des Laminats
 * @param critical Stelle mit dem kleinsten Reservefaktor, {@code null} ohne Lagen. Lässt sich ein Reservefaktor nicht bestimmen, ist
 * diese Stelle maßgebend.
 */
public record StrengthCheck(List<CLT_LayerResult> results, Critical critical) {

    /** Stelle in der Lage */
    public enum Position {
        TOP, MIDDLE, BOTTOM;

        /** @return Reservefaktor an dieser Stelle, {@code null}, wenn sie nicht ausgewertet ist */
        public ReserveFactor getReserveFactor(CLT_LayerResult result) {
            return switch (this) {
                case TOP -> result.getRr_upper();
                case MIDDLE -> result.getRr_middle();
                case BOTTOM -> result.getRr_lower();
            };
        }

        @Override
        public String toString() {
            return NbBundle.getMessage(StrengthCheck.class, "StrengthCheck." + name());
        }
    }

    /** Lage, Stelle und Reservefaktor */
    public record Critical(CLT_LayerResult result, Position position, ReserveFactor reserveFactor) {

        public double getValue() {
            return reserveFactor.getMinimalReserveFactor();
        }
    }

    public static StrengthCheck of(CLT_LayerResult[] results) {
        Critical critical = null;
        for (CLT_LayerResult result : results) {
            for (Position position : Position.values()) {
                ReserveFactor factor = position.getReserveFactor(result);
                // Verneint, damit ein nicht bestimmbarer Reservefaktor nicht untergeht
                if (factor != null && (critical == null || !Double.isNaN(critical.getValue()) && !(factor.getMinimalReserveFactor() >= critical.getValue()))) {
                    critical = new Critical(result, position, factor);
                }
            }
        }
        return new StrengthCheck(List.of(results), critical);
    }

    /**
     * @param keepHygrothermalConstant ob die Reservefaktoren nur für die mechanische Last gelten
     * @return Hinweise zum Ergebnis
     */
    public List<String> getNotes(boolean keepHygrothermalConstant) {
        return keepHygrothermalConstant && critical != null && critical.getValue() == 0.0 ? List.of(NbBundle.getMessage(StrengthCheck.class, "StrengthCheck.residual")) : List.of();
    }

    /** Je Lage und Stelle das maßgebende Kriterium (1 oder 2), sein Lastniveau und der Reservefaktor. */
    public RawResult toRaw(boolean keepHygrothermalConstant) {
        List<String> rows = results.stream().map(result -> Integer.toString(result.getLayer().getNumber())).toList();
        List<RawQuantity> raw = new ArrayList<>();
        raw.add(toMatrix("strength.criterion", rows, ReserveFactor::getCriterionNumber));
        raw.add(toMatrix("strength.level", rows, ReserveFactor::getLevel));
        String[] ids = {"strength.rf_top", "strength.rf_mid", "strength.rf_bottom"};
        for (Position position : Position.values()) {
            raw.add(RawQuantity.of(ids[position.ordinal()], "", rows, results.stream().mapToDouble(result -> {
                ReserveFactor factor = position.getReserveFactor(result);
                return factor == null ? Double.NaN : factor.getMinimalReserveFactor();
            }).toArray()));
        }
        raw.add(RawQuantity.of("strength.rf_min", "", critical.getValue()));
        return new RawResult(raw, getNotes(keepHygrothermalConstant));
    }

    private RawQuantity toMatrix(String id, List<String> rows, ToDoubleFunction<ReserveFactor> value) {
        double[][] matrix = results.stream().map(result -> {
            double[] row = new double[Position.values().length];
            for (Position position : Position.values()) {
                ReserveFactor factor = position.getReserveFactor(result);
                row[position.ordinal()] = factor == null ? Double.NaN : value.applyAsDouble(factor);
            }
            return row;
        }).toArray(double[][]::new);
        return new RawQuantity(id, "", rows, List.of("top", "middle", "bottom"), matrix);
    }
}
