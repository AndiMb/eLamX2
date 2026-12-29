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
package de.elamx.hdf5;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Schreibt eine HDF5-Datei ohne native Bibliothek.
 * <p>
 * Unterstützt wird, was die Batch-Ausgabe benötigt: Gruppen, Attribute sowie
 * Datensätze aus Zahlen, Wahrheitswerten, Texten, Feldern und Tabellen
 * (Compounds). Die Dateien lassen sich mit HDF5 ab Version 1.8 lesen.
 * <p>
 * Pfade werden mit "/" getrennt; führende und doppelte Trennzeichen sind ohne
 * Bedeutung, fehlende Gruppen werden angelegt. Die Daten gehen sofort in die
 * Datei, die Struktur erst beim Schließen. Eine nicht geschlossene Datei ist
 * daher nicht lesbar. Ein- und Ausgabefehler werden als
 * {@link UncheckedIOException} gemeldet.
 * <p>
 * Dateiformat: <i>HDF5 File Format Specification Version 3.0</i>, verwendet
 * werden Superblock 2, Objektköpfe der Version 2 und Links als Nachrichten.
 */
public final class HDF5Writer implements AutoCloseable {

    private static final int SUPERBLOCK_SIZE = 48;
    private static final long UNDEFINED = -1L;

    // Nachrichten in Objektköpfen
    private static final int DATASPACE = 0x01;
    private static final int LINK_INFO = 0x02;
    private static final int DATATYPE = 0x03;
    private static final int FILL_VALUE = 0x05;
    private static final int LINK = 0x06;
    private static final int LAYOUT = 0x08;
    private static final int GROUP_INFO = 0x0A;
    private static final int ATTRIBUTE = 0x0C;
    private static final int MAX_MESSAGE_SIZE = 0xFFFF;

    /** Gruppe oder Datensatz. */
    private static class HDF5Object {

        final Map<String, byte[]> attributes = new LinkedHashMap<>();
    }

    private static final class Group extends HDF5Object {

        final Map<String, HDF5Object> children = new LinkedHashMap<>();
    }

    private static final class Dataset extends HDF5Object {

        final Data data;
        final long address;

        Dataset(Data data, long address) {
            this.data = data;
            this.address = address;
        }
    }

    /** Werte mit Typ und Abmessungen; dims ist leer für einen einzelnen Wert. */
    private record Data(DataType type, int[] dims, byte[] bytes) {

        Data withoutBytes() {
            return new Data(type, dims, null);
        }
    }

    private final File file;
    private final BufferedOutputStream out;
    private long position = 0;
    private boolean closed = false;
    private final Group root = new Group();
    private final Map<Object, String> groups = new IdentityHashMap<>();

    /**
     * Legt die Datei an; eine vorhandene wird überschrieben.
     *
     * @param file Ausgabedatei
     * @throws IOException wenn die Datei nicht angelegt werden kann
     */
    public HDF5Writer(File file) throws IOException {
        this.file = file;
        this.out = new BufferedOutputStream(new FileOutputStream(file), 1 << 16);
        append(new byte[SUPERBLOCK_SIZE]);
    }

    /**
     * @param path Pfad
     * @return true, wenn es dort eine Gruppe oder einen Datensatz gibt
     */
    public boolean exists(String path) {
        return find(path) != null;
    }

    /**
     * Legt eine Gruppe an.
     *
     * @param path Pfad
     * @throws IllegalArgumentException wenn es den Pfad schon gibt
     */
    public void createGroup(String path) {
        insert(path, new Group());
    }

    /**
     * Legt eine Gruppe an. Gibt es den Pfad schon, wird eine Nummer angehängt,
     * z. B. "Laminat (2)".
     *
     * @param path gewünschter Pfad
     * @return tatsächlicher Pfad
     */
    public String createUniqueGroup(String path) {
        String unique = path;
        for (int i = 2; exists(unique); i++) {
            unique = path + " (" + i + ")";
        }
        createGroup(unique);
        return unique;
    }

    /** @return Name als ein Teil eines Pfades; ein "/" darin würde sonst eine weitere Gruppe öffnen */
    public static String toPathName(String name) {
        return name.replace('/', '_');
    }

    /**
     * Wie {@link #createUniqueGroup(String)}; der Pfad ist danach über
     * {@link #getGroup(Object)} abrufbar.
     *
     * @param path gewünschter Pfad
     * @param owner Objekt, zu dem die Gruppe gehört
     * @return tatsächlicher Pfad
     */
    public String createUniqueGroup(String path, Object owner) {
        String unique = createUniqueGroup(path);
        groups.put(owner, unique);
        return unique;
    }

    /**
     * @param owner Objekt, für das eine Gruppe angelegt wurde
     * @return Pfad der Gruppe
     */
    public String getGroup(Object owner) {
        String path = groups.get(owner);
        if (path == null) {
            throw new IllegalArgumentException("Keine Gruppe angelegt für " + owner);
        }
        return path;
    }

    /**
     * Schreibt einen Datensatz.
     *
     * @param path Pfad
     * @param value Double, Integer, Boolean, String, double[], double[][] oder
     * String[]
     */
    public void write(String path, Object value) {
        write(path, toData(value));
    }

    /**
     * Schreibt einen Datensatz mit benannten Werten (Compound).
     *
     * @param path Pfad
     * @param values Werte (Double, Integer, Boolean, String) in der
     * gewünschten Reihenfolge
     */
    public void writeCompound(String path, Map<String, ?> values) {
        write(path, toCompound(List.of(values), new int[0]));
    }

    /**
     * Schreibt eine Tabelle.
     *
     * @param path Pfad
     * @param rows Zeilen mit gleichen Namen und Typen, mindestens eine
     */
    public void writeCompounds(String path, List<? extends Map<String, ?>> rows) {
        write(path, toCompound(rows, new int[]{rows.size()}));
    }

    /**
     * Setzt ein Attribut.
     *
     * @param path Pfad einer Gruppe oder eines Datensatzes
     * @param name Name des Attributs
     * @param value Werte wie bei {@link #write(String, Object)}
     */
    public void setAttribute(String path, String name, Object value) {
        HDF5Object object = find(path);
        if (object == null) {
            throw new IllegalArgumentException("Nicht vorhanden: " + path);
        }
        Data data = toData(value);
        byte[] nameBytes = utf8(name + '\0');
        byte[] type = data.type.encode();
        byte[] space = dataspace(data.dims);
        ByteBuffer b = buffer(9 + nameBytes.length + type.length + space.length + data.bytes.length);
        b.put((byte) 3).put((byte) 0);
        b.putShort((short) nameBytes.length).putShort((short) type.length).putShort((short) space.length);
        b.put((byte) 1); // Name in UTF-8
        b.put(nameBytes).put(type).put(space).put(data.bytes);
        checkMessageSize(b.capacity(), path + ": " + name);
        object.attributes.put(name, b.array());
    }

    /** Schreibt die Struktur und schließt die Datei. */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        try {
            long rootAddress;
            try (out) {
                rootAddress = writeObject(root);
            }
            ByteBuffer b = buffer(SUPERBLOCK_SIZE);
            b.put(new byte[]{(byte) 0x89, 'H', 'D', 'F', '\r', '\n', 0x1A, '\n'});
            b.put((byte) 2).put((byte) 8).put((byte) 8).put((byte) 0);
            b.putLong(0).putLong(UNDEFINED).putLong(position).putLong(rootAddress);
            b.putInt(Checksum.lookup3(b.array(), b.position()));
            try (RandomAccessFile f = new RandomAccessFile(file, "rw")) {
                f.write(b.array());
            }
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    // ---- Struktur ----------------------------------------------------------

    private static List<String> split(String path) {
        List<String> names = new ArrayList<>();
        for (String name : path.split("/")) {
            if (!name.isEmpty()) {
                names.add(name);
            }
        }
        return names;
    }

    private HDF5Object find(String path) {
        HDF5Object object = root;
        for (String name : split(path)) {
            object = object instanceof Group g ? g.children.get(name) : null;
        }
        return object;
    }

    private void insert(String path, HDF5Object object) {
        List<String> names = split(path);
        if (names.isEmpty() || find(path) != null) {
            throw new IllegalArgumentException("Schon vorhanden: " + path);
        }
        Group group = root;
        for (String name : names.subList(0, names.size() - 1)) {
            if (!(group.children.computeIfAbsent(name, n -> new Group()) instanceof Group g)) {
                throw new IllegalArgumentException("Keine Gruppe: " + name + " in " + path);
            }
            group = g;
        }
        group.children.put(names.get(names.size() - 1), object);
    }

    private void write(String path, Data data) {
        checkMessageSize(data.type.encode().length, path);
        insert(path, new Dataset(data.withoutBytes(), append(data.bytes)));
    }

    // ---- Werte -------------------------------------------------------------

    private static Data toData(Object value) {
        if (value instanceof double[] v) {
            ByteBuffer b = buffer(8 * v.length);
            b.asDoubleBuffer().put(v);
            return new Data(DataType.DOUBLE, new int[]{v.length}, b.array());
        }
        if (value instanceof double[][] v) {
            int columns = v.length == 0 ? 0 : v[0].length;
            ByteBuffer b = buffer(8 * v.length * columns);
            for (double[] row : v) {
                if (row.length != columns) {
                    throw new IllegalArgumentException("Zeilen sind verschieden lang");
                }
                for (double x : row) {
                    b.putDouble(x);
                }
            }
            return new Data(DataType.DOUBLE, new int[]{v.length, columns}, b.array());
        }
        if (value instanceof String[] v) {
            DataType type = DataType.common(List.of(v));
            ByteBuffer b = buffer(type.size() * v.length);
            for (String s : v) {
                type.put(b, s);
            }
            return new Data(type, new int[]{v.length}, b.array());
        }
        DataType type = DataType.common(List.of(value));
        ByteBuffer b = buffer(type.size());
        type.put(b, value);
        return new Data(type, new int[0], b.array());
    }

    private static Data toCompound(List<? extends Map<String, ?>> rows, int[] dims) {
        Map<String, DataType> members = new LinkedHashMap<>();
        for (String name : rows.get(0).keySet()) {
            List<Object> column = new ArrayList<>();
            for (Map<String, ?> row : rows) {
                column.add(row.get(name));
            }
            members.put(name, DataType.common(column));
        }
        DataType.Compound type = new DataType.Compound(members);
        ByteBuffer b = buffer(type.size() * rows.size());
        for (Map<String, ?> row : rows) {
            type.put(b, row);
        }
        return new Data(type, dims, b.array());
    }

    // ---- Datei -------------------------------------------------------------

    /** Schreibt am Dateiende, auf 8 Byte ausgerichtet. */
    private long append(byte[] bytes) {
        long address = position;
        int padding = (int) (-(position + bytes.length) & 7);
        try {
            out.write(bytes);
            out.write(new byte[padding]);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        position += bytes.length + padding;
        return address;
    }

    /** Schreibt den Objektkopf nach denen der enthaltenen Objekte. */
    private long writeObject(HDF5Object object) {
        ByteArrayOutputStream messages = new ByteArrayOutputStream();
        if (object instanceof Group group) {
            message(messages, LINK_INFO, buffer(18).put(new byte[2]).putLong(UNDEFINED).putLong(UNDEFINED).array());
            message(messages, GROUP_INFO, new byte[2]);
            for (Map.Entry<String, HDF5Object> child : group.children.entrySet()) {
                long address = writeObject(child.getValue());
                byte[] name = utf8(child.getKey());
                ByteBuffer b = buffer(13 + name.length);
                b.put((byte) 1).put((byte) 0x11); // Zeichensatz angegeben, Länge des Namens mit 2 Byte
                b.put((byte) 1); // Name in UTF-8
                b.putShort((short) name.length).put(name).putLong(address);
                message(messages, LINK, b.array());
            }
        } else if (object instanceof Dataset set) {
            long size = set.data.type.size();
            for (int d : set.data.dims) {
                size *= d;
            }
            message(messages, DATASPACE, dataspace(set.data.dims));
            message(messages, DATATYPE, set.data.type.encode());
            message(messages, FILL_VALUE, new byte[]{3, 0x0A});
            message(messages, LAYOUT, buffer(18).put((byte) 3).put((byte) 1)
                    .putLong(size == 0 ? UNDEFINED : set.address).putLong(size).array());
        }
        for (byte[] attribute : object.attributes.values()) {
            message(messages, ATTRIBUTE, attribute);
        }

        ByteBuffer b = buffer(14 + messages.size());
        b.put(new byte[]{'O', 'H', 'D', 'R', 2, 2}); // Version 2, Größe mit 4 Byte
        b.putInt(messages.size()).put(messages.toByteArray());
        b.putInt(Checksum.lookup3(b.array(), b.position()));
        return append(b.array());
    }

    private static void message(ByteArrayOutputStream messages, int type, byte[] content) {
        checkMessageSize(content.length, "Nachricht " + type);
        messages.write(type);
        messages.write(content.length);
        messages.write(content.length >> 8);
        messages.write(0);
        messages.writeBytes(content);
    }

    private static void checkMessageSize(int size, String what) {
        if (size > MAX_MESSAGE_SIZE) {
            throw new IllegalArgumentException("Zu groß für HDF5: " + what);
        }
    }

    private static byte[] dataspace(int[] dims) {
        ByteBuffer b = buffer(4 + 8 * dims.length);
        b.put((byte) 2).put((byte) dims.length).put((byte) 0).put((byte) (dims.length == 0 ? 0 : 1));
        for (int d : dims) {
            b.putLong(d);
        }
        return b.array();
    }

    static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    static ByteBuffer buffer(int size) {
        return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
    }
}
