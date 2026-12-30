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
package de.elamx.clt.cutoutui;

import de.elamx.clt.cutout.CutoutResult;
import de.elamx.clt.cutout.NotchResult;
import de.elamx.core.FormPanel;
import de.elamx.core.GlobalProperties;
import de.elamx.core.NotesLabel;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import org.openide.util.NbBundle;

/** Kerbfestigkeit; nur zu sehen, wenn sie verlangt ist. */
final class NotchResultPanel extends FormPanel implements PropertyChangeListener {

    private final CutoutModuleData data;
    private final JLabel reserve = createValueLabel();
    private final JLabel strength = createValueLabel();
    private final JLabel ratio = createValueLabel();
    private final JLabel kt = createValueLabel();
    private final JLabel width = createValueLabel();
    private final NotesLabel notes = new NotesLabel(215);

    NotchResultPanel(CutoutModuleData data) {
        this.data = data;
        setBorder(BorderFactory.createTitledBorder(NbBundle.getMessage(NotchResultPanel.class, "NotchPanel.title")));
        add("reserve", reserve);
        add("strength", strength);
        add("ratio", ratio);
        add("kt", kt);
        add("width", width);
        addWide(notes);
        arrange();
        data.addPropertyChangeListener(CutoutModuleData.PROP_RESULT, this);
        propertyChange(null);
    }

    private void add(String key, JLabel value) {
        JLabel label = new JLabel(NbBundle.getMessage(NotchResultPanel.class, "NotchResultPanel." + key));
        label.setToolTipText(NbBundle.getMessage(NotchResultPanel.class, "NotchResultPanel." + key + ".tip"));
        value.setName(key);
        addWideRow(label, value);
    }

    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        CutoutResult result = data.getResult();
        NotchResult notch = result == null ? null : result.getNotch();
        setVisible(notch != null);
        if (notch != null) {
            set(reserve, GlobalProperties.FORMAT_RESERVE_FACTOR, notch.reserveFactor());
            set(strength, GlobalProperties.FORMAT_STRESS, notch.strength());
            set(ratio, GlobalProperties.FORMAT_DOUBLE, notch.ratio());
            set(kt, GlobalProperties.FORMAT_DOUBLE, notch.kt());
            set(width, GlobalProperties.FORMAT_DOUBLE, notch.widthFactor());
        }
        notes.show(notch == null ? List.of() : notch.raw().notes());
    }

    private static void set(JLabel label, String format, double value) {
        label.setText(Double.isNaN(value) ? "–" : GlobalProperties.getDefault().getFormat(format).format(value));
    }

    void cleanup() {
        data.removePropertyChangeListener(CutoutModuleData.PROP_RESULT, this);
    }
}
