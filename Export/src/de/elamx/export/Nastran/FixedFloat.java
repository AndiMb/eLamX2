/*
 *  This program developed in Java is based on the netbeans platform and is used
 *  to design and to analyse composite structures by means of analytical and 
 *  numerical methods.
 * 
 *  Further information can be found here:
 *  http://www.elamx.de
 *    
 *  Copyright (C) 2021 Technische Universität Dresden - Andreas Hauffe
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
package de.elamx.export.Nastran;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

/**
 *
 * @author Andreas Hauffe
 */
public class FixedFloat {

    public static String getString(double value, int digits){
        String s = "" + value;

        if (s.length() <= digits){
            if (s.length() < digits){
                String s2 = "";
                for (int ii = 0; ii < digits - s.length(); ii++){
                    s2 += " ";
                }
                s = s2+s;
            }
            return s;
        }

        if (value >= 0.0){
            if (value >= 1.0){
                double maxFloatVal = 0.0;

                double tFac = 1.0;
                for (int ii = 0; ii < digits-1; ii++){
                    maxFloatVal += 9.0*tFac;
                    tFac *= 10.0;
                }
                if (value <= maxFloatVal && s.indexOf('E') < 0){
                    int decimals = digits - s.indexOf('.') - 1;
                    s = new BigDecimal(s).setScale(decimals, RoundingMode.HALF_UP).toPlainString() + (decimals == 0 ? "." : "");
                    // Aus 9.99… wird 10.0…, die letzte Null passt nicht mehr ins Feld
                    return s.substring(0, digits);
                }else{
                    return getExponential(value, digits);
                }
            }else{
                s = String.format(Locale.ENGLISH,"%" + (digits+1) + "." + (digits-1) + "f", value);
                if (s.charAt(0) != '0') { // auf 1.0 gerundet
                    return s.substring(0, digits);
                }
                s = s.substring(1);
                int zeros = 0;
                for (int ii = 2; ii < s.length(); ii++){
                    if (s.charAt(ii) == '0'){
                        zeros++;
                    }else{
                        break;
                    }
                }
                if (digits - zeros - 1 < digits + 1 - 5 || digits <= 8 && zeros > 1){
                    return getExponential(value, digits);
                }
                return s;
            }
        }else{
            s = "-" + getString(-value, digits-1).trim();
            return " ".repeat(digits - s.length()) + s;
        }

        /*s = "";
        for (int ii = 0; ii < digits; ii++){
            s += "*";
        }
        return s;*/
    }

    /**
     * Schreibweise mit Exponent. In kurzen Feldern blieben neben "E-06" nur ein
     * bis zwei Nachkommastellen, dort entfallen führende Nullen und, wenn auch
     * das nicht reicht, das E. Nastran liest 1.25-6 als 1.25E-6.
     */
    private static String getExponential(double value, int digits) {
        if (digits > 12) {
            String s = String.format(Locale.ENGLISH, "%" + digits + "." + (digits - 6) + "E", value);
            if (s.length() == digits) {
                return s;
            }
        }
        String shortest = Double.toString(value);
        int e = shortest.indexOf('E');
        if (e >= 0 && shortest.length() <= digits) {
            return " ".repeat(digits - shortest.length()) + shortest;
        }
        for (int decimals = digits; decimals >= 0; decimals--) {
            String s = String.format(Locale.ENGLISH, "%." + decimals + "E", value);
            int split = s.indexOf('E');
            int exponent = Integer.parseInt(s.substring(split + 1));
            s = s.substring(0, split) + (decimals == 0 ? "." : "") + (exponent < 0 ? "" : "+") + exponent;
            if (s.length() <= digits) {
                return " ".repeat(digits - s.length()) + s;
            }
        }
        throw new ArithmeticException("Nastran: " + value);
    }
}
