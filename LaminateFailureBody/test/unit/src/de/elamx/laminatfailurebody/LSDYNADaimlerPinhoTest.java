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
package de.elamx.laminatfailurebody;

import de.elamx.laminate.Material;
import de.elamx.laminate.failure.ReserveFactor;
import static org.junit.Assert.assertEquals;
import org.junit.Test;

public class LSDYNADaimlerPinhoTest {

    private static final String NAME = "LSDYNADaimlerPinho";
    private final Material m = Criteria.cfrp();

    /**
     * Prüft Faserdruck mit einer unabhängigen Rechnung: Der Spannungstensor wird
     * in das Knickband und danach in jede Bruchebene gedreht.
     */
    @Test
    public void kinkBandFailsAtTheReserveFactor() {
        for (double[] s : new double[][]{{-1250.0, 0.0, 0.0}, {-600.0, -100.0, 0.0}, {-900.0, 20.0, 30.0}, {-900.0, 20.0, -30.0}, {-1000.0, -60.0, 40.0}}) {
            ReserveFactor rf = Criteria.evaluate(NAME, m, s);
            double k = rf.getMinimalReserveFactor();
            double kink = kinkBandFailureIndex(k * s[0], k * s[1], k * s[2]);
            if (rf.getFailureType() == ReserveFactor.FIBER_FAILURE) {
                assertEquals(1.0, kink, 1e-9);
            } else {
                assertEquals(true, kink < 1.0);
            }
        }
        assertEquals(ReserveFactor.FIBER_FAILURE, Criteria.evaluate(NAME, m, -900.0, 20.0, 30.0).getFailureType());
        assertEquals(ReserveFactor.FIBER_FAILURE, Criteria.evaluate(NAME, m, -1250.0, 0.0, 0.0).getFailureType());
    }

    private double kinkBandFailureIndex(double s1, double s2, double t) {
        double sl = m.getRShear();
        double xc = m.getRParCom();
        double a0 = Math.toRadians(53.0);
        double st = m.getRNorCom() * Math.cos(a0) * (Math.sin(a0) + Math.cos(a0) / Math.tan(2.0 * a0));
        double etaT = -1.0 / Math.tan(2.0 * a0);
        double etaL = sl * etaT / st;
        double q = sl / xc + etaL;
        double thetaC = Math.atan((1.0 - Math.sqrt(1.0 - 4.0 * q * sl / xc)) / (2.0 * q));
        double theta0 = thetaC * (1.0 - xc / m.getG());
        double theta = (theta0 * m.getG() + Math.abs(t)) / (m.getG() + s1 - s2);
        theta = t < 0.0 ? -theta : theta;

        double c = Math.cos(theta);
        double s = Math.sin(theta);
        double s22 = s * s * s1 + c * c * s2 - 2.0 * s * c * t;
        double t12 = -s * c * s1 + s * c * s2 + (c * c - s * s) * t;

        double max = 0.0;
        for (int alpha = 0; alpha < 180; alpha++) {
            double ca = Math.cos(Math.toRadians(alpha));
            double sa = Math.sin(Math.toRadians(alpha));
            double sn = s22 * ca * ca;
            double tT = -s22 * sa * ca;
            double tL = t12 * ca;
            double index = sn > 0.0
                    ? Math.pow(sn / m.getRNorTen(), 2) + Math.pow(tT / st, 2) + Math.pow(tL / sl, 2)
                    : Math.pow(tT / (st - etaT * sn), 2) + Math.pow(tL / (sl - etaL * sn), 2);
            max = Math.max(max, index);
        }
        return max;
    }
}
