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
package de.elamx.reducedinput;

import java.util.Locale;
import de.elamx.clt.plate.Boundary.Ansatz;
import de.elamx.clt.Loads;
import de.elamx.filesupport.LoadReport;
import de.elamx.filesupport.SavedClass;
import de.elamx.laminate.ELamXObject;
import de.elamx.laminate.eLamXLookup;
import de.elamx.reducedinput.dataobjects.CriteriaData;
import de.elamx.reducedinput.dataobjects.LoadCaseData;
import de.elamx.reducedinput.dataobjects.BucklingData;
import de.elamx.reducedinput.dataobjects.LayerData;
import de.elamx.reducedinput.dataobjects.CalculationData;
import de.elamx.reducedinput.dataobjects.MaterialData;
import de.elamx.clt.CLT_Input;
import de.elamx.clt.CLT_Laminate;
import de.elamx.clt.calculation.*;
import de.elamx.clt.calculation.lastplyfailure.LastPlyFailureInput;
import de.elamx.clt.calculation.lastplyfailureui.LastPlyFailureModuleData;
import de.elamx.clt.plate.BucklingInput;
import de.elamx.clt.plate.dmatrix.DtildeDMatrixServiceImpl;
import de.elamx.clt.plate.dmatrix.StandardDMatrixServiceImpl;
import de.elamx.clt.plateui.buckling.BucklingModuleData;
import de.elamx.laminate.DataLayer;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.Interlaminar;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Layer;
import de.elamx.laminate.failure.Criterion;
import de.elamx.reducedinput.dataobjects.LastPlyFailureData;
import de.elamx.utilities.SecureXml;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.UUID;
import javax.xml.parsers.ParserConfigurationException;
import org.openide.util.Lookup;
import org.openide.util.NbBundle;
import org.openide.util.lookup.Lookups;
import org.xml.sax.Attributes;
import org.xml.sax.Locator;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;

/**
 * Dient dem Einlesen einer reduzierten Eingabedatei. Im Gegensatz zum Einlesen
 * der konventionellen eLamX²-Datei basiert die Klasse auf dem SAX-Parser zum
 * Einlesen von xml-Dateien. Im Gegensatz zum DOM-Parser (genutzt zum Einlesen
 * der konventionellen eLamX²-Datei) setzt dieser ein sequentielles Einlesen der
 * xml-Eingabedatei um. Dies ist an dieser Stelle essentiell, da die Logik der
 * reduzierten Eingabedatei potentiell auf der Reihenfolge der Datenblöcke
 * beruht.
 *
 * @author Florian Dexl
 */
public class ReducedInputHandler extends DefaultHandler {

    private StringBuilder elementValue;

    private HashMap<String, DefaultMaterial> materialNames;
    private HashMap<String, LoadCaseData> loadCaseNames;
    private HashMap<DefaultMaterial, Double> materialThicknesses;
    private HashMap<DefaultMaterial, Criterion> materialCriteria;
    private final HashMap<DefaultMaterial, CriteriaData> materialCriteriaData = new HashMap<>();
    private HashMap<DefaultMaterial, DefaultMaterial> bucklingMaterials;
    private HashMap<String, Criterion> criterionMap;

    private String currentProcess;
    private String currentSubProcess;

    private static final String ARG_NAME = "name";

    private static final String KEY_MATERIAL = "material";
    private static final String KEY_LAMINATE = "laminate";
    private static final String KEY_LAYER = "layer";
    private static final String KEY_LOADCASE = "loadcase";
    private static final String KEY_CALCULATION = "calculation";
    private static final String KEY_BUCKLING = "buckling";
    private static final String KEY_LASTPLYFAILURE = "lastplyfailure";

    private MaterialData materialData;
    private MaterialData materialDataBuckling;
    private LayerData layerData;

    private Laminat laminate;
    private Laminat bucklingLaminate;

    private boolean createBucklingLaminate;

    private LoadCaseData loadcase;

    private CalculationData calculation;
    private BucklingData buckling;
    private LastPlyFailureData lastPlyFailure;

    // Kommen erst nach dem Lesen der ganzen Datei in das Projekt
    private List<ELamXObject> objects;
    private Locator locator;

    /**
     * Fügt den Inhalt der Datei dem offenen Projekt hinzu. Unbekannte Angaben
     * stehen danach in {@link LoadReport}.
     *
     * @throws IOException wenn die Datei nicht lesbar ist; das Projekt ist dann
     * unverändert
     */
    public static void load(File file) throws IOException {
        LoadReport.drain();
        try {
            SecureXml.newSAXParser().parse(file, new ReducedInputHandler());
        } catch (SAXParseException ex) {
            throw new IOException(NbBundle.getMessage(ReducedInputHandler.class, "ReducedInput.line", String.valueOf(ex.getLineNumber()), ex.getLocalizedMessage()), ex);
        } catch (ParserConfigurationException | SAXException ex) {
            throw new IOException(ex.getLocalizedMessage(), ex);
        }
    }

    @Override
    public void setDocumentLocator(Locator locator) {
        this.locator = locator;
    }

    @Override
    public void startDocument() throws SAXException {
        initialize();
    }

    @Override
    public void endDocument() {
        for (ELamXObject object : objects) {
            eLamXLookup.getDefault().add(object);
        }
    }

    private SAXException error(String key, Object... parameters) {
        return new SAXParseException(NbBundle.getMessage(ReducedInputHandler.class, key, parameters), locator);
    }

    private String text() {
        return elementValue.toString().trim();
    }

    private Double number() throws SAXException {
        try {
            return Double.valueOf(text());
        } catch (NumberFormatException ex) {
            throw error("ReducedInput.unreadable", text());
        }
    }

    private Integer integer() throws SAXException {
        try {
            return Integer.valueOf(text());
        } catch (NumberFormatException ex) {
            throw error("ReducedInput.unreadable", text());
        }
    }

    private boolean bool() throws SAXException {
        switch (text().toLowerCase()) {
            case "true":
                return true;
            case "false":
                return false;
            default:
                throw error("ReducedInput.notBoolean", text());
        }
    }

    /** Ohne Angabe wird mit den Balken-Eigenformen gerechnet, damit bestehende Dateien ihre Ergebnisse behalten. */
    private Ansatz ansatz() throws SAXException {
        try {
            return Ansatz.valueOf(text().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw error("ReducedInput.unknown", "ansatz", text());
        }
    }

    private Criterion criterion() throws SAXException {
        Criterion criterion = criterionMap.get(SavedClass.getCurrentName(text()));
        if (criterion == null) {
            throw error("ReducedInput.unknown", "criterion", text());
        }
        return criterion;
    }

    private Double level() throws SAXException {
        Double level = number();
        if (level > 0.0 && level <= DataLayer.MAX_LEVEL) {
            return level;
        }
        throw error("ReducedInput.unreadable", text());
    }

    private <T> T required(T value, String tag) throws SAXException {
        if (value == null) {
            throw error("ReducedInput.missing", tag);
        }
        return value;
    }

    private LoadCaseData findLoadCase(String name) throws SAXException {
        LoadCaseData found = loadCaseNames.get(required(name, KEY_LOADCASE));
        if (found == null) {
            throw error("ReducedInput.unknown", KEY_LOADCASE, name);
        }
        return found;
    }

    private void setLoads(Loads loads, LoadCaseData lc) throws SAXException {
        loads.setN_x(required(lc.getN_x(), "n_x"));
        loads.setN_y(required(lc.getN_y(), "n_y"));
        loads.setN_xy(required(lc.getN_xy(), "n_xy"));
        loads.setM_x(required(lc.getM_x(), "m_x"));
        loads.setM_y(required(lc.getM_y(), "m_y"));
        loads.setM_xy(required(lc.getM_xy(), "m_xy"));
        loads.setDeltaH(lc.getDelta_h() == null ? 0.0 : lc.getDelta_h());
        loads.setDeltaT(lc.getDelta_t() == null ? 0.0 : lc.getDelta_t());
    }

    private void reportUnknown(String tag) {
        LoadReport.add(NbBundle.getMessage(ReducedInputHandler.class, "ReducedInput.line", String.valueOf(locator.getLineNumber()),
                NbBundle.getMessage(ReducedInputHandler.class, "ReducedInput.ignored", tag)));
    }

    @Override
    public void characters(char[] ch, int start, int length) throws SAXException {
        if (elementValue == null) {
            elementValue = new StringBuilder();
        } else {
            elementValue.append(ch, start, length);
        }
    }

    @Override
    public void startElement(String uri, String lName, String qName, Attributes attr) throws SAXException {
        String name;
        // Reset elementValue
        elementValue = new StringBuilder();

        if (currentProcess == null) {
            switch (qName.toLowerCase()) {
                case KEY_MATERIAL:
                    currentProcess = KEY_MATERIAL;
                    name = attr.getValue(ARG_NAME);
                    materialData = new MaterialData(name);
                    materialDataBuckling = null;
                    break;
                case KEY_LAMINATE:
                    name = attr.getValue(ARG_NAME);
                    createBucklingLaminate = false;
                    bucklingLaminate = null;
                    laminate = new Laminat(UUID.randomUUID().toString(), required(name, ARG_NAME), false);
                    objects.add(laminate);
                    elementValue.append(attr.getValue("offset") == null ? "0.0" : attr.getValue("offset"));
                    laminate.setOffset(number());
                    laminate.setSymmetric(Boolean.parseBoolean(attr.getValue("symmetric")));
                    laminate.setWithMiddleLayer(Boolean.parseBoolean(attr.getValue("with_middle_layer")));
                    laminate.setInvertZ(Boolean.parseBoolean(attr.getValue("invert_z")));
                    break;
                case KEY_LAYER:
                    currentProcess = KEY_LAYER;
                    name = attr.getValue(ARG_NAME);
                    layerData = new LayerData(name);
                    break;
                case KEY_LOADCASE:
                    currentProcess = KEY_LOADCASE;
                    name = attr.getValue(ARG_NAME);
                    loadcase = new LoadCaseData(name);
                    break;
                case KEY_CALCULATION:
                    currentProcess = KEY_CALCULATION;
                    name = attr.getValue(ARG_NAME);
                    calculation = new CalculationData(name);
                    break;
                case KEY_BUCKLING:
                    currentProcess = KEY_BUCKLING;
                    name = attr.getValue(ARG_NAME);
                    buckling = new BucklingData(name);
                    if (createBucklingLaminate && (bucklingLaminate == null)) {
                        bucklingLaminate = laminate.getCopy(false);
                        objects.add(bucklingLaminate);
                        for (Layer l : bucklingLaminate.getOriginalLayers()) {
                            DefaultMaterial originalMaterial = ((DefaultMaterial) l.getMaterial());
                            if (bucklingMaterials.containsKey(originalMaterial)) {
                                ((DataLayer) l).setMaterial(bucklingMaterials.get(originalMaterial));
                            }
                        }
                        String bucklingLaminateName = laminate.getName().concat(" Buckling");
                        bucklingLaminate.setName(bucklingLaminateName);
                    }
                    break;
                case KEY_LASTPLYFAILURE:
                    currentProcess = KEY_LASTPLYFAILURE;
                    name = attr.getValue(ARG_NAME);
                    lastPlyFailure = new LastPlyFailureData(name);
                    lastPlyFailure.setDegradeAllOnFibreFailure(Boolean.parseBoolean(attr.getValue("degrade_all_on_fibre_failure")));
                    break;
                case "elamx":
                case "materials":
                case "laminates":
                    break;
                default:
                    reportUnknown(qName);
                    break;
            }
        } else {
            if (currentProcess == null ? KEY_MATERIAL == null : currentProcess.equals(KEY_MATERIAL)) {
                switch (qName.toLowerCase()) {
                    case KEY_BUCKLING:
                        currentSubProcess = KEY_BUCKLING;
                        String bucklingMaterialName = materialData.getName().concat(" Buckling");
                        materialDataBuckling = new MaterialData(bucklingMaterialName);
                        break;
                }
            }
        }
    }

    @Override
    public void endElement(String uri, String lName, String qName) throws SAXException {
        if (currentProcess != null) {
            switch (currentProcess) {
                case KEY_MATERIAL:
                    if (currentSubProcess == null ? KEY_BUCKLING == null : currentSubProcess.equals(KEY_BUCKLING)) {
                        processBucklingMaterial(qName.toLowerCase());
                    } else {
                        processMaterial(qName.toLowerCase());
                    }
                    break;
                case KEY_LAYER:
                    processLayer(qName.toLowerCase());
                    break;
                case KEY_LOADCASE:
                    processLoadCase(qName.toLowerCase());
                    break;
                case KEY_CALCULATION:
                    processCalculation(qName.toLowerCase());
                    break;
                case KEY_BUCKLING:
                    processBuckling(qName.toLowerCase());
                    break;
                case KEY_LASTPLYFAILURE:
                    processLastPlyFailure(qName.toLowerCase());
                    break;
            }
        }
    }

    private void processBucklingMaterial(String qName) throws SAXException {
        switch (qName) {
            case "epar":
                materialDataBuckling.setEpar(number());
                break;
            case "enor":
                materialDataBuckling.setEnor(number());
                break;
            case "nue12":
                materialDataBuckling.setNue12(number());
                break;
            case "g":
                materialDataBuckling.setG(number());
                break;
            case "g13":
                materialDataBuckling.setG13(number());
                break;
            case "g23":
                materialDataBuckling.setG23(number());
                break;
            case KEY_BUCKLING:
                currentSubProcess = null;
                break;
            default:
                reportUnknown(qName);
                break;
        }
    }

    private void processMaterial(String qName) throws SAXException {
        switch (qName) {
            case "epar":
                materialData.setEpar(number());
                break;
            case "enor":
                materialData.setEnor(number());
                break;
            case "nue12":
                materialData.setNue12(number());
                break;
            case "g":
                materialData.setG(number());
                break;
            case "g13":
                materialData.setG13(number());
                break;
            case "g23":
                materialData.setG23(number());
                break;
            case "rho":
                materialData.setRho(number());
                break;
            case "alphatpar":
                materialData.setAlphaTPar(number());
                break;
            case "alphatnor":
                materialData.setAlphaTNor(number());
                break;
            case "betapar":
                materialData.setBetaPar(number());
                break;
            case "betanor":
                materialData.setBetaNor(number());
                break;
            case "rparten":
                materialData.setRParTen(number());
                break;
            case "rparcom":
                materialData.setRParCom(number());
                break;
            case "rnorten":
                materialData.setRNorTen(number());
                break;
            case "rnorcom":
                materialData.setRNorCom(number());
                break;
            case "rshear":
                materialData.setRShear(number());
                break;
            case "thickness":
                materialData.setThickness(number());
                break;
            case "fmc.muesp":
                materialData.setFMC_muesp(number());
                break;
            case "fmc.m":
                materialData.setFMC_m(number());
                break;
            case "puck.a0":
                materialData.setPuck_a0(number());
                break;
            case "puck.pspz":
                materialData.setPuck_pspz(number());
                break;
            case "puck.lambda_min":
                materialData.setPuck_lambda_min(number());
                break;
            case "puck.pspd":
                materialData.setPuck_pspd(number());
                break;
            case "tsai_wu.f12star":
                materialData.setTsaiWu_f12star(number());
                break;
            case "criterion":
                materialData.setCriterion(criterion());
                break;
            case "criterion_level":
                materialData.getCriteria().setLevel(level());
                break;
            case "criterion2":
                materialData.getCriteria().setSecond(criterion());
                break;
            case "criterion2_level":
                materialData.getCriteria().setSecondLevel(level());
                break;
            case "r13":
                materialData.getInterlaminarStrengths().put(Interlaminar.R13, number());
                break;
            case "r23":
                materialData.getInterlaminarStrengths().put(Interlaminar.R23, number());
                break;
            case "r33t":
                materialData.getInterlaminarStrengths().put(Interlaminar.R33T, number());
                break;
            case KEY_MATERIAL:
                DefaultMaterial material = new DefaultMaterial(UUID.randomUUID().toString(), required(materialData.getName(), ARG_NAME),
                        required(materialData.getEpar(), "Epar"), required(materialData.getEnor(), "Enor"), required(materialData.getNue12(), "nue12"),
                        required(materialData.getG(), "G"), required(materialData.getRho(), "rho"), false);
                objects.add(material);
                if (materialData.getG13() != null) {
                    material.setG13(materialData.getG13());
                }
                if (materialData.getG23() != null) {
                    material.setG23(materialData.getG23());
                }
                if (materialData.getAlphaTPar() != null) {
                    material.setAlphaTPar(materialData.getAlphaTPar());
                }
                if (materialData.getAlphaTNor() != null) {
                    material.setAlphaTNor(materialData.getAlphaTNor());
                }
                if (materialData.getBetaPar() != null) {
                    material.setBetaPar(materialData.getBetaPar());
                }
                if (materialData.getBetaNor() != null) {
                    material.setBetaNor(materialData.getBetaNor());
                }
                if (materialData.getRParTen() != null) {
                    material.setRParTen(materialData.getRParTen());
                }
                if (materialData.getRParCom() != null) {
                    material.setRParCom(materialData.getRParCom());
                }
                if (materialData.getRNorTen() != null) {
                    material.setRNorTen(materialData.getRNorTen());
                }
                if (materialData.getRNorCom() != null) {
                    material.setRNorCom(materialData.getRNorCom());
                }
                if (materialData.getRShear() != null) {
                    material.setRShear(materialData.getRShear());
                }
                if (materialData.getFMC_muesp() != null) {
                    material.putAdditionalValue("de.elamx.laminate.addFailureCriteria.FMC.muesp", materialData.getFMC_muesp());
                }
                if (materialData.getFMC_m() != null) {
                    material.putAdditionalValue("de.elamx.laminate.addFailureCriteria.FMC.m", materialData.getFMC_m());
                }
                if (materialData.getPuck_a0() != null) {
                    material.putAdditionalValue("de.elamx.laminate.failure.Puck.a0", materialData.getPuck_a0());
                }
                if (materialData.getPuck_pspz() != null) {
                    material.putAdditionalValue("de.elamx.laminate.failure.Puck.pspz", materialData.getPuck_pspz());
                }
                if (materialData.getPuck_lambda_min() != null) {
                    material.putAdditionalValue("de.elamx.laminate.failure.Puck.lambda_min", materialData.getPuck_lambda_min());
                }
                if (materialData.getPuck_pspd() != null) {
                    material.putAdditionalValue("de.elamx.laminate.failure.Puck.pspd", materialData.getPuck_pspd());
                }
                if (materialData.getTsaiWu_f12star() != null) {
                    material.putAdditionalValue("de.elamx.laminate.addFailureCriteria.TsaiWu.f12star", materialData.getTsaiWu_f12star());
                }
                materialData.getInterlaminarStrengths().forEach(material::putAdditionalValue);
                materialNames.put(materialData.getName().trim(), material);
                materialThicknesses.put(material, materialData.getThickness());
                materialCriteria.put(material, materialData.getCriterion());
                materialCriteriaData.put(material, materialData.getCriteria());

                if (materialDataBuckling != null) {
                    DefaultMaterial bMaterial = new DefaultMaterial(UUID.randomUUID().toString(), "", 0.0, 0.0, 0.0, 0.0, 0.0, false);
                    objects.add(bMaterial);
                    bMaterial = material.copyValues(bMaterial);
                    bMaterial.setName(materialDataBuckling.getName());
                    if (materialDataBuckling.getEpar() != null) {
                        bMaterial.setEpar(materialDataBuckling.getEpar());
                    }
                    if (materialDataBuckling.getEnor() != null) {
                        bMaterial.setEnor(materialDataBuckling.getEnor());
                    }
                    if (materialDataBuckling.getNue12() != null) {
                        bMaterial.setNue12(materialDataBuckling.getNue12());
                    }
                    if (materialDataBuckling.getG() != null) {
                        bMaterial.setG(materialDataBuckling.getG());
                    }
                    if (materialDataBuckling.getG13() != null) {
                        bMaterial.setG13(materialDataBuckling.getG13());
                    }
                    if (materialDataBuckling.getG23() != null) {
                        bMaterial.setG23(materialDataBuckling.getG23());
                    }
                    bucklingMaterials.put(material, bMaterial);
                    materialDataBuckling = null;
                }
                currentProcess = null;
                break;
            default:
                reportUnknown(qName);
                break;
        }
    }

    private void processLayer(String qName) throws SAXException {
        switch (qName) {
            case "thickness":
                layerData.setThickness(number());
                break;
            case "angle":
                layerData.setAngle(number());
                break;
            case "material":
                layerData.setMaterialName(text());
                break;
            case "criterion":
                layerData.setCriterion(criterion());
                break;
            case "criterion_level":
                layerData.getCriteria().setLevel(level());
                break;
            case "criterion2":
                layerData.getCriteria().setSecond(criterion());
                break;
            case "criterion2_level":
                layerData.getCriteria().setSecondLevel(level());
                break;
            case KEY_LAYER:
                DefaultMaterial material = materialNames.get(required(layerData.getMaterialName(), KEY_MATERIAL));
                if (material == null) {
                    throw error("ReducedInput.unknown", KEY_MATERIAL, layerData.getMaterialName());
                }
                if (bucklingMaterials.containsKey(material)) {
                    createBucklingLaminate = true;
                }
                double thickness;
                if (layerData.getThickness() != null) {
                    thickness = layerData.getThickness();
                } else {
                    thickness = required(materialThicknesses.get(material), "thickness");
                }
                Criterion criterion;
                if (layerData.getCriterion() != null) {
                    criterion = layerData.getCriterion();
                } else {
                    criterion = materialCriteria.get(material);
                }
                DataLayer layer = new DataLayer(UUID.randomUUID().toString(), layerData.getName(), material, required(layerData.getAngle(), "angle"), thickness);
                if (criterion != null) {
                    layer.setCriterion(criterion);
                }
                materialCriteriaData.get(material).applyTo(layer);
                layerData.getCriteria().applyTo(layer);
                laminate.addLayer(layer);
                currentProcess = null;
                break;
            default:
                reportUnknown(qName);
                break;
        }
    }

    private void processLoadCase(String qName) throws SAXException {
        switch (qName) {
            case "n_x":
                loadcase.setN_x(number());
                break;
            case "n_y":
                loadcase.setN_y(number());
                break;
            case "n_xy":
                loadcase.setN_xy(number());
                break;
            case "m_x":
                loadcase.setM_x(number());
                break;
            case "m_y":
                loadcase.setM_y(number());
                break;
            case "m_xy":
                loadcase.setM_xy(number());
                break;
            case "q_x":
                loadcase.setQ_x(number());
                break;
            case "q_y":
                loadcase.setQ_y(number());
                break;
            case "deltat":
                loadcase.setDelta_t(number());
                break;
            case "deltah":
                loadcase.setDelta_h(number());
                break;
            case "ul_factor":
                loadcase.setUl_factor(number());
                break;
            case "keephygrothermalconstant":
                loadcase.setKeepHygrothermalConstant(bool());
                break;
            case KEY_LOADCASE:
                loadCaseNames.put(required(loadcase.getName(), ARG_NAME).trim(), loadcase);
                currentProcess = null;
                break;
            default:
                reportUnknown(qName);
                break;
        }
    }

    private void processCalculation(String qName) throws SAXException {
        switch (qName) {
            case "loadcase":
                calculation.setLoadcase(text());
                break;
            case KEY_CALCULATION:
                CLT_Input inputData = new CLT_Input();
                LoadCaseData calculationCase = findLoadCase(calculation.getLoadcase());
                setLoads(inputData.getLoad(), calculationCase);
                inputData.setKeepHygrothermalConstant(calculationCase.isKeepHygrothermalConstant());
                inputData.setQ_x(calculationCase.getQ_x());
                inputData.setQ_y(calculationCase.getQ_y());
                boolean[] useStrains = {false, false, false, false, false, false};
                inputData.setUseStrains(useStrains);
                CalculationModuleData calcModuleData = new CalculationModuleData(laminate, inputData);
                calcModuleData.setName(calculation.getName());
                laminate.getLookup().add(calcModuleData);
                currentProcess = null;
                break;
            default:
                reportUnknown(qName);
                break;
        }
    }

    private void processBuckling(String qName) throws SAXException {
        switch (qName) {
            case "loadcase":
                buckling.setLoadcase(text());
                break;
            case "bcx":
                buckling.setBcx(integer());
                break;
            case "bcy":
                buckling.setBcy(integer());
                break;
            case "m":
                buckling.setM(integer());
                break;
            case "n":
                buckling.setN(integer());
                break;
            case "ansatz":
                buckling.setAnsatz(ansatz());
                break;
            case "length":
                buckling.setLength(number());
                break;
            case "width":
                buckling.setWidth(number());
                break;
            case KEY_BUCKLING:
                LoadCaseData lc = findLoadCase(buckling.getLoadcase());
                required(lc.getN_x(), "n_x");
                required(lc.getN_y(), "n_y");
                required(lc.getN_xy(), "n_xy");
                required(buckling.getLength(), "length");
                required(buckling.getWidth(), "width");
                required(buckling.getBcx(), "bcx");
                required(buckling.getBcy(), "bcy");
                required(buckling.getN(), "n");
                Laminat lam;
                if (bucklingLaminate != null) {
                    lam = bucklingLaminate;
                } else {
                    lam = laminate;
                }
                // Für Abwärtskompatibilität
                if (buckling.getM() == null) {
                    buckling.setM(buckling.getN());
                }
                BucklingInput inputData = new BucklingInput(buckling.getLength(), buckling.getWidth(), lc.getN_x(), lc.getN_y(), lc.getN_xy(), Lookup.getDefault().lookup(StandardDMatrixServiceImpl.class), buckling.getBcx(), buckling.getBcy(), buckling.getM(), buckling.getN());
                inputData.setAnsatz(buckling.getAnsatz());
                BucklingModuleData buckModuleData = new BucklingModuleData(lam, inputData);
                buckModuleData.setName(buckling.getName());
                lam.getLookup().add(buckModuleData);
                CLT_Laminate clt_lam = lam.getLookup().lookup(CLT_Laminate.class);
                if (clt_lam == null) {
                    clt_lam = new CLT_Laminate(lam);
                }
                if (! clt_lam.isSymmetric())  {
                    BucklingInput inputData_dTilde = new BucklingInput(buckling.getLength(), buckling.getWidth(), lc.getN_x(), lc.getN_y(), lc.getN_xy(), Lookup.getDefault().lookup(DtildeDMatrixServiceImpl.class), buckling.getBcx(), buckling.getBcy(), buckling.getM(), buckling.getN());
                    inputData_dTilde.setAnsatz(buckling.getAnsatz());
                    BucklingModuleData buckModuleData_dTilde = new BucklingModuleData(lam, inputData_dTilde);
                    buckModuleData_dTilde.setName(buckling.getName().concat(" Dtilde-option"));
                    lam.getLookup().add(buckModuleData_dTilde);
                }
                currentProcess = null;
                break;
            default:
                reportUnknown(qName);
                break;
        }
    }

    private void processLastPlyFailure(String qName) throws SAXException {
        switch (qName) {
            case "loadcase":
                lastPlyFailure.setLoadcase(text());
                break;
            case "degradationfactor":
                lastPlyFailure.setDegradationFactor(number());
                break;
            case "epsilon_crit":
                lastPlyFailure.setEpsilonCrit(number());
                break;
            case KEY_LASTPLYFAILURE:
                LastPlyFailureInput inputData = new LastPlyFailureInput();
                LoadCaseData lc = findLoadCase(lastPlyFailure.getLoadcase());
                setLoads(inputData.getLoad(), lc);
                inputData.setKeepHygrothermalConstant(lc.isKeepHygrothermalConstant());
                inputData.setDegradationFactor(required(lastPlyFailure.getDegradationFactor(), "degradationFactor"));
                inputData.setDegradeAllOnFibreFailure(lastPlyFailure.getDegradeAllOnFibreFailure());
                inputData.setEpsilon_crit(required(lastPlyFailure.getEpsilonCrit(), "epsilon_crit"));
                inputData.setJ_a((lc.getUl_factor() == null) ? 1.0 : lc.getUl_factor());                        
                LastPlyFailureModuleData lpfModuleData = new LastPlyFailureModuleData(laminate, inputData);
                lpfModuleData.setName(lastPlyFailure.getName());
                laminate.getLookup().add(lpfModuleData);
                currentProcess = null;
                break;
            default:
                reportUnknown(qName);
                break;
        }
    }

    private void initialize() {
        objects = new ArrayList<>();
        materialNames = new HashMap<>();
        loadCaseNames = new HashMap<>();
        materialThicknesses = new HashMap<>();
        materialCriteria = new HashMap<>();
        bucklingMaterials = new HashMap<>();
        criterionMap = new HashMap<>();

        currentProcess = null;
        currentSubProcess = null;

        criterionMap.clear();
        Lookup critLookup = Lookups.forPath("elamx/failurecriteria");
        for (Criterion c : critLookup.lookupAll(Criterion.class)) {
            criterionMap.put(c.getClass().getName(), c);
        }
    }
}
