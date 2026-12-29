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
package de.elamx.actions;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.Test;

/**
 * Prüft die Aktionen aller Module im Quelltext: Die ID ist der volle Name der
 * Klasse, und jede mit forID gesuchte Aktion gibt es.
 */
public class ActionRegistrationTest {

    private static final Pattern PACKAGE = Pattern.compile("(?m)^package ([\\w.]+);");
    private static final Pattern ACTION = Pattern.compile("@ActionID\\(([^)]*)\\)");
    private static final Pattern CATEGORY = Pattern.compile("category\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern ID = Pattern.compile("\\bid\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern FOR_ID = Pattern.compile("Actions\\.forID\\(\\s*\"([^\"]+)\",\\s*\"([^\"]+)\"\\s*\\)");

    @Test
    public void idsMatchTheClasses() throws IOException {
        List<String> wrong = new ArrayList<>();
        Set<String> registered = new HashSet<>();
        Set<String> used = new HashSet<>();
        for (Path file : sources()) {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            Matcher action = ACTION.matcher(text);
            while (action.find()) {
                String id = find(ID, action.group(1));
                String name = find(PACKAGE, text) + "." + file.getFileName().toString().replace(".java", "");
                registered.add(find(CATEGORY, action.group(1)) + " " + id);
                if (!name.equals(id)) {
                    wrong.add(id + " in " + name);
                }
            }
            Matcher forId = FOR_ID.matcher(text);
            while (forId.find()) {
                used.add(forId.group(1) + " " + forId.group(2));
            }
        }
        assertTrue(registered.size() > 50);
        assertTrue(used.size() > 5);
        assertEquals(Collections.emptyList(), wrong);
        used.removeAll(registered);
        assertEquals(Collections.emptySet(), used);
    }

    private static List<Path> sources() throws IOException {
        List<Path> sources = new ArrayList<>();
        for (File module : suite().listFiles()) {
            Path src = module.toPath().resolve("src");
            if (Files.isDirectory(src)) {
                try (Stream<Path> files = Files.walk(src)) {
                    sources.addAll(files.filter(file -> file.toString().endsWith(".java")).collect(Collectors.toList()));
                }
            }
        }
        return sources;
    }

    private static File suite() {
        File dir = new File("").getAbsoluteFile();
        while (!new File(dir, "GlobalActions/src").isDirectory()) {
            dir = dir.getParentFile();
        }
        return dir;
    }

    private static String find(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1) : null;
    }
}
