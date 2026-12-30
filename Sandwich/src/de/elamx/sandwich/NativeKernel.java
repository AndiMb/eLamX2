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
package de.elamx.sandwich;

import java.io.File;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.VarHandle;
import java.net.URI;
import java.net.URL;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Aufruf des FE-Kerns. Er ist in Rust geschrieben und liegt je Betriebssystem als Bibliothek bei, Quellen in {@code kernel}. */
final class NativeKernel {

    private static final Logger LOG = Logger.getLogger(NativeKernel.class.getName());
    /** Wie in {@code lib.rs} */
    private static final int INTERFACE_VERSION = 1;
    /** Ordner mit den Bibliotheken für Tests, dort gibt es keine Installation */
    private static final String DIRECTORY_PROPERTY = "elamx.sandwich.kernel";
    private static final VarHandle CANCEL = ValueLayout.JAVA_INT.varHandle();

    private final MethodHandle solve;
    private final MethodHandle length;
    private final MethodHandle copy;
    private final MethodHandle free;

    private static final class Holder {
        /** {@code null}, wenn die Bibliothek fehlt oder nicht passt */
        static final NativeKernel INSTANCE = load();
    }

    /** @throws KernelException wenn die Bibliothek fehlt */
    static NativeKernel get() {
        if (Holder.INSTANCE == null) {
            throw new KernelException(KernelException.Reason.MISSING);
        }
        return Holder.INSTANCE;
    }

    static boolean isAvailable() {
        return Holder.INSTANCE != null;
    }

    private static NativeKernel load() {
        try {
            File file = findLibrary();
            if (file == null) {
                LOG.log(Level.WARNING, "Kein FE-Kern für {0}", platform());
                return null;
            }
            return new NativeKernel(file);
        } catch (RuntimeException | LinkageError ex) {
            LOG.log(Level.WARNING, "FE-Kern nicht geladen", ex);
            return null;
        }
    }

    private static String platform() {
        String os = System.getProperty("os.name").toLowerCase(Locale.ROOT);
        String system = os.startsWith("windows") ? "windows" : os.startsWith("mac") ? "macos" : "linux";
        String arch = System.getProperty("os.arch").toLowerCase(Locale.ROOT);
        return system + (arch.equals("aarch64") ? "-arm64" : "-x64");
    }

    private static File findLibrary() {
        String name = platform() + "/" + System.mapLibraryName("elamx_sandwich");
        String directory = System.getProperty(DIRECTORY_PROPERTY);
        if (directory != null) {
            File file = new File(directory, name);
            return file.isFile() ? file : null;
        }
        return findNextTo(NativeKernel.class.getProtectionDomain().getCodeSource().getLocation(), name);
    }

    /**
     * Sucht neben dem geladenen Modul. {@code InstalledFileLocator} bevorzugte
     * den Benutzerordner, auch wenn dort nach einem Update im Programm eine
     * ältere Bibliothek liegt als in einer später installierten Version.
     *
     * @param module Adresse der JAR-Datei, von NetBeans in der Form {@code jar:file:...!/}
     */
    static File findNextTo(URL module, String name) {
        String address = module.toExternalForm().replaceFirst("^jar:", "").replaceFirst("!/$", "");
        File file = new File(Path.of(URI.create(address)).toFile().getParentFile(), "lib/" + name);
        return file.isFile() ? file : null;
    }

    @SuppressWarnings("restricted")
    private NativeKernel(File file) {
        SymbolLookup library = SymbolLookup.libraryLookup(file.toPath(), Arena.global());
        Linker linker = Linker.nativeLinker();
        MethodHandle version = linker.downcallHandle(library.findOrThrow("sandwich_interface_version"), FunctionDescriptor.of(ValueLayout.JAVA_INT));
        int found = (int) call(version);
        if (found != INTERFACE_VERSION) {
            throw new IllegalStateException(file + ": Schnittstelle " + found + " statt " + INTERFACE_VERSION);
        }
        solve = linker.downcallHandle(library.findOrThrow("sandwich_solve"), FunctionDescriptor.of(ValueLayout.JAVA_INT,
                ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.ADDRESS));
        length = linker.downcallHandle(library.findOrThrow("sandwich_length"), FunctionDescriptor.of(ValueLayout.JAVA_LONG, ValueLayout.ADDRESS, ValueLayout.JAVA_INT));
        copy = linker.downcallHandle(library.findOrThrow("sandwich_copy"), FunctionDescriptor.ofVoid(ValueLayout.ADDRESS, ValueLayout.JAVA_INT, ValueLayout.ADDRESS));
        free = linker.downcallHandle(library.findOrThrow("sandwich_free"), FunctionDescriptor.ofVoid(ValueLayout.ADDRESS));
    }

    private static Object call(MethodHandle handle, Object... arguments) {
        try {
            return handle.invokeWithArguments(arguments);
        } catch (RuntimeException | Error ex) {
            throw ex;
        } catch (Throwable ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * Rechnet. Wird der Thread unterbrochen, bricht auch der Kern ab.
     *
     * @throws KernelException ohne Lösung
     * @throws CancellationException nach dem Abbrechen
     */
    KernelOutput solve(KernelInput input) {
        // Der native Aufruf bemerkt keine Unterbrechung, deshalb rechnet ein eigener Thread
        try (Arena arena = Arena.ofShared()) {
            MemorySegment cancel = arena.allocate(ValueLayout.JAVA_INT);
            CompletableFuture<KernelOutput> result = new CompletableFuture<>();
            Thread.ofPlatform().daemon().name("eLamX Sandwich").start(() -> {
                try {
                    result.complete(solve(input, arena, cancel));
                } catch (Throwable ex) {
                    result.completeExceptionally(ex);
                }
            });
            return await(result, cancel);
        }
    }

    private static KernelOutput await(CompletableFuture<KernelOutput> result, MemorySegment cancel) {
        boolean interrupted = false;
        try {
            // Auch nach dem Abbrechen warten: Der Kern liest noch aus dem Speicher
            while (true) {
                try {
                    return result.get();
                } catch (InterruptedException ex) {
                    interrupted = true;
                    CANCEL.setVolatile(cancel, 0L, 1);
                }
            }
        } catch (ExecutionException ex) {
            if (ex.getCause() instanceof KernelException kernel && kernel.getReason() == KernelException.Reason.CANCELLED) {
                throw new CancellationException();
            }
            if (ex.getCause() instanceof RuntimeException cause) {
                throw cause;
            }
            throw new IllegalStateException(ex.getCause());
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private KernelOutput solve(KernelInput input, Arena arena, MemorySegment cancel) {
        int[] integers = input.integers();
        double[] doubles = input.doubles();
        MemorySegment pointer = arena.allocate(ValueLayout.ADDRESS);
        int code = (int) call(solve, arena.allocateFrom(ValueLayout.JAVA_INT, integers), (long) integers.length,
                arena.allocateFrom(ValueLayout.JAVA_DOUBLE, doubles), (long) doubles.length, cancel, pointer);
        if (code != 0) {
            throw new KernelException(KernelException.Reason.of(code));
        }
        MemorySegment solution = pointer.get(ValueLayout.ADDRESS, 0L);
        try {
            double[][] fields = new double[KernelOutput.FIELDS][];
            for (int field = 0; field < fields.length; field++) {
                long size = (long) call(length, solution, field);
                try (Arena local = Arena.ofConfined()) {
                    MemorySegment target = local.allocate(ValueLayout.JAVA_DOUBLE, Math.max(1L, size));
                    call(copy, solution, field, target);
                    fields[field] = target.asSlice(0L, size * Double.BYTES).toArray(ValueLayout.JAVA_DOUBLE);
                }
            }
            return new KernelOutput(fields[0], fields[1], fields[2], fields[3], fields[4], fields[5]);
        } finally {
            call(free, solution);
        }
    }
}
