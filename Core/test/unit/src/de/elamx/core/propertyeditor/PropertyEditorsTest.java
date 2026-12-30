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
package de.elamx.core.propertyeditor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import de.elamx.core.ELamXDecimalFormat;
import de.elamx.core.GlobalProperties;
import java.beans.PropertyEditor;
import java.text.ParseException;
import java.util.Locale;
import javax.swing.JFormattedTextField;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class PropertyEditorsTest {

    private Locale locale;

    @Before
    public void useGermanFormat() {
        locale = Locale.getDefault();
        Locale.setDefault(Locale.GERMANY);
        GlobalProperties.getDefault().useUSLocale(false);
    }

    @After
    public void restoreFormat() {
        Locale.setDefault(locale);
        GlobalProperties.getDefault().useUSLocale(false);
    }

    private static PropertyEditor[] doubleEditors() {
        return new PropertyEditor[]{new AnglePropertyEditorSupport(), new DensityPropertyEditorSupport(),
            new DoublePropertyEditorSupport(), new ForcePropertyEditorSupport(), new HygrothermCoeffPropertyEditorSupport(),
            new MoisturePropertyEditorSupport(), new PoissonRatioPropertyEditorSupport(), new PositionPropertyEditorSupport(),
            new StrainPropertyEditorSupport(), new TemperaturPropertyEditorSupport(), new ThicknessPropertyEditorSupport(),
            new YieldStressPropertyEditorSupport(), new YoungsModulusPropertyEditorSupport()};
    }

    @Test
    public void unreadableTextKeepsTheValue() {
        for (PropertyEditor editor : doubleEditors()) {
            editor.setValue(7.0);
            for (String text : new String[]{"0.35", "1.7E-9", "141000.5", "abc", ""}) {
                assertThrows(editor.getClass() + ": " + text, IllegalArgumentException.class, () -> editor.setAsText(text));
                assertEquals(7.0, editor.getValue());
            }
            editor.setAsText("1,7e-9");
            assertEquals(1.7E-9, editor.getValue());
            editor.setAsText("12");
            assertEquals(12.0, editor.getValue());
            editor.setValue(null);
            assertFalse(editor.getAsText().isEmpty());
            editor.setValue(-0.0);
            assertFalse(editor.getAsText().startsWith("-"));
        }
    }

    @Test
    public void doubleEditorLeavesTheSharedFormatAlone() {
        ELamXDecimalFormat shared = GlobalProperties.getDefault().getFormat(GlobalProperties.FORMAT_DOUBLE);
        shared.setGroupingUsed(true);
        try {
            DoublePropertyEditorSupport editor = new DoublePropertyEditorSupport();
            editor.setValue(12345.5);
            assertEquals("12345,5", editor.getAsText());
            assertTrue(shared.isGroupingUsed());
            editor.setValue(0.001);
            assertEquals("1,0E-3", editor.getAsText());
        } finally {
            shared.setGroupingUsed(false);
        }
    }

    @Test
    public void fiberVolumeFractionIsReadInPercent() {
        FiberVolumeFractionPropertyEditorSupport editor = new FiberVolumeFractionPropertyEditorSupport();
        for (String text : new String[]{"60", "60%", "60 %", "60\u00a0%", " 60,0 % "}) {
            editor.setAsText(text);
            assertEquals(text, 0.6, editor.getValue());
        }
        editor.setAsText("62,5 %");
        assertEquals(0.625, editor.getValue());
        assertEquals("62,5\u00a0%", editor.getAsText());
        assertThrows(IllegalArgumentException.class, () -> editor.setAsText("62.5"));
        assertEquals(0.625, editor.getValue());

        GlobalProperties.getDefault().useUSLocale(true);
        FiberVolumeFractionPropertyEditorSupport english = new FiberVolumeFractionPropertyEditorSupport();
        english.setAsText("62.5");
        assertEquals("62.5%", english.getAsText());
    }

    @Test
    public void integersAreWholeNumbers() {
        IntegerPropertyEditorSupport editor = new IntegerPropertyEditorSupport();
        editor.setAsText("12");
        assertEquals(12, editor.getValue());
        assertEquals("12", editor.getAsText());
        for (String text : new String[]{"1,5", "1.5", "12x", "99999999999"}) {
            assertThrows(text, IllegalArgumentException.class, () -> editor.setAsText(text));
        }
        assertEquals(12, editor.getValue());
    }

    @Test
    public void floatsFollowTheChosenLocale() {
        GlobalProperties.getDefault().useUSLocale(true);
        FloatSpinnerPropertyEditorSupport editor = new FloatSpinnerPropertyEditorSupport(new SpinnerNumberModel(1, 0, 10, 1)) {
        };
        editor.setAsText("1.5");
        assertEquals(1.5f, editor.getValue());
        assertEquals("1.5", editor.getAsText());
        assertThrows(IllegalArgumentException.class, () -> editor.setAsText("1,5"));
    }

    /** Das Drehfeld in der Eigenschaftstabelle las „1.5“ bei deutschem Format als 15. */
    @Test
    public void spinnerInTheTableReadsWholeNumbersOnly() throws Exception {
        for (boolean english : new boolean[]{false, true}) {
            GlobalProperties.getDefault().useUSLocale(english);
            JSpinner spinner = (JSpinner) new IntegerSpinnerPropertyEditorSupport(new SpinnerNumberModel(10, 1, 20, 1)).getInplaceEditor().getComponent();
            JFormattedTextField field = ((JSpinner.DefaultEditor) spinner.getEditor()).getTextField();
            for (String text : new String[]{"1.5", "1,5", "1.000", "1,000", "0.012", "0,012"}) {
                field.setText(text);
                assertThrows(text, ParseException.class, spinner::commitEdit);
                assertEquals(10, spinner.getValue());
            }
            field.setText("12");
            spinner.commitEdit();
            assertEquals(12, spinner.getValue());
        }
    }
}
