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
package de.elamx.core;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.util.UUID;
import org.openide.DialogDisplayer;
import org.openide.NotifyDescriptor;
import org.openide.util.NbBundle;

/** Schreibt Dateien so, dass bei einem Fehler die vorhandene Datei erhalten bleibt. */
public final class FileOutput {

    /** Schreibt den Inhalt einer Datei. */
    @FunctionalInterface
    public interface Content<T> {

        void writeTo(T target) throws IOException;
    }

    private FileOutput() {
    }

    /** Fragt nach, bevor eine vorhandene Datei ersetzt wird. */
    public static boolean confirmOverwrite(File file) {
        if (!file.exists()) {
            return true;
        }
        Object answer = DialogDisplayer.getDefault().notify(new NotifyDescriptor.Confirmation(
                NbBundle.getMessage(FileOutput.class, "FileOutput.overwrite", file.getName()),
                NotifyDescriptor.YES_NO_OPTION, NotifyDescriptor.WARNING_MESSAGE));
        return NotifyDescriptor.YES_OPTION.equals(answer);
    }

    /** Schreibt eine Textdatei in UTF-8. */
    public static void writeText(File file, Content<? super Writer> content) throws IOException {
        writeFile(file, side -> {
            try (BufferedWriter writer = Files.newBufferedWriter(side.toPath(), StandardCharsets.UTF_8)) {
                content.writeTo(writer);
            }
        });
    }

    /**
     * Lässt eine Datei im gleichen Ordner schreiben und setzt sie erst nach
     * Erfolg an die Stelle von {@code file}.
     */
    public static void writeFile(File file, Content<? super File> content) throws IOException {
        Path target = file.getAbsoluteFile().toPath();
        if (Files.exists(target)) {
            // Ein Verweis soll bestehen bleiben, ersetzt wird die Datei dahinter
            target = target.toRealPath();
        }
        // createTempFile würde die Datei unter Linux und macOS für andere sperren
        Path side = Files.createFile(target.resolveSibling(".elamx" + UUID.randomUUID() + ".tmp"));
        try {
            content.writeTo(side.toFile());
            if (Files.exists(target) && Files.getFileAttributeView(target, PosixFileAttributeView.class) != null) {
                Files.setPosixFilePermissions(side, Files.getPosixFilePermissions(target));
            }
            move(side, target);
        } finally {
            Files.deleteIfExists(side);
        }
    }

    private static void move(Path side, Path target) throws IOException {
        try {
            Files.move(side, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(side, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
