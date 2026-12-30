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
package de.elamx.joints;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_Layer;
import de.elamx.core.RawQuantity;
import de.elamx.core.RawResult;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.IntStream;
import org.openide.util.NbBundle;

/**
 * Reihe hintereinander liegender Bolzen: Lastverteilung aus einer Kette von Federn, Nachweise für das Laminat und den Bolzen.
 * Kerbspannungen nach L. J. Hart-Smith: Bolted Joints in Graphite-Epoxy Composites, NASA CR-144899 (1976), Gl. (1), (2), (8),
 * (26) und (29); Nachgiebigkeit der Bolzen nach H. Huth, ASTM STP 927 (1986).
 */
public final class BoltedJoint {

    private BoltedJoint() {
    }

    private static String text(String key, Object... parameters) {
        return NbBundle.getMessage(BoltedJoint.class, "BoltedJoint." + key, parameters);
    }

    /** @return Meldung, warum nicht gerechnet werden kann, oder {@code null} */
    public static String getInputError(BoltedJointInput input) {
        double load = input.get(BoltQuantity.LOAD);
        double d = input.get(BoltQuantity.DIAMETER);
        if (Double.isNaN(load) || load == 0.0) {
            return text("error.load");
        }
        if (input.get(BoltQuantity.PITCH_WIDTH) <= d) {
            return text("error.width");
        }
        if (input.get(BoltQuantity.EDGE_DISTANCE) < d) {
            return text("error.edge");
        }
        if (input.getBolts() > 1 && input.get(BoltQuantity.PITCH_LENGTH) < 2.0 * d) {
            return text("error.pitch");
        }
        if (getTheta(input.get(BoltQuantity.EDGE_DISTANCE) / input.get(BoltQuantity.PITCH_WIDTH)) < 0.0) {
            return text("error.theta");
        }
        return null;
    }

    /** Einfluss des Randabstands auf die Kerbspannung am belasteten Loch, Gl. (2) */
    static double getTheta(double edgeByWidth) {
        return edgeByWidth >= 1.0 ? 1.0 : 1.5 - 0.5 / edgeByWidth;
    }

    /** Elastischer Kerbfaktor am belasteten Loch, bezogen auf den Nettoquerschnitt, Gl. (1) */
    static double getLoadedHoleFactor(double widthByDiameter, double edgeByWidth) {
        double w = widthByDiameter;
        return 2.0 + (w - 1.0) - 1.5 * (w - 1.0) / (w + 1.0) * getTheta(edgeByWidth);
    }

    /** Elastischer Kerbfaktor am unbelasteten Loch, bezogen auf den Nettoquerschnitt, Gl. (8) */
    static double getOpenHoleFactor(double widthByDiameter) {
        return 2.0 + Math.pow(1.0 - 1.0 / widthByDiameter, 3);
    }

    /**
     * Nachgiebigkeit eines Bolzens nach Huth in mm/N.
     *
     * @param n 1 einschnittig, 2 zweischnittig; dann ist t1 das mittlere Teil
     */
    static double getFlexibility(BoltedJointInput.Fastener fastener, int n, double d, double boltE, double t1, double e1, double t2, double e2) {
        return Math.pow((t1 + t2) / (2.0 * d), fastener.getA()) * fastener.getB() / n
                * (1.0 / (t1 * e1) + 1.0 / (n * t2 * e2) + 1.0 / (2.0 * t1 * boltE) + 1.0 / (2.0 * n * t2 * boltE));
    }

    /**
     * Verteilung der Last auf die Bolzen.
     *
     * @param k1 Steifigkeit des belasteten Teils zwischen zwei Bolzen
     * @param k2 Steifigkeit des anderen Teils zwischen zwei Bolzen
     * @param bolt Steifigkeit eines Bolzens
     */
    static double[] distribute(int bolts, double k1, double k2, double bolt, double load) {
        /* Im Abschnitt hinter Bolzen i trägt das belastete Teil P - S und das andere S mit S = F0 + ... + Fi. Die Verschiebungen passen
           zusammen, wenn (F[i+1] - F[i])/bolt = S/k2 - (P - S)/k1 ist. Unbekannte sind die Summen S; das Gleichungssystem ist
           dreibandig und diagonaldominant. Bezogen auf 1/bolt, damit auch sehr steife Bolzen rechenbar sind. */
        int n = bolts - 1;
        double[] sums = new double[bolts + 1];
        sums[bolts] = load;
        double coupling = bolt / k1 + bolt / k2;
        double[] factor = new double[n + 1];
        double[] rhs = new double[n + 1];
        for (int i = 1; i <= n; i++) {
            double diagonal = 2.0 + coupling - factor[i - 1];
            factor[i] = 1.0 / diagonal;
            rhs[i] = (bolt / k1 * load + rhs[i - 1] + (i == n ? load : 0.0)) / diagonal;
        }
        for (int i = n; i >= 1; i--) {
            sums[i] = rhs[i] + (i == n ? 0.0 : factor[i] * sums[i + 1]);
        }
        double[] loads = new double[bolts];
        for (int i = 0; i < bolts; i++) {
            loads[i] = sums[i + 1] - sums[i];
        }
        return loads;
    }

    /**
     * @param laminate dieses Laminat; für x gilt die Lastrichtung
     * @param partner zweites Laminat, bei {@link BoltedJointInput#isPartnerPlate()} ohne Bedeutung
     * @throws ArithmeticException mit Meldung, wenn nicht gerechnet werden kann
     */
    public static BoltedJointResult calc(CLT_Laminate laminate, CLT_Laminate partner, BoltedJointInput input) {
        String error = getInputError(input);
        if (error != null) {
            throw new ArithmeticException(error);
        }
        int bolts = input.getBolts();
        int n = input.getShearPlanes();
        double load = input.get(BoltQuantity.LOAD);
        double d = input.get(BoltQuantity.DIAMETER);
        double w = input.get(BoltQuantity.PITCH_WIDTH);
        double e = input.get(BoltQuantity.EDGE_DISTANCE);
        double s = input.get(BoltQuantity.PITCH_LENGTH);
        double boltE = input.get(BoltQuantity.BOLT_E);
        double c = input.get(BoltQuantity.RELIEF_C);
        double t1 = laminate.getTges();
        double e1 = laminate.getExSimple();
        double t2 = input.isPartnerPlate() ? input.get(BoltQuantity.PARTNER_T) : partner.getTges();
        double e2 = input.isPartnerPlate() ? input.get(BoltQuantity.PARTNER_E) : partner.getExSimple();

        double flexibility = getFlexibility(input.getFastener(), n, d, boltE, t1, e1, t2, e2);
        double k1 = e1 * t1 * w / s;
        double k2 = n * e2 * t2 * w / s;
        double[] loads = distribute(bolts, k1, k2, 1.0 / flexibility, load);
        double[] bypass = new double[bolts];
        double rest = load;
        for (int i = 0; i < bolts; i++) {
            rest -= loads[i];
            bypass[i] = i == bolts - 1 ? 0.0 : rest;
        }
        for (double value : loads) {
            if (!Double.isFinite(value)) {
                throw new ArithmeticException(text("error.stiffness"));
            }
        }

        boolean tension = load > 0.0;
        double kteLoaded = getLoadedHoleFactor(w / d, e / w);
        double kteOpen = getOpenHoleFactor(w / d);
        double ktcLoaded = 1.0 + c * (kteLoaded - 1.0);
        double ktcOpen = 1.0 + c * (kteOpen - 1.0);
        Map<BoltCheck, double[]> stresses = new EnumMap<>(BoltCheck.class);
        Map<BoltCheck, double[]> reserveFactors = new EnumMap<>(BoltCheck.class);
        List<String> missing = new ArrayList<>();
        BoltCheck criticalCheck = null;
        int criticalBolt = 0;
        double min = Double.POSITIVE_INFINITY;
        for (BoltCheck check : BoltCheck.values()) {
            if (!tension && !check.isForCompression()) {
                continue;
            }
            double[] stress = new double[bolts];
            for (int i = 0; i < bolts; i++) {
                double p = Math.abs(loads[i]);
                stress[i] = switch (check) {
                    case NET_TENSION -> (ktcLoaded * p + ktcOpen * Math.abs(bypass[i])) / (t1 * (w - d));
                    case BEARING -> p / (d * t1);
                    case SHEAROUT -> p / (2.0 * e * t1);
                    case BOLT_SHEAR -> p / (n * Math.PI * d * d / 4.0);
                };
            }
            stresses.put(check, stress);
            if (!input.isGiven(check.getAllowable())) {
                missing.add(text("allowable." + check.name()));
                continue;
            }
            double[] reserve = new double[bolts];
            for (int i = 0; i < bolts; i++) {
                reserve[i] = input.get(check.getAllowable()) / stress[i];
                if (reserve[i] < min) {
                    min = reserve[i];
                    criticalCheck = check;
                    criticalBolt = i;
                }
            }
            reserveFactors.put(check, reserve);
        }

        List<String> notes = new ArrayList<>();
        if (!missing.isEmpty()) {
            notes.add(text("missing", String.join(", ", missing)));
        }
        if (!tension) {
            notes.add(text("compression"));
        }
        addWarnings(notes, laminate, input, t1);
        // Steht in jeder Ausgabe: Der kleinste Reservefaktor ist nicht der der ganzen Verbindung
        notes.add(text(input.isPartnerPlate() ? "scope.plate" : input.getShearPlanes() == 1 ? "scope.single" : "scope.double"));

        List<RawQuantity> raw = new ArrayList<>(input.toRaw("bolt"));
        if (!input.isPartnerPlate()) {
            // E und t der Platte gehen nicht ein
            raw.removeIf(quantity -> quantity.id().equals("bolt.input.partner_e") || quantity.id().equals("bolt.input.partner_t"));
        }
        raw.add(RawQuantity.of("bolt.input.shear_planes", "", n));
        raw.add(RawQuantity.of("bolt.huth", "", List.of("a", "b"), input.getFastener().getA(), input.getFastener().getB()));
        raw.add(RawQuantity.of("bolt.ex", "MPa", List.of("1", "2"), e1, e2));
        raw.add(RawQuantity.of("bolt.thickness", "mm", List.of("1", "2"), t1, t2));
        raw.add(RawQuantity.of("bolt.flexibility", "mm/N", flexibility));
        raw.add(RawQuantity.of("bolt.plate_stiffness", "N/mm", List.of("1", "2"), k1, k2));
        List<String> rows = IntStream.rangeClosed(1, bolts).mapToObj(Integer::toString).toList();
        raw.add(RawQuantity.of("bolt.load", "N", rows, loads));
        raw.add(RawQuantity.of("bolt.bypass", "N", rows, bypass));
        raw.add(RawQuantity.of("bolt.kte_loaded", "", kteLoaded));
        raw.add(RawQuantity.of("bolt.kte_open", "", kteOpen));
        raw.add(RawQuantity.of("bolt.ktc", "", List.of("loaded", "open"), ktcLoaded, ktcOpen));
        String[] names = {"bolt.stress_net", "bolt.stress_bearing", "bolt.stress_shearout", "bolt.stress_shear"};
        stresses.forEach((check, values) -> raw.add(RawQuantity.of(names[check.ordinal()], "MPa", rows, values)));
        if (!reserveFactors.isEmpty()) {
            double[][] matrix = new double[bolts][reserveFactors.size()];
            List<String> columns = new ArrayList<>();
            reserveFactors.forEach((check, values) -> {
                for (int i = 0; i < bolts; i++) {
                    matrix[i][columns.size()] = values[i];
                }
                columns.add(check.name().toLowerCase(Locale.ROOT));
            });
            raw.add(new RawQuantity("bolt.rf", "", rows, columns, matrix));
        }
        return new BoltedJointResult(loads, bypass, stresses, reserveFactors, criticalCheck, criticalBolt, new RawResult(raw, notes));
    }

    private static void addWarnings(List<String> notes, CLT_Laminate laminate, BoltedJointInput input, double t) {
        double d = input.get(BoltQuantity.DIAMETER);
        if (input.get(BoltQuantity.EDGE_DISTANCE) < 3.0 * d) {
            notes.add(text("warning.edge"));
        }
        if (input.get(BoltQuantity.PITCH_WIDTH) < 4.0 * d) {
            notes.add(text("warning.width"));
        }
        if (d < t || d > 3.0 * t) {
            notes.add(text("warning.thickness"));
        }
        double diagonal = 0.0;
        for (CLT_Layer layer : laminate.getCLTLayers()) {
            // Lagenwinkel wiederholen sich nach 180 Grad
            double angle = Math.abs(Math.IEEEremainder(layer.getLayer().getAngle(), 180.0));
            if (Math.abs(angle - 45.0) < 0.5 || Math.abs(angle - 135.0) < 0.5) {
                diagonal += layer.getLayer().getThickness();
            }
        }
        if (diagonal < 0.4 * t * (1.0 - 1.0E-9)) {
            notes.add(text("warning.diagonal"));
        }
        if (!laminate.isSymmetric()) {
            notes.add(text("warning.unsymmetric"));
        }
    }
}
