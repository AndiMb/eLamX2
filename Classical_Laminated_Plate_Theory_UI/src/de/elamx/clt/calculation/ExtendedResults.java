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

import de.elamx.clt.CLT_Calculator;
import de.elamx.clt.CLT_Input;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.CLT_LayerResult;
import de.elamx.clt.InterlaminarShear;
import de.elamx.clt.StrengthCheck;
import de.elamx.core.RawResult;
import de.elamx.laminate.Laminat;
import java.util.ArrayList;
import java.util.List;

/**
 * Ergebnisse zu Eingaben, die es in älteren Projekten nicht gibt: zweites Kriterium, Lastniveau und Querkräfte. Ohne sie bleiben
 * Ausgabe und Export wie früher.
 */
public final class ExtendedResults {

    /** @param title englische Überschrift der Textausgabe */
    public record Section(String title, RawResult result) {
    }

    private ExtendedResults() {
    }

    /**
     * Rechnet mit einer Kopie der Eingabe.
     *
     * @param withStrength ob der Festigkeitsnachweis auch ohne zweites Kriterium und Lastniveau verlangt ist
     * @throws ArithmeticException mit Meldung, wenn nicht gerechnet werden kann
     */
    public static List<Section> of(CalculationModuleData data, boolean withStrength) {
        CLT_Input input = data.getDataHolder();
        CLT_Laminate laminate = getLaminate(data.getLaminat());
        List<Section> sections = new ArrayList<>();
        if (laminate.getCLTLayers().length == 0) {
            return sections;
        }
        if (withStrength || data.getLaminat().getLayers().stream().anyMatch(layer -> layer.hasExtendedCheck())) {
            sections.add(new Section("STRENGTH", getStrength(laminate, input).toRaw(input.isKeepHygrothermalConstant())));
        }
        if (input.hasTransverseForces()) {
            sections.add(new Section("INTERLAMINAR SHEAR", InterlaminarShear.calc(laminate, input.getQ_x(), input.getQ_y()).raw()));
        }
        return sections;
    }

    static CLT_Laminate getLaminate(Laminat laminate) {
        CLT_Laminate existing = laminate.getLookup().lookup(CLT_Laminate.class);
        return existing != null ? existing : new CLT_Laminate(laminate);
    }

    /** Festigkeitsnachweis mit Schichtmitte. Die Eingabe bleibt unverändert. */
    static StrengthCheck getStrength(CLT_Laminate laminate, CLT_Input input) {
        CLT_Input copy = input.copy();
        CLT_Calculator.determineValues(laminate, copy.getLoad(), copy.getStrains(), copy.isUseStrains());
        CLT_LayerResult[] results = CLT_Calculator.getLayerResults(laminate, copy.getLoad(), copy.getStrains(), copy.isUseStrains(),
                copy.isKeepHygrothermalConstant(), true);
        return StrengthCheck.of(results);
    }

    /** Kleinster Reservefaktor einer Berechnung, zum Vergleich aller Lastfälle */
    public record LoadCase(CalculationModuleData data, StrengthCheck.Critical critical, InterlaminarShear.Result shear, String error) {

        /** @return kleinster Reservefaktor aus beiden Nachweisen, NaN, wenn einer fehlt */
        public double getMinimalReserveFactor() {
            double strength = critical == null ? Double.NaN : critical.getValue();
            return shear == null ? strength : Math.min(strength, shear.getMinimalReserveFactor());
        }
    }

    /** @return alle Berechnungen des Laminats in der Reihenfolge des Projektbaums */
    public static List<LoadCase> getLoadCases(Laminat laminate) {
        CLT_Laminate cltLaminate = getLaminate(laminate);
        List<LoadCase> cases = new ArrayList<>();
        for (CalculationModuleData data : laminate.getLookup().lookupAll(CalculationModuleData.class)) {
            CLT_Input input = data.getDataHolder();
            try {
                StrengthCheck.Critical critical = getStrength(cltLaminate, input).critical();
                cases.add(new LoadCase(data, critical, input.hasTransverseForces() ? InterlaminarShear.calc(cltLaminate, input.getQ_x(), input.getQ_y()) : null, null));
            } catch (ArithmeticException ex) {
                cases.add(new LoadCase(data, null, null, ex.getLocalizedMessage()));
            }
        }
        return cases;
    }
}
