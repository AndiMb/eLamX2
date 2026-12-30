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
package de.elamx.coupontestsui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import de.elamx.core.GlobalProperties;
import de.elamx.core.RawDataExportService;
import de.elamx.coupontests.StrengthBasis;
import de.elamx.coupontestsui.actions.CopyCouponTestAction;
import de.elamx.filesupport.LoadReport;
import de.elamx.laminate.DefaultMaterial;
import de.elamx.laminate.eLamXLookup;
import java.awt.Component;
import java.awt.Container;
import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringWriter;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormatSymbols;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import javax.swing.AbstractButton;
import javax.swing.JComboBox;
import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.openide.filesystems.FileUtil;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

/** Bedient das Fenster und prüft die Übernahme ins Material, Speichern, Laden und den Batchlauf. */
public class CouponTestWindowTest {

    private static final String VALUES = "137.4438 139.5395 150.89 141.4474 141.8203 151.8821 143.9245 132.9732 136.6419 "
            + "138.1723 148.7668 143.283 143.5429 141.7023 137.4732 152.338 144.1589 128.5218";

    private DefaultMaterial material;
    private CouponTestData data;

    @Before
    public void setUp() throws Exception {
        if (eLamXLookup.getDefault().getFileObject() == null) {
            // Ohne Projektdatei nimmt der Lookup nichts auf
            eLamXLookup.getDefault().setFileObject(FileUtil.createMemoryFileSystem().getRoot().createData("project", "txt"));
        }
        material = new DefaultMaterial(UUID.randomUUID().toString(), "CFK", 140000.0, 9000.0, 0.3, 4600.0, 1.6E-9, false);
        material.setRParTen(1500.0);
        material.setRNorTen(50.0);
        eLamXLookup.getDefault().add(material);
        data = new CouponTestData();
        data.setName("Quer; Zug");
        data.setText(VALUES);
        eLamXLookup.getDefault().add(data);
    }

    @After
    public void tearDown() throws Exception {
        EventQueue.invokeAndWait(eLamXLookup.getDefault()::clear);
        LoadReport.drain();
    }

    private static StrengthTarget target(DefaultMaterial material, String key) {
        return StrengthTarget.of(material).stream().filter(t -> t.key().equals(key)).findFirst().orElseThrow();
    }

    private TakeOver takeOver(DefaultMaterial from, String key, StrengthBasis basis, double factor) {
        return new TakeOver(data, from, target(from, key), basis, factor);
    }

    @Test
    public void takeOverReplacesTheStrengthInACopy() {
        DefaultMaterial copy = takeOver(material, "RNorTen", StrengthBasis.B, 0.8).apply();
        assertEquals(50.0, material.getRNorTen(), 0.0);
        assertEquals("CFK", material.getName());
        assertEquals(0.8 * 129.289783143, copy.getRNorTen(), 1.0E-6);
        assertEquals(1500.0, copy.getRParTen(), 0.0);
        assertTrue(copy.getName(), copy.getName().startsWith("CFK [") && copy.getName().contains("0"));
        assertTrue(eLamXLookup.getDefault().lookupAll(DefaultMaterial.class).contains(copy));
        // Noch einmal aus dem abgeminderten Material: Der Faktor wirkt nicht doppelt
        DefaultMaterial second = takeOver(copy, "RNorTen", StrengthBasis.A, 0.5).apply();
        assertEquals(0.5 * 120.354909894, second.getRNorTen(), 1.0E-6);
        assertEquals("RNorTen: A x 0.5", MaterialOrigin.get(second).basis());
        assertEquals("RNorTen: Quer, Zug, A 120.355 MPa x 0.5, n = 18", MaterialOrigin.get(second).source());
    }

    @Test
    public void unitIsConverted() {
        data.setText("20 21 22 20.5 21.5 20.7");
        data.setUnit("ksi");
        assertEquals(20.95 * 6.894757293168361, takeOver(material, "RParTen", StrengthBasis.MEAN, 1.0).getValue(), 1.0E-9);
        data.setUnit("kg/cm2");
        assertNotNull(data.getResult());
        assertNotNull(takeOver(material, "RParTen", StrengthBasis.MEAN, 1.0).getError());
    }

    @Test
    public void unusableValuesAreNotTakenOver() {
        for (double factor : new double[]{0.0, -0.5, 1.0001, Double.NaN}) {
            TakeOver wrong = takeOver(material, "RParTen", StrengthBasis.B, factor);
            assertNotNull(wrong.getError());
            assertThrows(IllegalStateException.class, wrong::apply);
        }
        data.setText("50 110 170");
        assertNotNull(takeOver(material, "RParTen", StrengthBasis.B, 1.0).getError());
        assertNull(takeOver(material, "RParTen", StrengthBasis.MEAN, 1.0).getError());
        data.setText("100 100 100");
        assertNotNull(takeOver(material, "RParTen", StrengthBasis.A, 1.0).getError());
        data.setText("100 100");
        assertNotNull(takeOver(material, "RParTen", StrengthBasis.MEAN, 1.0).getError());
        assertEquals(1, eLamXLookup.getDefault().lookupAll(DefaultMaterial.class).size());
    }

    /** In der Projektdatei ist der Punkt immer das Dezimalzeichen, auch wenn jeder Wert drei Nachkommastellen hat. */
    @Test
    public void nothingInTheProjectFileIsAmbiguous() throws Exception {
        String values = "137.412 139.503 150.891";
        GlobalProperties properties = GlobalProperties.getDefault();
        boolean before = properties.isUseENUS();
        Locale system = Locale.getDefault();
        try {
            // Ohne US-Format gilt das System, und das ist nicht überall deutsch
            Locale.setDefault(Locale.GERMANY);
            for (boolean english : new boolean[]{false, true}) {
                properties.useUSLocale(english);
                CouponTestData loaded = load(values);
                assertNull(loaded.getError(), loaded.getError());
                assertEquals(427.806 / 3.0, loaded.getResult().mean(), 1.0E-10);
                assertEquals(values, store(loaded).getElementsByTagName("values").item(0).getTextContent());
                // Nach dem Löschen eines Werts im Fenster bleibt die Liste lesbar
                loaded.setText(loaded.getText().replaceAll(" \\S+$", " 140"));
                assertNull(loaded.getError(), loaded.getError());

                // Eine getippte, noch mehrdeutige Liste darf durch Speichern und Laden nicht eindeutig werden
                CouponTestData typed = new CouponTestData();
                typed.setText(english ? "4,812 5,133 4,950" : "4.812 5.133 4.950");
                assertNotNull(typed.getError());
                eLamXLookup.getDefault().clear();
                new CouponLoadSaveHook().load(store(typed));
                CouponTestData again = eLamXLookup.getDefault().lookup(CouponTestData.class);
                assertEquals(typed.getText(), again.getText());
                assertEquals(typed.getError(), again.getError());
            }
        } finally {
            Locale.setDefault(system);
            properties.useUSLocale(before);
        }
    }

    /** Wer die Liste getippt hat, steht nicht in der Datei. Deshalb klärt auch das hier eingestellte Dezimalzeichen nichts, wie in der Web-Version. */
    @Test
    public void loadedListStaysAmbiguousInAnyLanguageUntilItIsEdited() throws Exception {
        // So schreibt sie die Web-Version
        String file = """
                <elamx><coupontests>
                    <coupontest name="a" unit="MPa" modifiedcv="false" astyped="true">
                        <values>4.812 5.133 4.950</values>
                    </coupontest>
                    <coupontest name="b" unit="MPa" modifiedcv="false" astyped="true">
                        <values>4,812 5,133 4,950</values>
                    </coupontest>
                    <coupontest name="c" unit="MPa" modifiedcv="false">
                        <values>4.812 5.133 4.95</values>
                    </coupontest>
                </coupontests></elamx>
                """;
        GlobalProperties properties = GlobalProperties.getDefault();
        boolean before = properties.isUseENUS();
        Locale system = Locale.getDefault();
        try {
            // Ohne US-Format gilt das System, und das ist nicht überall deutsch
            Locale.setDefault(Locale.GERMANY);
            for (boolean english : new boolean[]{false, true}) {
                properties.useUSLocale(english);
                eLamXLookup.getDefault().clear();
                new CouponLoadSaveHook().load(DocumentBuilderFactory.newInstance().newDocumentBuilder()
                        .parse(new ByteArrayInputStream(file.getBytes(StandardCharsets.UTF_8))).getDocumentElement());
                List<CouponTestData> all = new ArrayList<>(eLamXLookup.getDefault().lookupAll(CouponTestData.class));
                assertNull(all.get(2).getError(), all.get(2).getError());
                for (CouponTestData loaded : all.subList(0, 2)) {
                    String typed = loaded.getText();
                    assertNotNull(typed, loaded.getError());
                    // Nur die Liste selbst zählt als Bearbeitung
                    loaded.setUnit("ksi");
                    loaded.setModifiedCv(true);
                    assertNotNull(typed, loaded.getError());
                    assertNotNull(typed, loaded.copy().getError());
                    Element element = (Element) store(loaded.copy()).getElementsByTagName("coupontest").item(0);
                    assertEquals("true", element.getAttribute("astyped"));
                    assertEquals(typed, element.getElementsByTagName("values").item(0).getTextContent());

                    loaded.setText(typed + " ");
                    boolean own = typed.contains(".") == english;
                    assertEquals(typed, own, loaded.getError() == null);
                    element = (Element) store(loaded).getElementsByTagName("coupontest").item(0);
                    assertEquals(!own, element.hasAttribute("astyped"));
                    assertEquals(own ? "4.812 5.133 4.95" : typed, element.getElementsByTagName("values").item(0).getTextContent());
                }
            }
        } finally {
            Locale.setDefault(system);
            properties.useUSLocale(before);
        }
    }

    private static CouponTestData load(String values) throws Exception {
        CouponTestData data = new CouponTestData();
        data.setText("1.5 2.5 3.5");
        Element root = store(data);
        root.getElementsByTagName("values").item(0).setTextContent(values);
        eLamXLookup.getDefault().clear();
        new CouponLoadSaveHook().load(root);
        return eLamXLookup.getDefault().lookup(CouponTestData.class);
    }

    private static Element store(CouponTestData data) throws Exception {
        eLamXLookup.getDefault().clear();
        eLamXLookup.getDefault().add(data);
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element root = doc.createElement("elamx");
        new CouponLoadSaveHook().store(doc, root);
        return root;
    }

    @Test
    public void savesAndLoads() throws Exception {
        DefaultMaterial copy = takeOver(material, "RNorTen", StrengthBasis.B, 0.8).apply();
        data.setModifiedCv(true);
        CouponTestData invalid = new CouponTestData();
        invalid.setText(" 12,3 abc ");
        eLamXLookup.getDefault().add(invalid);
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element root = doc.createElement("elamx");
        Element list = doc.createElement("materials");
        Element element = doc.createElement("material");
        element.setAttribute("uuid", copy.getUUID());
        list.appendChild(element);
        root.appendChild(list);
        new CouponLoadSaveHook().store(doc, root);
        new CouponLoadSaveHook().store(doc, root);
        new MaterialOrigin().store(doc, root);
        assertEquals("RNorTen: B x 0.8", element.getAttribute("basis"));
        assertEquals(1, root.getElementsByTagName("coupontests").getLength());
        assertEquals(2, root.getElementsByTagName("coupontest").getLength());
        assertEquals(VALUES, root.getElementsByTagName("values").item(0).getTextContent());

        eLamXLookup.getDefault().clear();
        DefaultMaterial loaded = new DefaultMaterial(copy.getUUID(), copy.getName(), 1.0, 1.0, 0.3, 1.0, 0.0, false);
        loaded.setRNorTen(copy.getRNorTen());
        eLamXLookup.getDefault().add(loaded);
        new CouponLoadSaveHook().load(root);
        new MaterialOrigin().load(root);
        List<CouponTestData> all = new ArrayList<>(eLamXLookup.getDefault().lookupAll(CouponTestData.class));
        assertEquals(2, all.size());
        assertEquals("Quer; Zug", all.get(0).getName());
        assertTrue(all.get(0).isModifiedCv());
        assertEquals(data.getResult().aBasis(), all.get(0).getResult().aBasis(), 0.0);
        assertEquals("12,3 abc", all.get(1).getText());
        assertNotNull(all.get(1).getError());

        // Eine von Hand geänderte Festigkeit ist kein B-Wert mehr
        assertNotNull(MaterialOrigin.get(loaded));
        loaded.setRNorTen(200.0);
        new MaterialOrigin().store(doc, root);
        assertFalse(element.hasAttribute("basis") || element.hasAttribute("source"));

        // Ohne Versuchsreihen steht nichts in der Datei
        eLamXLookup.getDefault().clear();
        new CouponLoadSaveHook().store(doc, root);
        assertEquals(0, root.getElementsByTagName("coupontests").getLength());
    }

    @Test
    public void batchRunNamesWhatItCanNotEvaluate() {
        CouponTestData few = new CouponTestData();
        few.setName("Zwei");
        few.setText("1 2");
        eLamXLookup.getDefault().add(few);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        List<String> unsolved = new CouponBatchRunService().performBatchTasksAndOutput(new PrintStream(buffer, true, StandardCharsets.UTF_8), null, "");
        String text = buffer.toString(StandardCharsets.UTF_8);
        assertTrue(text, text.contains("TEST DATA EVALUATION") && text.contains("coupon.b_basis") && text.contains("129.28978"));
        assertEquals(1, unsolved.size());
        assertTrue(unsolved.get(0).startsWith("Zwei: "));
    }

    @Test
    public void windowFollowsTheInput() throws Exception {
        assumeTrue(!GraphicsEnvironment.isHeadless());
        EventQueue.invokeAndWait(() -> {
            CouponTestTopComponent window = new CouponTestTopComponent(data);
            JTable basis = (JTable) find(window, "basis");
            assertEquals(3, basis.getRowCount());
            assertTrue(basis.getValueAt(1, 2).toString().contains("129"));
            RawDataExportService export = window.getLookup().lookup(RawDataExportService.class);
            StringWriter writer = new StringWriter();
            try {
                export.export(writer);
            } catch (java.io.IOException ex) {
                throw new AssertionError(ex);
            }
            assertTrue(writer.toString().contains("coupon.osl"));
            AbstractButton takeOver = (AbstractButton) find(window, "takeover");
            assertTrue(takeOver.isEnabled());

            ((AbstractButton) find(window, "modified")).doClick();
            assertTrue(basis.getValueAt(1, 2).toString().contains("124"));
            ((JTextArea) find(window, "values")).setText("100; 101");
            assertEquals(0, basis.getRowCount());
            assertFalse(takeOver.isEnabled());
            assertNull(window.getLookup().lookup(RawDataExportService.class));
            assertTrue(find(window, "notes").isVisible());
            ((JTextArea) find(window, "values")).setText("100; 101; 103");
            assertEquals(3, basis.getRowCount());
            assertNotNull(window.getLookup().lookup(RawDataExportService.class));
            window.componentClosed();
        });
    }

    @Test
    public void dialogOffersMaterialsAndStrengths() throws Exception {
        assumeTrue(!GraphicsEnvironment.isHeadless());
        EventQueue.invokeAndWait(() -> {
            TakeOverPanel panel = new TakeOverPanel(data);
            JComboBox<?> targets = (JComboBox<?>) find(panel, "target");
            assertTrue(targets.getItemCount() >= 5);
            targets.setSelectedIndex(2);
            TakeOver takeOver = panel.getTakeOver();
            assertEquals("RNorTen", takeOver.target().key());
            assertEquals(StrengthBasis.B, takeOver.basis());
            assertEquals(1.0, takeOver.factor(), 0.0);
            assertNull(takeOver.getError());
            eLamXLookup.getDefault().remove(material);
            assertNotNull(new TakeOverPanel(data).getTakeOver().getError());
        });
    }

    /** Das Feld las nur den Anfang des Textes: „1.000“ und „0,9x“ galten bei deutschem Format als 1 und 0,9. */
    @Test
    public void factorIsAWholeNumber() throws Exception {
        char decimal = new DecimalFormatSymbols(GlobalProperties.getDefault().getActualLocale()).getDecimalSeparator();
        EventQueue.invokeAndWait(() -> {
            JSpinner factor = (JSpinner) find(new TakeOverPanel(data), "factor");
            JFormattedTextField field = ((JSpinner.DefaultEditor) factor.getEditor()).getTextField();
            for (String text : new String[]{"0#9", "1#000", "0#125", "0" + decimal + "9x"}) {
                field.setText(text.replace('#', decimal == ',' ? '.' : ','));
                assertThrows(text, ParseException.class, factor::commitEdit);
                assertEquals(1.0, factor.getValue());
            }
            field.setText("0" + decimal + "875");
            try {
                factor.commitEdit();
            } catch (ParseException ex) {
                throw new AssertionError(ex);
            }
            assertEquals(0.875, factor.getValue());
        });
    }

    @Test
    public void copyIsIndependent() {
        new CopyCouponTestAction(List.of(data)).actionPerformed(null);
        CouponTestData copy = eLamXLookup.getDefault().lookupAll(CouponTestData.class).stream().filter(d -> d != data).findFirst().orElseThrow();
        assertEquals(data.getResult().bBasis(), copy.getResult().bBasis(), 0.0);
        copy.setText("1 2 3");
        assertEquals(VALUES, data.getText());
    }

    private static Component find(Container parent, String name) {
        for (Component child : parent.getComponents()) {
            if (name.equals(child.getName())) {
                return child;
            }
            Component found = child instanceof Container container ? find(container, name) : null;
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    /** 0,0499 verwirft die Normalverteilung und steht nicht als 0,050 da. */
    @Test
    public void significanceIsNeverRoundedOntoItsLimit() {
        assertTrue(CouponResultPanel.describe(0.0499).replace(',', '.').contains("0.0499"));
        assertTrue(CouponResultPanel.describe(0.0501).replace(',', '.').contains("0.0501"));
    }
}
