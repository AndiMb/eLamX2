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
package de.elamx.clt.cutout;

import de.elamx.clt.CLT_Laminate;
import de.elamx.mathtools.Complex;

/**
 *
 * @author raedel
 */
public abstract class HoleQuantities {
    
    protected final CLT_Laminate lam;
    protected double[] load;
    
    protected Complex[] a = new Complex[4];
    protected Complex[] b = new Complex[4];
    
    protected Complex[] s;
    protected Complex[] p;
    protected Complex[] q;
    
    protected Complex[] c = new Complex[4];
    protected Complex[] d = new Complex[4];
    protected Complex[] e = new Complex[4];
    protected Complex[] f = new Complex[4];
    protected Complex[] g = new Complex[4];
    protected Complex[] h = new Complex[4];
    
    public HoleQuantities(CLT_Laminate lam, double[] load){
        this.lam  = lam;
        this.load = load;
    }
    
    public Complex[] geta(){return a;}
    public Complex[] getb(){return b;}
    
    public Complex[] gets(){return s;}
    public Complex[] getp(){return p;}
    public Complex[] getq(){return q;}
    
    public Complex[] getc(){return c;}
    public Complex[] getd(){return d;}
    public Complex[] gete(){return e;}
    public Complex[] getf(){return f;}
    public Complex[] getg(){return g;}
    public Complex[] geth(){return h;}
    
    protected abstract void calc();
    
    /**
     * Sprung der Durchbiegung w beim Umlauf um den Ausschnitt (bis auf einen 
     * konstanten Faktor), wenn die Ableitungen der Potentiale der zweiten Stufe
     * alpha/zeta + beta*Summe(m_k/zeta^k) sind.
     * 
     * Die Bedingungen für die Momente am freien Rand liefern integriert auf der
     * rechten Seite zusätzlich c*x und -c*y. Die reelle Konstante c ist so zu
     * bestimmen, dass dieser Sprung verschwindet (Lekhnitskii: Anisotropic 
     * Plates). [1] und [2] lassen sie weg.
     */
    static double getDeflectionJump(Complex[] alpha, Complex[] beta, Complex[] a, Complex[] b, double[] m){
        double m1 = m.length > 1 ? m[1] : 0.0;
        double sumsq = 0.0;
        for (int k = 1; k < m.length; k++){sumsq += k*m[k]*m[k];}
        
        //Residuum von alpha/zeta + ... mal Ableitung der Abbildung nach zeta
        Complex sum = new Complex();
        for (int j = 0; j < alpha.length; j++){
            sum = Complex.addmultiple(sum, 
                    alpha[j].multiply(b[j].add(a[j].multiply(m1))),
                    beta[j].multiply(b[j].multiply(m1).add(a[j].multiply(sumsq))));
        }
        return sum.getIm();
    }
    
    /**
     * Zieht eine doppelte Wurzel (z.B. bei isotropem Verhalten) auseinander, 
     * da die Gleichungssysteme sonst singulär sind. Der Mittelwert der Wurzeln
     * bleibt gleich, der Fehler im Ergebnis ist daher von der Ordnung &delta;².
     */
    protected static void separateDoubleRoot(Complex[] roots){
        double delta = 1.0E-4*roots[0].getBetrag();
        if (roots[0].subtract(roots[1]).getBetrag() < 2.0*delta){
            Complex mean = roots[0].add(roots[1]).multiply(0.5);
            roots[0] = mean.add(new Complex(0.0,  delta));
            roots[1] = mean.add(new Complex(0.0, -delta));
        }
    }
    
    protected void calcab(int maxidx){
        //[1](7) bzw. [2](26)
        for (int i = 0; i < maxidx; i++){      
            a[i] = new Complex(1 - s[i].getIm(),  s[i].getRe());
            b[i] = new Complex(1 + s[i].getIm(), -s[i].getRe());
        }
    }
    
}
