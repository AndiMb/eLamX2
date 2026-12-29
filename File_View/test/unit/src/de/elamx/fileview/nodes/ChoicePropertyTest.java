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
package de.elamx.fileview.nodes;

import static org.junit.Assert.assertEquals;

import java.beans.PropertyEditor;
import java.util.List;
import org.junit.Test;

public class ChoicePropertyTest {

    private String value = "b";

    private final ChoiceProperty<String> property = new ChoiceProperty<>("p", String.class, "P", "",
            () -> value, v -> value = v, () -> List.of("b", "C", "a"), s -> s.isEmpty() ? null : s, "nichts");

    private String shown() {
        PropertyEditor editor = property.getPropertyEditor();
        editor.setValue(property.getValue());
        return editor.getAsText();
    }

    @Test
    public void offersTheChoicesSortedByName() {
        assertEquals(List.of("a", "b", "C"), property.sortedChoices());
    }

    @Test
    public void readsAndWritesTheModel() {
        assertEquals("b", shown());
        property.setValue("a");
        assertEquals("a", value);
        assertEquals("a", shown());
    }

    @Test
    public void showsATextWithoutValueOrName() {
        value = null;
        assertEquals("nichts", shown());
        value = "";
        assertEquals("nichts", shown());
    }
}
