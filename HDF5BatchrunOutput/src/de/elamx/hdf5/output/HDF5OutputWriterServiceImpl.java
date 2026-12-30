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
package de.elamx.hdf5.output;

import de.elamx.core.ProgramVersion;
import de.elamx.hdf5.HDF5Writer;
import de.elamx.clt.CLT_Laminate;
import de.elamx.core.HDF5OutputWriterService;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import de.elamx.laminate.LayerMaterial;
import de.elamx.laminate.Material;
import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openide.util.*;
import org.openide.util.lookup.ServiceProvider;

/**
 *
 * @author Florian Dexl
 */
@ServiceProvider(service = HDF5OutputWriterService.class, position = 1000)
public class HDF5OutputWriterServiceImpl implements HDF5OutputWriterService {


    @Override
    public void writeHeader(HDF5Writer hdf5writer, File inputFile, String inputFileMD5, Date date) {
        hdf5writer.write("elamx version", ProgramVersion.get());
        hdf5writer.write("timestamp", date.toString());

        hdf5writer.createGroup("materials");
        hdf5writer.createGroup("laminates");

        if (inputFile != null) {
            try {
                hdf5writer.write("input file", new String(Files.readAllBytes(inputFile.toPath()), StandardCharsets.UTF_8));
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
            hdf5writer.setAttribute("input file", "md5 checksum", inputFileMD5);
            hdf5writer.setAttribute("input file", "filename", inputFile.getName());
            hdf5writer.setAttribute("input file", "absolute path", inputFile.getAbsolutePath());
        }
    }

    @Override
    public void writeLaminateInformation(HDF5Writer hdf5writer, Laminat laminate) {

        CLT_Laminate clt_laminate = laminate.getLookup().lookup(CLT_Laminate.class);
        if (clt_laminate == null) {
            clt_laminate = new CLT_Laminate(laminate);
        }

        String groupName = hdf5writer.createUniqueGroup("laminates/".concat(HDF5Writer.toPathName(laminate.getName())), laminate);

        hdf5writer.setAttribute("/".concat(groupName), "symmetric", laminate.isSymmetric());
        hdf5writer.setAttribute("/".concat(groupName), "total number of layers", laminate.getNumberofLayers());
        hdf5writer.setAttribute("/".concat(groupName), "total thickness", clt_laminate.getTges());

        hdf5writer.write("/".concat(groupName).concat("/ABD-Matrix"), clt_laminate.getABDMatrix());

        hdf5writer.createGroup("/".concat(groupName).concat("/effective stiffness"));
        hdf5writer.createGroup("/".concat(groupName).concat("/effective stiffness/with poisson effect"));

        Map<String, Object> effectiveStiffness = new LinkedHashMap<>();

        effectiveStiffness.put("Exx", clt_laminate.getExSimple());

        effectiveStiffness.put("Eyy", clt_laminate.getEySimple());

        effectiveStiffness.put("Gxy", clt_laminate.getGSimple());

        effectiveStiffness.put("vxy", clt_laminate.getNuxySimple());

        effectiveStiffness.put("vyx", clt_laminate.getNuyxSimple());

        hdf5writer.writeCompound("/".concat(groupName).concat("/effective stiffness/with poisson effect/membrane"), effectiveStiffness);

        effectiveStiffness = new LinkedHashMap<>();

        effectiveStiffness.put("Exx", clt_laminate.getExBendSimple());

        effectiveStiffness.put("Eyy", clt_laminate.getEyBendSimple());

        effectiveStiffness.put("Gxy", clt_laminate.getGBendSimple());

        effectiveStiffness.put("vxy", clt_laminate.getNuxyBendSimple());

        effectiveStiffness.put("vyx", clt_laminate.getNuyxBendSimple());

        hdf5writer.writeCompound("/".concat(groupName).concat("/effective stiffness/with poisson effect/flexural"), effectiveStiffness);

        hdf5writer.createGroup("/".concat(groupName).concat("/effective stiffness/without poisson effect"));

        effectiveStiffness = new LinkedHashMap<>();

        effectiveStiffness.put("Exx", clt_laminate.getExFixed());

        effectiveStiffness.put("Eyy", clt_laminate.getEyFixed());

        effectiveStiffness.put("Gxy", clt_laminate.getGFixed());

        hdf5writer.writeCompound("/".concat(groupName).concat("/effective stiffness/without poisson effect/membrane"), effectiveStiffness);

        effectiveStiffness = new LinkedHashMap<>();

        effectiveStiffness.put("Exx", clt_laminate.getExBendFixed());

        effectiveStiffness.put("Eyy", clt_laminate.getEyBendFixed());

        effectiveStiffness.put("Gxy", clt_laminate.getGBendFixed());

        hdf5writer.writeCompound("/".concat(groupName).concat("/effective stiffness/without poisson effect/flexural"), effectiveStiffness);

        Map<String, Object> nonDimensionalParameters = new LinkedHashMap<>();

        nonDimensionalParameters.put("beta_D", clt_laminate.getBetaD());

        nonDimensionalParameters.put("nu_D", clt_laminate.getNuD());

        nonDimensionalParameters.put("gamma_D", clt_laminate.getGammaD());

        nonDimensionalParameters.put("delta_D", clt_laminate.getDeltaD());

        hdf5writer.writeCompound("/".concat(groupName).concat("/non-dimensional parameters"), nonDimensionalParameters);

        String layupGroupName = "/".concat(groupName).concat("/layup");
        hdf5writer.createGroup(layupGroupName);
        // Bei symmetrischen Laminaten steht hier die obere Hälfte; sie ist auch mit umgekehrter z-Achse unverändert
        List<? extends Layer> layers = laminate.isSymmetric() ? laminate.getOriginalLayers() : laminate.getLayers();
        int layerNum = layers.size();
        Layer l;
        String[] names = new String[layerNum];
        double[] thicknesses = new double[layerNum];
        double[] angles = new double[layerNum];
        String[] materials = new String[layerNum];
        String[] criteria = new String[layerNum];
        for (int ii = 0; ii < layerNum; ii++) {
            l = layers.get(ii);
            names[ii] = l.getName();
            thicknesses[ii] = l.getThickness();
            angles[ii] = l.getAngle();
            materials[ii] = l.getMaterial().getName();
            criteria[ii] = l.getCriterion().getDisplayName();
        }
        hdf5writer.write("/".concat(layupGroupName).concat("/names"), names);
        hdf5writer.write("/".concat(layupGroupName).concat("/thicknesses"), thicknesses);
        hdf5writer.write("/".concat(layupGroupName).concat("/angles"), angles);
        hdf5writer.write("/".concat(layupGroupName).concat("/materials"), materials);
        hdf5writer.write("/".concat(layupGroupName).concat("/criteria"), criteria);
        if (layers.stream().anyMatch(Layer::hasExtendedCheck)) {
            hdf5writer.write("/".concat(layupGroupName).concat("/criterion levels"), layers.stream().mapToDouble(Layer::getCriterionLevel).toArray());
            hdf5writer.write("/".concat(layupGroupName).concat("/second criteria"), layers.stream()
                    .map(layer -> layer.getSecondCriterion() == null ? "" : layer.getSecondCriterion().getDisplayName()).toArray(String[]::new));
            hdf5writer.write("/".concat(layupGroupName).concat("/second criterion levels"), layers.stream().mapToDouble(Layer::getSecondCriterionLevel).toArray());
        }
    }

    @Override
    public void writeMaterialInformation(HDF5Writer hdf5writer, Material material) {
        String groupName = hdf5writer.createUniqueGroup("materials/".concat(HDF5Writer.toPathName(material.getName())), material);

        Map<String, Object> materialProperty = new LinkedHashMap<>();

        materialProperty.put("E11", material.getEpar());

        materialProperty.put("E22", material.getEnor());

        materialProperty.put("v12", material.getNue12());

        materialProperty.put("v21", material.getNue21());

        materialProperty.put("G12", material.getG());

        materialProperty.put("rho", material.getRho());

        materialProperty.put("a11", material.getAlphaTPar());

        materialProperty.put("a22", material.getAlphaTNor());

        materialProperty.put("b11", material.getBetaPar());

        materialProperty.put("b22", material.getBetaNor());

        // Fasern und Matrizes haben keine Festigkeiten
        if (material instanceof LayerMaterial) {
            materialProperty.put("S11T", material.getRParTen());

            materialProperty.put("S22T", material.getRNorTen());

            materialProperty.put("S11C", material.getRParCom());

            materialProperty.put("S22C", material.getRNorCom());

            materialProperty.put("S12", material.getRShear());
        }

        for (String key : material.getGivenAdditionalValueKeySet()) {
            materialProperty.put(material.getAdditionalValueDisplayName(key), material.getAdditionalValue(key));
        }


        hdf5writer.writeCompound("/".concat(groupName).concat("/properties"), materialProperty);
    }
}
