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

import java.nio.ByteBuffer;
import java.util.List;
import java.util.Map;

/** Datentyp eines Werts und seine Darstellung in der Datei. */
sealed interface DataType {

    DataType INT = new Fixed(4, new byte[]{0x10, 0x08, 0, 0, 4, 0, 0, 0, 0, 0, 32, 0});
    DataType DOUBLE = new Fixed(8, new byte[]{0x11, 0x20, 63, 0, 8, 0, 0, 0, 0, 0, 64, 0, 52, 11, 0, 52, (byte) 0xFF, 3, 0, 0});
    /** Aufzählung mit FALSE = 0 und TRUE = 1, so auch in h5py und JHDF5. */
    DataType BOOLEAN = new Fixed(1, new byte[]{0x38, 2, 0, 0, 1, 0, 0, 0,
        0x10, 0x08, 0, 0, 1, 0, 0, 0, 0, 0, 8, 0,
        'F', 'A', 'L', 'S', 'E', 0, 'T', 'R', 'U', 'E', 0, 0, 1});

    /** @return Größe eines Werts in Byte */
    int size();

    /** @return Inhalt der Datentyp-Nachricht */
    byte[] encode();

    /** Schreibt einen Wert. */
    void put(ByteBuffer b, Object value);

    /**
     * @param values Werte einer Spalte
     * @return Typ, in den alle Werte passen
     */
    static DataType common(List<?> values) {
        Object first = values.isEmpty() ? "" : values.get(0);
        for (Object v : values) {
            if (v == null || v.getClass() != first.getClass()) {
                throw new IllegalArgumentException("Werte fehlen oder sind verschiedenen Typs: " + values);
            }
        }
        if (first instanceof String) {
            int length = values.stream().mapToInt(v -> HDF5Writer.utf8((String) v).length).max().orElse(0);
            return new Text(Math.max(1, length));
        }
        if (first instanceof Double) {
            return DOUBLE;
        }
        if (first instanceof Integer) {
            return INT;
        }
        if (first instanceof Boolean) {
            return BOOLEAN;
        }
        throw new IllegalArgumentException("Nicht unterstützt: " + first.getClass().getName());
    }

    /** Typ mit fester Beschreibung. */
    record Fixed(int size, byte[] encode) implements DataType {

        @Override
        public void put(ByteBuffer b, Object value) {
            if (value instanceof Double d) {
                b.putDouble(d);
            } else if (value instanceof Integer i) {
                b.putInt(i);
            } else {
                b.put((byte) ((Boolean) value ? 1 : 0));
            }
        }
    }

    /** Text fester Länge in UTF-8, mit Nullen aufgefüllt. */
    record Text(int size) implements DataType {

        @Override
        public byte[] encode() {
            return HDF5Writer.buffer(8).put(new byte[]{0x13, 0x11, 0, 0}).putInt(size).array();
        }

        @Override
        public void put(ByteBuffer b, Object value) {
            byte[] text = HDF5Writer.utf8((String) value);
            b.put(text).put(new byte[size - text.length]);
        }
    }

    /** Benannte Werte. */
    record Compound(Map<String, DataType> members) implements DataType {

        @Override
        public int size() {
            return members.values().stream().mapToInt(DataType::size).sum();
        }

        @Override
        public byte[] encode() {
            int size = size();
            // Die Stellen der Werte belegen so viele Byte, wie die Größe benötigt
            int offsetSize = (32 - Integer.numberOfLeadingZeros(size) + 7) / 8;
            int length = 8;
            for (Map.Entry<String, DataType> m : members.entrySet()) {
                length += HDF5Writer.utf8(m.getKey()).length + 1 + offsetSize + m.getValue().encode().length;
            }
            ByteBuffer b = HDF5Writer.buffer(length);
            b.put((byte) 0x36).putShort((short) members.size()).put((byte) 0).putInt(size);
            int offset = 0;
            for (Map.Entry<String, DataType> m : members.entrySet()) {
                b.put(HDF5Writer.utf8(m.getKey())).put((byte) 0);
                for (int i = 0; i < offsetSize; i++) {
                    b.put((byte) (offset >> 8 * i));
                }
                b.put(m.getValue().encode());
                offset += m.getValue().size();
            }
            return b.array();
        }

        @Override
        public void put(ByteBuffer b, Object value) {
            Map<?, ?> row = (Map<?, ?>) value;
            if (row.size() != members.size()) {
                throw new IllegalArgumentException("Zeilen haben verschiedene Spalten");
            }
            members.forEach((name, type) -> type.put(b, row.get(name)));
        }
    }
}
