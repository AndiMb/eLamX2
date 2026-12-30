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
package de.elamx.clt.pressurevessel.optimization;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.pressurevessel.PressureVesselInput;
import de.elamx.clt.pressurevessel.Tube;
import de.elamx.clt.pressurevessel.TubeInput;
import de.elamx.clt.pressurevessel.TubeQuantity;
import de.elamx.core.GlobalProperties;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.optimization.MinimalReserveFactorCalculator;
import org.openide.util.NbBundle;

/**
 * Nebenbedingung für ein Rohr mit allen Lasten: Festigkeit und Beulen. Eine eigene Klasse neben der für Drucktanks, damit ältere
 * Versionen die Optimierung mit einer Meldung übergehen, statt sie ohne die weiteren Lasten zu laden.
 */
public final class TubeReserveFactorImplementation implements MinimalReserveFactorCalculator {

    private static final double DEFAULT_LENGTH = 1000.0;

    private final PressureVesselInput input;

    public TubeReserveFactorImplementation() {
        this(new PressureVesselInput());
        input.getTube().set(TubeQuantity.LENGTH, DEFAULT_LENGTH);
    }

    public TubeReserveFactorImplementation(PressureVesselInput input) {
        this.input = input;
    }

    public PressureVesselInput getInput() {
        return input;
    }

    @Override
    public double getMinimalReserveFactor(Laminat laminat) {
        if (!input.getTube().isGiven(TubeQuantity.LENGTH)) {
            // Sonst gälte nur die Festigkeit
            throw new ArithmeticException(text("noLength"));
        }
        CLT_Laminate laminate = laminat.getLookup().lookup(CLT_Laminate.class);
        // Mehrere Threads rechnen mit derselben Nebenbedingung
        return Tube.calc(laminate == null ? new CLT_Laminate(laminat) : laminate, input.copy()).reserveFactor();
    }

    @Override
    public boolean isSymmetricLaminateNeeded() {
        return false;
    }

    @Override
    public MinimalReserveFactorCalculator getCopy() {
        return new TubeReserveFactorImplementation(input.copy());
    }

    @Override
    public String getHtmlString() {
        TubeInput tube = input.getTube();
        return text("html", format(GlobalProperties.FORMAT_THICKNESS, input.getRadius()), MinimalReserveFactorImplementation.getRadiusTypeName(input.getRadiusType()),
                format(TubeQuantity.LENGTH, tube), format(TubeQuantity.AXIAL_FORCE, tube), format(TubeQuantity.BENDING_MOMENT, tube), format(TubeQuantity.TORQUE, tube),
                format(GlobalProperties.FORMAT_DOUBLE, input.getPressure()), text(tube.isEndCaps() ? "endCaps" : "noEndCaps"));
    }

    private static String format(TubeQuantity quantity, TubeInput tube) {
        return tube.isGiven(quantity) ? format(quantity.getFormat(), tube.get(quantity)) : "–";
    }

    private static String format(String format, double value) {
        return GlobalProperties.getDefault().getFormat(format).format(value);
    }

    private static String text(String key, Object... arguments) {
        return NbBundle.getMessage(TubeReserveFactorImplementation.class, "TubeReserveFactorImplementation." + key, arguments);
    }
}
