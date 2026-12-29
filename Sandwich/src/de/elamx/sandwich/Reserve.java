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
package de.elamx.sandwich;

/**
 * Kleinster Reservefaktor eines Nachweises.
 *
 * @param value Faktor auf die ganze Last (beim Beulen nur auf die Lasten in der Ebene), unendlich ohne Beanspruchung
 * @param x Ort in der Platte, von der Mitte gezählt; {@code NaN}, wenn es keinen gibt
 * @param y wie {@code x}
 * @param detail Schicht, Versagensart oder Richtung, sonst leer
 */
public record Reserve(double value, double x, double y, String detail) {

    static final Reserve NONE = new Reserve(Double.POSITIVE_INFINITY, Double.NaN, Double.NaN, "");
}
