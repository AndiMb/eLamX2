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
package de.elamx.batchrun;

import de.elamx.core.BatchOutputWriter;
import de.elamx.filesupport.LoadReport;
import de.elamx.filesupport.ProjectOpener;
import de.elamx.hdf5.HDF5Writer;
import de.elamx.reducedinput.ReducedInputHandler;
import de.elamx.core.BatchRunService;
import de.elamx.core.GeneralOutputWriterService;
import de.elamx.core.HDF5OutputWriterService;
import de.elamx.core.ProjectBatchRunService;
import de.elamx.filesupport.NewFileCreator;
import de.elamx.laminate.Laminat;
import de.elamx.laminate.Material;
import de.elamx.laminate.eLamXLookup;
import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.netbeans.api.sendopts.CommandException;
import org.netbeans.spi.sendopts.Env;
import org.netbeans.spi.sendopts.Option;
import org.netbeans.spi.sendopts.OptionProcessor;
import org.openide.*;
import org.openide.filesystems.FileUtil;
import org.openide.util.Lookup;
import org.openide.util.NbBundle;
import org.openide.util.lookup.ServiceProvider;

/**
 *
 * @author Andreas Hauffe
 */
@ServiceProvider(service = OptionProcessor.class)
public class eLamXOptionProcessor extends OptionProcessor {

    private static final int BUFFER_SIZE = 1 << 16;

    private final Option inputOption = Option.requiredArgument('i', "input");
    private final Option outputOption = Option.optionalArgument('o', "output");
    private final Option outputTypeOption = Option.optionalArgument('t', "outputtype");
    private final Option reducedInputOption = Option.optionalArgument('b', "reducedinput");
    private final Option hdf5OutputOption = Option.optionalArgument('h', "hdf5output");

    @Override
    protected Set<Option> getOptions() {
        Set<Option> set = new HashSet<>();
        set.add(inputOption);
        set.add(outputOption);
        set.add(outputTypeOption);
        set.add(reducedInputOption);
        set.add(hdf5OutputOption);
        return set;
    }

    /**
     * Verarbeiten der Befehlszeile
     *
     * @param env Umgebung
     * @param maps Optionen
     * @throws CommandException wenn etwas nicht gelesen, berechnet oder
     * geschrieben werden konnte
     */
    @Override
    protected void process(Env env, Map<Option, String[]> maps) throws CommandException {
        /*
        Läuft eLamX schon mit demselben Benutzerverzeichnis, reicht NetBeans den
        Aufruf dorthin weiter. Die Ausgabe geht dann über eine Verbindung statt
        auf die Konsole. Das Projekt in der Oberfläche darf nicht ersetzt werden.
         */
        if (env.getOutputStream() != System.out && !GraphicsEnvironment.isHeadless()) {
            throw error("Batch.alreadyRunning");
        }
        try {
            run(env, maps);
        } catch (IOException ex) {
            Logger.getLogger(eLamXOptionProcessor.class.getName()).log(Level.INFO, null, ex);
            throw error("Batch.failed", ex.getLocalizedMessage());
        } catch (RuntimeException ex) {
            Logger.getLogger(eLamXOptionProcessor.class.getName()).log(Level.SEVERE, null, ex);
            throw error("Batch.failed", ex);
        } finally {
            /*
            Falls sich Änderungen hinsichtlich des Inputs und somit in der 
            eLamX-Datei ergeben haben sollten, diese ignorieren und des Änderungs-
            status auf false setzen. Aktuell muss eine Änderung des Inputs ein
            Fehler sein. Da die Datei nicht modifiziert werden sollte.
             */
            clearModified();
        }

        // Beenden von eLamX
        LifecycleManager.getDefault().exit();
    }

    /**
     * Die Kennzeichnung ändert sich nur im Swing-Thread. Ohne darauf zu warten,
     * könnte das Projekt beim Beenden noch als geändert gelten. eLamX fragt dann
     * nach und beendet sich im Batchlauf nie.
     */
    private static void clearModified() {
        Runnable clear = () -> eLamXLookup.getDefault().setModified(false);
        if (EventQueue.isDispatchThread()) {
            clear.run();
            return;
        }
        try {
            EventQueue.invokeAndWait(clear);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (InvocationTargetException ex) {
            Logger.getLogger(eLamXOptionProcessor.class.getName()).log(Level.WARNING, null, ex);
        }
    }

    /** Die Meldung schreibt NetBeans auf die Fehlerausgabe. */
    private static CommandException error(String key, Object... parameters) {
        String message = NbBundle.getMessage(eLamXOptionProcessor.class, key, parameters);
        return new CommandException(1, message);
    }

    /** @return Wert der Option, {@code null}, wenn sie nicht angegeben ist */
    private static String getValue(Map<Option, String[]> maps, Option option, String name) throws IOException {
        if (!maps.containsKey(option)) {
            return null;
        }
        String[] values = maps.get(option);
        if (values == null || values.length == 0 || values[0].isEmpty()) {
            throw new IOException(NbBundle.getMessage(eLamXOptionProcessor.class, "Batch.noValue", name));
        }
        return values[0];
    }

    private static File getFile(Env env, String name) {
        File file = new File(name);
        return FileUtil.normalizeFile(file.isAbsolute() ? file : new File(env.getCurrentDirectory(), name));
    }

    private void run(Env env, Map<Option, String[]> maps) throws IOException {
        String inputName = getValue(maps, inputOption, "-i");
        String outputName = getValue(maps, outputOption, "-o");
        String hdf5Name = getValue(maps, hdf5OutputOption, "-h");
        String type = getValue(maps, outputTypeOption, "-t");

        if (inputName == null) {
            throw new IOException(NbBundle.getMessage(eLamXOptionProcessor.class, "Batch.noValue", "-i"));
        }
        Collection<? extends GeneralOutputWriterService> writerServices = Lookup.getDefault().lookupAll(GeneralOutputWriterService.class);
        String outputType = BatchOutputWriter.STANDARD_TYPE;
        if (type != null) {
            outputType = BatchOutputWriter.findType(writerServices, type);
            if (outputType == null) {
                throw new IOException(NbBundle.getMessage(eLamXOptionProcessor.class, "Batch.unknownType", type,
                        String.join(", ", BatchOutputWriter.getTypes(writerServices))));
            }
        }

        File inputFile = getFile(env, inputName);
        String md5checksum = getMD5(inputFile);
        load(inputFile, maps.containsKey(reducedInputOption));
        for (String message : LoadReport.drain()) {
            env.getErrorStream().println(message);
        }

        // Gepuffert: Ein PrintStream schreibt sonst jede Zahl einzeln
        PrintStream out = outputName == null
                ? new PrintStream(new BufferedOutputStream(System.out, BUFFER_SIZE), false, System.out.charset())
                : new PrintStream(new BufferedOutputStream(new FileOutputStream(getFile(env, outputName)), BUFFER_SIZE), false, StandardCharsets.UTF_8);
        List<String> unsolved;
        try (HDF5Writer hdf5out = hdf5Name == null ? null : openHDF5(getFile(env, hdf5Name))) {
            unsolved = write(inputFile, md5checksum, out, BatchOutputWriter.find(writerServices, outputType), hdf5out, outputType);
            if (outputName != null && out.checkError()) {
                throw new IOException(NbBundle.getMessage(eLamXOptionProcessor.class, "Batch.notWritten", outputName));
            }
        } finally {
            if (outputName == null) {
                out.flush();
            } else {
                out.close();
            }
        }
        if (!unsolved.isEmpty()) {
            throw new IOException(NbBundle.getMessage(eLamXOptionProcessor.class, "Batch.unsolved", String.join("\n", unsolved)));
        }
    }

    private static HDF5Writer openHDF5(File file) throws IOException {
        try {
            return new HDF5Writer(file);
        } catch (IOException ex) {
            throw new IOException(NbBundle.getMessage(eLamXOptionProcessor.class, "Batch.notWritten", file) + " " + ex.getLocalizedMessage(), ex);
        }
    }

    private static String getMD5(File inputFile) throws IOException {
        if (!inputFile.isFile()) {
            throw new IOException(NbBundle.getMessage(eLamXOptionProcessor.class, "Batch.noFile", inputFile));
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(Files.readAllBytes(inputFile.toPath())));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static void load(File inputFile, boolean reducedInput) throws IOException {
        if (reducedInput) {
            // Neue eLamX-Datei anlegen
            NewFileCreator.create();
            // Einlesen der reduzierten Eingabedatei
            ReducedInputHandler.load(inputFile);
        } else {
            FileUtil.refreshFor(inputFile);
            ProjectOpener.load(FileUtil.toFileObject(inputFile));
        }
    }

    /** @return Berechnungen ohne Lösung, je mit Laminat, Name und Grund */
    private static List<String> write(File inputFile, String md5checksum, PrintStream out, GeneralOutputWriterService writerService,
            HDF5Writer hdf5out, String outputType) {
        Date date = new Date();
        writerService.writeHeader(out, inputFile, md5checksum, date);

        HDF5OutputWriterService hdf5WriterService = null;
        if (hdf5out != null) {
            hdf5WriterService = Lookup.getDefault().lookup(HDF5OutputWriterService.class);
            hdf5WriterService.writeHeader(hdf5out, inputFile, md5checksum, date);

            // Schleife über alle in der eLamX-Datei enthaltenen Materialien
            for (Material mat : eLamXLookup.getDefault().lookupAll(Material.class)) {
                hdf5WriterService.writeMaterialInformation(hdf5out, mat);
            }
        }

        List<String> unsolved = new ArrayList<>();
        // Schleife über alle in der eLamX-Datei enthaltenen Laminate
        for (Laminat lam : eLamXLookup.getDefault().lookupAll(Laminat.class)) {
            // Schreiben der Laminatinformationen
            writerService.writeLaminateInformation(out, lam);
            if (hdf5out != null) {
                hdf5WriterService.writeLaminateInformation(hdf5out, lam);
            }
            /*
            Schleife über alle Module-Ausgabe-Service-Klasse, um die jeweiligen
            Berechnungen und Ausgaben anzustoßen, z.B. das Berechnungsmodul.
             */
            for (BatchRunService tos : Lookup.getDefault().lookupAll(BatchRunService.class)) {
                for (String message : tos.performBatchTasksAndOutput(lam, out, hdf5out, outputType)) {
                    unsolved.add(lam.getName() + " / " + message);
                    out.println(unsolved.get(unsolved.size() - 1));
                }
            }
        }
        for (ProjectBatchRunService service : Lookup.getDefault().lookupAll(ProjectBatchRunService.class)) {
            for (String message : service.performBatchTasksAndOutput(out, hdf5out, outputType)) {
                unsolved.add(message);
                out.println(message);
            }
        }
        return unsolved;
    }
}
