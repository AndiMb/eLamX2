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
package de.elamx.laminate.addFailureCriteria;

import de.elamx.laminate.Layer;
import de.elamx.laminate.Material;
import de.elamx.laminate.StressStrainState;
import de.elamx.laminate.failure.Criterion;
import de.elamx.laminate.failure.ReserveFactor;
import de.elamx.laminate.failure.Strength;
import de.elamx.mathtools.MatrixTools;
import de.view3d.scene.Vector3;
import de.view3d.scene.Mesh;
import java.util.Set;
import org.openide.filesystems.FileObject;
import org.openide.util.NbBundle;

/**
 *
 * @author Andreas Hauffe
 */
public class MaxStrain extends Criterion {

    public static final String EPS_X = MaxStrain.class.getName() + ".eps_x";
    public static final String EPS_Y = MaxStrain.class.getName() + ".eps_y";
    public static final String GAMMA_XY = MaxStrain.class.getName() + ".gamma_xy";
    public static final String GLOBAL_LOCAL = MaxStrain.class.getName() + ".global_lokal";

    public static MaxStrain getDefault(FileObject obj) {
        MaxStrain ms = new MaxStrain(obj);

        return ms;
    }

    public MaxStrain(FileObject obj) {
        super(obj);
    }

    /** Das Kriterium verwendet eigene Dehnungsgrenzen. */
    @Override
    protected Set<Strength> getRequiredStrengths() {
        return Set.of();
    }

    @Override
    public String getInputError(Material material) {
        String error = super.getInputError(material);
        if (error == null) {
            error = getParameterError(material, EPS_X, false);
        }
        if (error == null) {
            error = getParameterError(material, EPS_Y, false);
        }
        if (error == null) {
            error = getParameterError(material, GAMMA_XY, false);
        }
        return error;
    }

    @Override
    public ReserveFactor getReserveFactor(Material material, Layer layer, StressStrainState stressStateState) {
        double epsX = material.getAdditionalValue(EPS_X);
        double epsY = material.getAdditionalValue(EPS_Y);
        double gammaXY = material.getAdditionalValue(GAMMA_XY);
        double globalLokal = material.getAdditionalValue(GLOBAL_LOCAL);

        boolean global = globalLokal > 0.5;

        double[] strains = stressStateState.getStrain();

        ReserveFactor rf = new ReserveFactor();
        double value;

        if (strains[0] == 0.0 && strains[1] == 0.0 && strains[2] == 0.0) {
            rf.setFailureName("");
            rf.setMinimalReserveFactor(Double.POSITIVE_INFINITY);
            return rf;
        }

        if (global) {
            double[][] transMat = MatrixTools.getInverse(getTransMat_eps_glo_to_loc(layer));
            double[] globStrains = new double[3];

            for (int ii = 0; ii < 3; ii++) {
                globStrains[ii] = 0;
                for (int jj = 0; jj < 3; jj++) {
                    globStrains[ii] += transMat[ii][jj] * strains[jj];
                }
            }

            strains = globStrains;
        }

        rf.setMinimalReserveFactor(epsX / Math.abs(strains[0]));
        rf.setFailureName("FiberFailure");
        rf.setFailureType(ReserveFactor.FIBER_FAILURE);

        value = epsY / Math.abs(strains[1]);
        if (value < rf.getMinimalReserveFactor()) {
            rf.setMinimalReserveFactor(value);
            rf.setFailureName("MatrixFailure");
            rf.setFailureType(ReserveFactor.MATRIX_FAILURE);
        }

        value = gammaXY / Math.abs(strains[2]);
        if (value < rf.getMinimalReserveFactor()) {
            rf.setMinimalReserveFactor(value);
            rf.setFailureName("MatrixFailureShear");
            rf.setFailureType(ReserveFactor.MATRIX_FAILURE);
        }

        if (Double.POSITIVE_INFINITY == rf.getMinimalReserveFactor()) {
            rf.setFailureName("");
        } else {
            rf.setFailureName(NbBundle.getMessage(MaxStress.class, "MaxStrain." + rf.getFailureName()));
        }

        return rf;
    }

    /** Parallelepiped, seine Ebenen sind die Dehnungsgrenzen. */
    @Override
    public Mesh getAsMesh(Material material, double quality) {
        double[] limit = {material.getAdditionalValue(EPS_X), material.getAdditionalValue(EPS_Y), material.getAdditionalValue(GAMMA_XY)};
        // Dehnung je Spannung; die Zeilen sind die Normalen der Ebenen
        double[][] S = {
            {1.0 / material.getEpar(), -material.getNue12() / material.getEpar(), 0.0},
            {-material.getNue12() / material.getEpar(), 1.0 / material.getEnor(), 0.0},
            {0.0, 0.0, 1.0 / material.getG()}};
        double[][] Q = MatrixTools.getInverse(S);
        double[][] corners = {{1.0, 1.0}, {-1.0, 1.0}, {-1.0, -1.0}, {1.0, -1.0}};

        Vector3[] vertices = new Vector3[6 * 4];
        Vector3[] normals = new Vector3[vertices.length];
        for (int face = 0; face < 6; face++) {
            int axis = face / 2;
            double sign = face % 2 == 0 ? 1.0 : -1.0;
            Vector3 normal = new Vector3(sign * S[axis][0], sign * S[axis][1], sign * S[axis][2]).normalize();
            for (int ii = 0; ii < 4; ii++) {
                double[] strain = new double[3];
                strain[axis] = sign * limit[axis];
                // auf der Gegenseite andersherum, damit der Umlaufsinn von außen gesehen gleich bleibt
                strain[(axis + 1) % 3] = sign * corners[ii][0] * limit[(axis + 1) % 3];
                strain[(axis + 2) % 3] = corners[ii][1] * limit[(axis + 2) % 3];
                double[] stress = MatrixTools.MatVecMult(Q, strain);
                vertices[4 * face + ii] = new Vector3(stress[0], stress[1], stress[2]);
                normals[4 * face + ii] = normal;
            }
        }
        Mesh mesh = new Mesh(vertices);
        mesh.setNormals(normals);
        return mesh;
    }

    private double[][] getTransMat_eps_glo_to_loc(Layer layer) {
        double[][] transMat_eps_glo_to_loc_ = new double[3][3];

        if (layer != null) {

            double c = Math.cos(layer.getRadAngle());
            double c2 = c * c;

            double s = Math.sin(layer.getRadAngle());
            double s2 = s * s;

            transMat_eps_glo_to_loc_[0][0] = c2;
            transMat_eps_glo_to_loc_[0][1] = s2;
            transMat_eps_glo_to_loc_[0][2] = s * c;
            transMat_eps_glo_to_loc_[1][0] = s2;
            transMat_eps_glo_to_loc_[1][1] = c2;
            transMat_eps_glo_to_loc_[1][2] = -s * c;
            transMat_eps_glo_to_loc_[2][0] = -2.0 * c * s;
            transMat_eps_glo_to_loc_[2][1] = 2.0 * c * s;
            transMat_eps_glo_to_loc_[2][2] = c2 - s2;
        } else {
            transMat_eps_glo_to_loc_[0][0] = 1.0;
            transMat_eps_glo_to_loc_[1][1] = 1.0;
            transMat_eps_glo_to_loc_[2][2] = 1.0;
        }

        return transMat_eps_glo_to_loc_;
    }

}
