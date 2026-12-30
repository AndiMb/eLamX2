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
package de.elamx.laminate;

import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.ReserveFactor;
import java.beans.PropertyChangeListener;
import java.util.function.Function;

/**
 * Definiert eine Lage im Laminat.
 *
 * @author Andreas Hauffe
 */
public abstract class Layer extends ELamXObject implements PropertyChangeListener {

    private int layerNumber = -1;
    
    private static final int UPDATE_PRIORITY = 200;
    public static final String PROP_LAYERNUMBER = "layer_number";
    public static final String PROP_ANGLE = "angle";
    public static final String PROP_THICKNESS = "thickness";
    public static final String PROP_MATERIAL = "material";
    public static final String PROP_CRITERION = "criterion";
    public static final String PROP_CRITERION_LEVEL = "criterionLevel";
    public static final String PROP_SECOND_CRITERION = "secondCriterion";
    public static final String PROP_SECOND_CRITERION_LEVEL = "secondCriterionLevel";
    public static final String PROP_EMBEDDED = "embedded";

    public Layer(String uuid, String name) {
        super(uuid, name, false);
    }

    public Layer(String uuid, String name, int layerNumber) {
        this(uuid, name);
        this.layerNumber = layerNumber;
    }

    /**
     * Liefert die Nummer der Lage.
     * @return Lagennummer
     */
    public int getNumber() {
        return this.layerNumber;
    }

    /**
     * Setzt die Nummer der Lage.
     * @param layerNumber Lagennummer
     */
    public void setNumber(int layerNumber) {
        this.layerNumber = layerNumber;
    }

    /**
     * Liefert den Winkel der Lage im Laminatsystem im Gradmaß.
     * @return Winkel im Gradmaß
     */
    public abstract double getAngle();
    
    /**
     * Liefert den Winkel der Lage im Laminatsystem im Bogenmaß.
     * @return Winkel im Bogenmaß
     */
    public double getRadAngle() {
        return Math.toRadians(this.getAngle());
    }

    /**
     * Liefert das Materialobjekt der Lage zurück.
     *
     * @return Materialobjekt
     */
    public abstract LayerMaterial getMaterial();

    /**
     * Liefert die Dicke dieser Lage.
     *
     * @return Dicke der Lage
     */
    public abstract double getThickness();

    /**
     * Liefert das Versagenskriterium zurück.
     *
     * @return Versagenskriterium
     */
    public abstract Criterion getCriterion();

    /**
     * Liefert das Lastniveau des Versagenskriteriums: Der Nachweis gilt für den
     * angegebenen Bruchteil der Last, zum Beispiel 2/3 für die sichere Last.
     *
     * @return Lastniveau, 1 für die volle Last
     */
    public double getCriterionLevel() {
        return 1.0;
    }

    /**
     * Liefert das zweite Versagenskriterium, das zusätzlich erfüllt sein muss.
     *
     * @return zweites Versagenskriterium oder {@code null}
     */
    public Criterion getSecondCriterion() {
        return null;
    }

    /** @return Lastniveau des zweiten Versagenskriteriums */
    public double getSecondCriterionLevel() {
        return 1.0;
    }

    /** @return ob mehr nachzuweisen ist als das erste Kriterium bei voller Last */
    public final boolean hasExtendedCheck() {
        return getSecondCriterion() != null || getCriterionLevel() != 1.0;
    }

    /** @return ob ein Kriterium der Lage bei einem anderen Lastniveau als der vollen Last nachzuweisen ist */
    public final boolean hasLoadLevel() {
        return getCriterionLevel() != 1.0 || getSecondCriterion() != null && getSecondCriterionLevel() != 1.0;
    }

    /**
     * Prüft das Material für alle Kriterien der Lage.
     *
     * @return Meldung für den Nutzer oder {@code null}, wenn alles in Ordnung ist
     */
    public final String getCriterionError() {
        String error = getCriterion().getInputError(getMaterial());
        return error == null && getSecondCriterion() != null ? getSecondCriterion().getInputError(getMaterial()) : error;
    }

    /**
     * Reservefaktor der Lage über alle Kriterien mit ihrem Lastniveau.
     *
     * @param state Zustand bei voller Last
     */
    public final ReserveFactor getReserveFactor(StressStrainState state) {
        return getReserveFactor(criterion -> criterion.getCheckedReserveFactor(getMaterial(), this, state));
    }

    /** Wie {@link #getReserveFactor(StressStrainState)}, gesteigert wird aber nur der veränderliche Anteil. */
    public final ReserveFactor getReserveFactor(StressStrainState constant, StressStrainState variable) {
        return getReserveFactor(criterion -> criterion.getCheckedReserveFactor(getMaterial(), this, constant, variable));
    }

    private ReserveFactor getReserveFactor(Function<Criterion, ReserveFactor> fullLoad) {
        ReserveFactor first = atLevel(fullLoad, getCriterion(), 1, getCriterionLevel());
        if (getSecondCriterion() == null || Double.isNaN(first.getMinimalReserveFactor())) {
            return first;
        }
        ReserveFactor second = atLevel(fullLoad, getSecondCriterion(), 2, getSecondCriterionLevel());
        // Lässt sich ein Nachweis nicht führen, gibt es keinen Reservefaktor
        return second.getMinimalReserveFactor() >= first.getMinimalReserveFactor() ? first : second;
    }

    /** Beim Bruchteil j der Last ist der Lastfaktor bis zum Versagen um 1/j größer, auch mit konstantem Anteil. */
    private static ReserveFactor atLevel(Function<Criterion, ReserveFactor> fullLoad, Criterion criterion, int number, double level) {
        ReserveFactor result = fullLoad.apply(criterion);
        if (level != 1.0) {
            result.setMinimalReserveFactor(level > 0.0 ? result.getMinimalReserveFactor() / level : Double.NaN);
        }
        result.setCriterion(criterion, number, level);
        return result;
    }
    
    /**
     * Liefert zurück, ob die Lage von weiteren Lagen umgeben ist oder am
     * Rand des Laminats liegt. Dies ist für einige Versagenskriterien wichtig.
     *
     * @return true, wenn die Lage von weiteren Lagen umgeben ist
     */
    public abstract boolean isEmbedded();

    /**
     * Liefert die Dicke des Blocks aus unmittelbar benachbarten Lagen mit
     * gleichem Winkel und Material, zu dem diese Lage gehört. In-situ-Festigkeiten
     * hängen von dieser Dicke ab, nicht von der der einzelnen Lage.
     *
     * @return Dicke des Blocks, 0, wenn er am Rand des Laminats liegt
     */
    public abstract double getEmbeddedThickness();

    /**
     * Liefert ein neues
     * <CODE>Layer</CODE>-Objekt mit den selben Eigenschaften.
     *
     * @return Kopie dieser Lage
     */
    public abstract Layer getCopy();
    
    public abstract Layer getCopyWithoutListeners(double angle);

    @Override
    public int getUpdatePriority() {
        return UPDATE_PRIORITY;
    }
}
