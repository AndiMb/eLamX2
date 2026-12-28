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
package de.elamx.utilities;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.junit.Test;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import static org.junit.Assert.assertEquals;

public class SecureXmlTest {

    private static final String PLAIN = "<elamx version=\"1\"><name>M&amp;M</name></elamx>";

    private static String withExternalEntity() throws Exception {
        File file = File.createTempFile("securexml", ".txt");
        file.deleteOnExit();
        Files.write(file.toPath(), "content".getBytes(StandardCharsets.UTF_8));
        return "<!DOCTYPE elamx [<!ENTITY e SYSTEM \"" + file.toURI() + "\">]><elamx><name>&e;</name></elamx>";
    }

    @Test
    public void parsesPlainFile() throws Exception {
        assertEquals("M&M", SecureXml.parse(new InputSource(new StringReader(PLAIN))).getDocumentElement().getTextContent());
        SecureXml.newSAXParser().parse(new ByteArrayInputStream(PLAIN.getBytes(StandardCharsets.UTF_8)), new DefaultHandler());
    }

    @Test(expected = SAXException.class)
    public void documentParserRejectsExternalEntity() throws Exception {
        SecureXml.parse(new InputSource(new StringReader(withExternalEntity())));
    }

    @Test(expected = SAXException.class)
    public void saxParserRejectsExternalEntity() throws Exception {
        SecureXml.newSAXParser().parse(new ByteArrayInputStream(withExternalEntity().getBytes(StandardCharsets.UTF_8)), new DefaultHandler());
    }
}
