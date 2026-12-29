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
package de.elamx.clt.plate.Boundary;

/**
 * Diese Klasse berechnet oder enthält die notwendigen Ableitungen und
 * Integrale des Verschiebungsansatzes für den Ritzansatz.
 * Alle Rückgabewerte basieren auf den Vibrationseigenformen eines Bernoullibalkens
 * mit einer zusätzlichen Konstante c5, um die Starrkörperverschiebungen
 * beschreiben zu können. Abhängig von den Randbedingungen werden die fünf
 * constanten belegt. Derzeit sind die ersten 20 Nullstellen der charakterisischen
 * Gleichung und die entsprechende Anzahl aller Integrale bestimmbar. Die Konstanten
 * und Integrale selbst müssen mit einem extra Tool mit höherer Rechengenauigkeit
 * (mind. 100 signifikante Stellen) bestimmt werden. Dies ist mit 16 signifikanten
 * Stellen nicht möglich.
 *
 * @author Martin Rädel
 * @author Oliver Hennig
 * @author Andreas Hauffe
 */
public abstract class Boundary {

    protected double a_ = 0.0; // Länge in die entsprechende Richtung

    // Konstanten des Verschiebungsansatzes
    protected double[] c1_, c2_, c3_, c4_, c5_;

    // Nullstellen der charakteristischen Gleichung
    protected double[] cv_;

    protected double[] IX_;

    // Integrale des Verschiebungsansatzes
    protected double[][] IXX_, IXdX_, IXdX2_, IdXdX_, IdXdX2_, IdX2dX2_;

    // c3*sinh(t) + c4*cosh(t) = ca*exp(t-cv) + cb*exp(-t). Bei CC, CF und FF löschen sich
    // sinh und cosh für große t fast aus, die Summe wäre dort nur noch Rundungsfehler.
    private final double[] ca_, cb_;

    /**
     * Dieser Konstruktor muss beim Generieren einen neues Boundary-Objekts aufgerufen werden.
     * Er speichert die Länge und die Anzahl der Halbwellen und ruft die Initialisierung
     * der Felder auf. Diese werden dann mit Werten der entsprechenden Randbedingung
     * gefüllt.
     * 
     * @param length Länge
     * @param m maximale Anzahl der Halbwellen
     */
    @SuppressWarnings("this-escape")
    public Boundary (double length, int m){
        a_ = length;
        initArrays();
        ca_ = new double[cv_.length];
        cb_ = new double[cv_.length];
        for (int i = 0; i < cv_.length; i++){
            cb_[i] = (c4_[i] - c3_[i])/2.0;
            ca_[i] = calcCa(i);
        }
    }

    /** Für Ansätze ohne Balken-Eigenformen, die Integrale belegt die abgeleitete Klasse. */
    Boundary(double length){
        a_ = length;
        ca_ = null;
        cb_ = null;
    }

    /**
     * Beiwert ca des Anteils, der bei x = a am größten ist. Wo sich c3 und c4
     * fast aufheben, reichen ihre 16 Stellen dafür nicht. Dann wird er aus dem
     * Integral IX bestimmt, das mit höherer Genauigkeit berechnet wurde.
     */
    private double calcCa(int i){
        double cv = cv_[i];
        if (c3_[i]*c4_[i] >= 0.0){
            return (c3_[i] + c4_[i])/2.0*Math.exp(cv);
        }
        return ((IX_[i] - c5_[i])*cv - c1_[i]*(1.0 - Math.cos(cv)) - c2_[i]*Math.sin(cv))/(1.0 - Math.exp(-cv)) - cb_[i];
    }

    public double getA(){return a_;}

    /**
     * Symmetrie der Ansatzfunktion zur Mitte: 1 gerade, -1 ungerade, 0 keine
     * oder nicht bekannt.
     */
    public int getParity(int i){return 0;}

    protected abstract void initArrays();

    /**
     * Grundansatzfunktion
     * c1 * sin(cv*x/a) + c2 * cos(cv*x/a) + c3 * sinh(cv*x/a) + c4 * cosh(cv*x/a) + c5
     * @param i Nullstelle
     * @param x Position
     * @return Verschiebung an der Stelle x
     */
    public double wx(int i,double x){
        double temp = cv_[i]*x/a_;
        return   c1_[i]*Math.sin(temp)
               + c2_[i]*Math.cos(temp)
               + ca_[i]*Math.exp(temp - cv_[i])
               + cb_[i]*Math.exp(-temp)
               + c5_[i];
    }
    /**
     * Grundansatzfunktion | erste Ableitung
     * (c1 * cos(cv*x/a) - c2 * sin(cv*x/a) + c3 * cosh(cv*x/a) + c4 * sinh(cv*x/a) + c5)*(cv/a)
     * @param i Nullstelle
     * @param x Position
     * @return erste Ableitung der Verschiebung an der Stelle x
     */
    public double wdx(int i,double x){
        double cva = cv_[i]/a_;
        double temp = cva*x;
        return  (c1_[i]*Math.cos(temp)
               - c2_[i]*Math.sin(temp)
               + ca_[i]*Math.exp(temp - cv_[i])
               - cb_[i]*Math.exp(-temp))*cva;
    }
    /**
     * Grundansatzfunktion | zweite Ableitung
     * (-c1 * sin(cv*x/a) - c2 * cos(cv*x/a) + c3 * sinh(cv*x/a) + c4 * cosh(cv*x/a) + c5)*(cv/a)*(cv/a)
     * @param i Nullstelle
     * @param x Position
     * @return zweite Ableitung der Verschiebung an der Stelle x
     */
    public double wdx2(int i,double x){
        double cva = cv_[i]/a_;
        double temp = cva*x;
        return (- c1_[i]*Math.sin(temp)
                - c2_[i]*Math.cos(temp)
                + ca_[i]*Math.exp(temp - cv_[i])
                + cb_[i]*Math.exp(-temp))*cva*cva;
    }
    /**
     * Grundansatzfunktion | dritte Ableitung
     * (-c1 * cos(cv*x/a) + c2 * sin(cv*x/a) + c3 * cosh(cv*x/a) + c4 * sinh(cv*x/a) + c5)*(cv/a)*(cv/a)*(cv/a)
     * @param i Nullstelle
     * @param x Position
     * @return zweite Ableitung der Verschiebung an der Stelle x
     */
    public double wdx3(int i,double x){
        double cva = cv_[i]/a_;
        double temp = cva*x;
        return (- c1_[i]*Math.cos(temp)
                + c2_[i]*Math.sin(temp)
                + ca_[i]*Math.exp(temp - cv_[i])
                - cb_[i]*Math.exp(-temp))*cva*cva*cva;
    }

    /**
     * Integral von 0 bis a über X_i(x) dx
     * @param i i-Ansatz der Verschiebung
     * @return Integral von 0 bis a über X_i(x) dx
     */
    public double IX(int i){
        return IX_[i]*a_;
    }

    /**
     * Integral von x1 bis x2 über X_i(x) dx
     * @param i i-Ansatz der Verschiebung
     * @param x1 untere Grenze des Integrals
     * @param x2 obere Grenze des Integrals
     * @return Integral von x1 bis x2 über X_i(x) dx
     */
    /*public double IX(int i, double x1, double x2){
        return IX_[i]*(x2-x1);
    }*/
    public double IX(int i, double x2, double x1){
        double t1 = cv_[i]*x1/a_;
        double t2 = cv_[i]*x2/a_;
        return  ((c1_[i] * (- Math.cos(t2) + Math.cos(t1))
                + c2_[i] * (  Math.sin(t2) - Math.sin(t1))
                + ca_[i] * (  Math.exp(t2 - cv_[i]) - Math.exp(t1 - cv_[i]))
                - cb_[i] * (  Math.exp(-t2) - Math.exp(-t1)))*(a_/(cv_[i]))
                + c5_[i] * (x2-x1));
    }

    /**
     * Integral von 0 bis a über X_i(x)*X_p(x) dx
     * i und p sind vertauschbar, da für Verschiebung und dessen Variation
     * der gleiche Ansatz verwendet wird.
     * @param i i-Ansatz der Verschiebung
     * @param p p-Ansatz der Variation
     * @return Integral von 0 bis a über X_i(x)*X_p(x) dx
     */
    public double IXX(int i, int p){
        return IXX_[i][p]*a_;
    }

    /**
     * Integral von 0 bis a über X_i(x)*dX_p(x)/dx dx
     * i und p sind vertauschbar, da für Verschiebung und dessen Variation
     * der gleiche Ansatz verwendet wird.
     * @param i i-Ansatz der Verschiebung
     * @param p p-Ansatz der Variation
     * @return Integral von 0 bis a über X_i(x)*dX_p(x)/dx dx
     */
    public double IXdX(int i, int p){
        return IXdX_[i][p];
    }

    /**
     * Integral von 0 bis a über X_i(x)*d2X_p(x)/dx2 dx
     * i und p sind vertauschbar, da für Verschiebung und dessen Variation
     * der gleiche Ansatz verwendet wird.
     * @param i i-Ansatz der Verschiebung
     * @param p p-Ansatz der Variation
     * @return Integral von 0 bis a über X_i(x)*d2X_p(x)/dx2 dx
     */
    public double IXdX2(int i, int p){
        return IXdX2_[i][p]/a_;
    }

    /**
     * Integral von 0 bis a über dX_i(x)/dx*dX_p(x)/dx dx
     * i und p sind vertauschbar, da für Verschiebung und dessen Variation
     * der gleiche Ansatz verwendet wird.
     * @param i i-Ansatz der Verschiebung
     * @param p p-Ansatz der Variation
     * @return Integral von 0 bis a über dX_i(x)/dx*dX_p(x)/dx dx
     */
    public double IdXdX(int i, int p){
        return IdXdX_[i][p]/a_;
    }

    /**
     * Integral von 0 bis a über dX_i(x)/dx*d2X_p(x)/dx2 dx
     * i und p sind vertauschbar, da für Verschiebung und dessen Variation
     * der gleiche Ansatz verwendet wird.
     * @param i i-Ansatz der Verschiebung
     * @param p p-Ansatz der Variation
     * @return Integral von 0 bis a über dX_i(x)/dx*d2X_p(x)/dx2 dx
     */
    public double IdXdX2(int i, int p){
        return IdXdX2_[i][p]/a_/a_;
    }

    /**
     * Integral von 0 bis a über d2X_i(x)/dx2*d2X_p(x)/dx2 dx
     * i und p sind vertauschbar, da für Verschiebung und dessen Variation
     * der gleiche Ansatz verwendet wird.
     * @param i i-Ansatz der Verschiebung
     * @param p p-Ansatz der Variation
     * @return Integral von 0 bis a über d2X_i(x)/dx2*d2X_p(x)/dx2 dx
     */
    public double IdX2dX2(int i, int p){
        return IdX2dX2_[i][p]/a_/a_/a_;
    }

    /** Integral zweier Ansatzfunktionen, etwa {@code by::IXX}. */
    public interface Integral {
        double get(int i, int p);
    }

    /** Werte eines Integrals für die ersten Ansatzfunktionen, zum schnellen Füllen der Matrizen. */
    public static double[][] getMatrix(int number, Integral integral){
        double[][] matrix = new double[number][number];
        for (int i = 0; i < number; i++){
            for (int p = 0; p < number; p++){
                matrix[i][p] = integral.get(i, p);
            }
        }
        return matrix;
    }

    // Beiwerte der Balken-Eigenformen, andere Ansätze haben sie nicht
    public double getCv(int i){return cv_[i];}
    public double getC1(int i){return c1_[i];}
    public double getC2(int i){return c2_[i];}
    public double getC3(int i){return c3_[i];}
    public double getC4(int i){return c4_[i];}
    public double getC5(int i){return c5_[i];}
}