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
package de.elamx.micromechanicsui.nodes.properties;

import de.elamx.fileview.nodes.ChoiceProperty;
import de.elamx.laminate.eLamXLookup;
import de.elamx.micromechanics.Matrix;
import de.elamx.micromechanics.MicroMechanicMaterial;
import de.elamx.micromechanicsui.nodes.MicroMechanicMaterialNode;
import org.openide.util.NbBundle;

/**
 *
 * @author Andreas Hauffe
 */
public class MatrixProperty extends ChoiceProperty<Matrix> {

    public MatrixProperty(MicroMechanicMaterial material) {
        super(MicroMechanicMaterial.PROP_MATRIX, Matrix.class, NbBundle.getMessage(MicroMechanicMaterialNode.class, "MicroMechanicMaterialNode.Matrix"), NbBundle.getMessage(MicroMechanicMaterialNode.class, "MicroMechanicMaterialNode.Matrix.description"),
                material::getMatrix, material::setMatrix, () -> eLamXLookup.getDefault().lookupAll(Matrix.class), Matrix::getName,
                NbBundle.getMessage(MicroMechanicMaterialNode.class, "MicroMechanicMaterialNode.noMatrix"));
    }
}
