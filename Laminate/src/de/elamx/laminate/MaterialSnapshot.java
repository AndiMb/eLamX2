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
package de.elamx.laminate;

/**
 * Kopien von Werkstoffen für Rechnungen im Hintergrund. Anders als
 * {@link Material#getCopy()} erscheinen sie nicht im Projekt.
 *
 * @author Andreas Hauffe
 */
public final class MaterialSnapshot {

    private MaterialSnapshot() {
    }

    /** @return ein eigenständiger Werkstoff mit den jetzigen Kennwerten von {@code material} */
    public static DefaultMaterial of(Material material) {
        DefaultMaterial copy = new DefaultMaterial(material.getUUID(), material.getName(),
                material.getEpar(), material.getEnor(), material.getNue12(), material.getG(), material.getRho(), false);
        copy.setG13(material.getG13());
        copy.setG23(material.getG23());
        copy.setAlphaTPar(material.getAlphaTPar());
        copy.setAlphaTNor(material.getAlphaTNor());
        copy.setBetaPar(material.getBetaPar());
        copy.setBetaNor(material.getBetaNor());
        copy.setRParTen(material.getRParTen());
        copy.setRParCom(material.getRParCom());
        copy.setRNorTen(material.getRNorTen());
        copy.setRNorCom(material.getRNorCom());
        copy.setRShear(material.getRShear());
        for (String key : material.getAdditionalValueKeySet()) {
            copy.putAdditionalValue(key, material.getAdditionalValue(key));
        }
        return copy;
    }
}
