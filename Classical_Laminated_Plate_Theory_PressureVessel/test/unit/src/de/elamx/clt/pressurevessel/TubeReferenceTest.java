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
package de.elamx.clt.pressurevessel;

import static org.junit.Assert.assertEquals;

import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.pressurevessel.TubeBuckling.Load;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Laminat;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.Test;

/**
 * Beullasten gegen einen zweiten Rechenweg: halbanalytische Ringelemente aus {@code test/ringelements/ring_elements.py}, die weder
 * die Schalentheorie noch die ABD-Matrix des Programms verwenden. 20 Rohre sind zufällig (r/t von 25 bis 172), dazu kommen 8 lange
 * mit kleinen Beulen und 2 isotrope Grenzfälle.
 * <p>
 * Der Unterschied kommt von der Wanddicke: Das Programm vernachlässigt z/r, bei r/t = 26 macht das 1 % aus, bei r/t &gt; 80 bis
 * 0,3 %. Rechnen die Ringelemente mit der Theorie des Programms, bleiben bei den 20 zufälligen Rohren höchstens 0,1 %.
 */
public class TubeReferenceTest {

    @Test
    public void ringElements() throws Exception {
        List<String> lines;
        try (InputStream in = TubeReferenceTest.class.getResourceAsStream("tubes.csv")) {
            lines = new String(in.readAllBytes(), StandardCharsets.UTF_8).lines().filter(line -> !line.startsWith("#")).toList();
        }
        assertEquals(30, lines.size());
        for (String line : lines) {
            String[] c = line.split(";");
            DefaultMaterial material = new DefaultMaterial("m", "m", number(c[2]), number(c[3]), number(c[4]), number(c[5]), 0.0, false);
            Laminat laminat = new Laminat("l", "l", false);
            for (String angle : c[7].split(" ")) {
                laminat.addLayer(new DataLayer("", "", material, number(angle), number(c[6])));
            }
            TubeBuckling buckling = new TubeBuckling(Tube.getCentered(new CLT_Laminate(laminat)), number(c[8]), number(c[9]));
            TubeBuckling.Mode mode = buckling.critical(Load.valueOf(c[1]));
            double reference = number(c[10]);
            assertEquals(line, reference, mode.load(), 0.012 * reference);
            assertEquals(line, Integer.parseInt(c[11]), mode.circumferential());
        }
    }

    private static double number(String text) {
        return Double.parseDouble(text);
    }
}
