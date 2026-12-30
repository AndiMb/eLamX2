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
package de.elamx.laminateditor;

import de.elamx.fileview.nodes.ChoiceProperty;
import de.elamx.laminate.DataLayer;
import org.openide.util.NbBundle;

/** Zweites Versagenskriterium der Lage im Eigenschaftenfenster und in der Tabelle, mit einem Eintrag für keines. */
class SecondCriterionProperty extends ChoiceProperty<CriteriaPanel.Choice> {

    SecondCriterionProperty(DataLayer layer) {
        super(DataLayer.PROP_SECOND_CRITERION, CriteriaPanel.Choice.class, NbBundle.getMessage(LayerNodeFactory.class, "LayerNode.SecondCriterion"),
                NbBundle.getMessage(LayerNodeFactory.class, "LayerNode.SecondCriterion.description"),
                () -> new CriteriaPanel.Choice(layer.getSecondCriterion()), choice -> layer.setSecondCriterion(choice.criterion()),
                () -> CriteriaPanel.getChoices(true), CriteriaPanel.Choice::toString, "");
    }
}
