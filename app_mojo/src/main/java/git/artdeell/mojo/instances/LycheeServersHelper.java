package git.artdeell.mojo.instances;

import android.util.Log;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ensures LycheeMC (play.lycheemc.fun) is pinned in Minecraft's uncompressed NBT servers.dat.
 */
public final class LycheeServersHelper {
    private static final String TAG = "LycheeServersHelper";
    private static final String LYCHEE_NAME = "\u00a76\u2605 \u00a7fLycheeMC";
    private static final String LYCHEE_IP = "play.lycheemc.fun";

    private static final int TAG_END = 0;
    private static final int TAG_BYTE = 1;
    private static final int TAG_SHORT = 2;
    private static final int TAG_INT = 3;
    private static final int TAG_LONG = 4;
    private static final int TAG_FLOAT = 5;
    private static final int TAG_DOUBLE = 6;
    private static final int TAG_BYTE_ARRAY = 7;
    private static final int TAG_STRING = 8;
    private static final int TAG_LIST = 9;
    private static final int TAG_COMPOUND = 10;
    private static final int TAG_INT_ARRAY = 11;
    private static final int TAG_LONG_ARRAY = 12;

    private LycheeServersHelper() {}

    public static void ensureLycheeServer(File gameDir) {
        if (gameDir == null) return;
        try {
            if (!gameDir.exists() && !gameDir.mkdirs()) return;
            File serversFile = new File(gameDir, "servers.dat");
            List<Map<String, NbtTag>> servers = new ArrayList<>();
            boolean dirty = false;

            if (serversFile.isFile() && serversFile.length() > 0) {
                try {
                    servers = readServersNbt(serversFile);
                } catch (Exception e) {
                    Log.w(TAG, "Rebuilding unreadable servers.dat: " + e.getMessage());
                    servers.clear();
                    dirty = true;
                }
            } else {
                dirty = true;
            }

            Map<String, NbtTag> lycheeEntry = null;
            List<Map<String, NbtTag>> others = new ArrayList<>();
            for (int i = 0; i < servers.size(); i++) {
                Map<String, NbtTag> entry = servers.get(i);
                String ip = getString(entry, "ip");
                if (isLycheeIp(ip)) {
                    if (lycheeEntry == null) {
                        lycheeEntry = entry;
                        if (i != 0) dirty = true;
                    } else {
                        dirty = true;
                    }
                } else {
                    others.add(entry);
                }
            }

            if (lycheeEntry == null) {
                lycheeEntry = new LinkedHashMap<>();
                dirty = true;
            }
            if (!LYCHEE_NAME.equals(getString(lycheeEntry, "name"))) {
                lycheeEntry.put("name", new NbtTag(TAG_STRING, LYCHEE_NAME));
                dirty = true;
            }
            if (!LYCHEE_IP.equals(getString(lycheeEntry, "ip"))) {
                lycheeEntry.put("ip", new NbtTag(TAG_STRING, LYCHEE_IP));
                dirty = true;
            }
            if (!lycheeEntry.containsKey("acceptTextures")) {
                lycheeEntry.put("acceptTextures", new NbtTag(TAG_BYTE, (byte) 1));
                dirty = true;
            }

            if (dirty) {
                List<Map<String, NbtTag>> out = new ArrayList<>(1 + others.size());
                out.add(lycheeEntry);
                out.addAll(others);
                writeServersNbt(serversFile, out);
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to update servers.dat", e);
        }
    }

    private static boolean isLycheeIp(String ip) {
        if (ip == null) return false;
        String low = ip.trim().toLowerCase();
        return LYCHEE_IP.equals(low) || (LYCHEE_IP + ":25565").equals(low);
    }

    private static String getString(Map<String, NbtTag> map, String key) {
        NbtTag t = map.get(key);
        return (t != null && t.type == TAG_STRING && t.value instanceof String) ? (String) t.value : "";
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, NbtTag>> readServersNbt(File file) throws IOException {
        byte[] raw = readAllBytes(file);
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(raw));
        int rootType = in.readUnsignedByte();
        if (rootType != TAG_COMPOUND) throw new IOException("Expected root TAG_Compound");
        readString(in);
        Map<String, NbtTag> root = readCompound(in);
        NbtTag serversTag = root.get("servers");
        List<Map<String, NbtTag>> result = new ArrayList<>();
        if (serversTag != null && serversTag.type == TAG_LIST && serversTag.value instanceof NbtList) {
            NbtList list = (NbtList) serversTag.value;
            if (list.elemType == TAG_COMPOUND) {
                for (Object item : list.items) {
                    if (item instanceof Map) {
                        result.add((Map<String, NbtTag>) item);
                    }
                }
            }
        }
        return result;
    }

    private static void writeServersNbt(File file, List<Map<String, NbtTag>> servers) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(baos);
        out.writeByte(TAG_COMPOUND);
        writeString(out, "");
        out.writeByte(TAG_LIST);
        writeString(out, "servers");
        out.writeByte(TAG_COMPOUND);
        out.writeInt(servers.size());
        for (Map<String, NbtTag> entry : servers) {
            writeCompound(out, entry);
        }
        out.writeByte(TAG_END);
        out.flush();
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(baos.toByteArray());
        }
    }

    private static byte[] readAllBytes(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file);
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = fis.read(buf)) != -1) {
                baos.write(buf, 0, n);
            }
            return baos.toByteArray();
        }
    }

    private static String readString(DataInputStream in) throws IOException {
        int len = in.readUnsignedShort();
        byte[] bytes = new byte[len];
        in.readFully(bytes);
        return new String(bytes, StandardCharsets.UTF_8);
    }

    private static void writeString(DataOutputStream out, String s) throws IOException {
        byte[] bytes = (s == null ? "" : s).getBytes(StandardCharsets.UTF_8);
        out.writeShort(bytes.length);
        out.write(bytes);
    }

    private static Map<String, NbtTag> readCompound(DataInputStream in) throws IOException {
        Map<String, NbtTag> map = new LinkedHashMap<>();
        while (true) {
            int type;
            try {
                type = in.readUnsignedByte();
            } catch (EOFException e) {
                break;
            }
            if (type == TAG_END) break;
            String name = readString(in);
            map.put(name, new NbtTag(type, readPayload(in, type)));
        }
        return map;
    }

    private static Object readPayload(DataInputStream in, int type) throws IOException {
        switch (type) {
            case TAG_BYTE: return in.readByte();
            case TAG_SHORT: return in.readShort();
            case TAG_INT: return in.readInt();
            case TAG_LONG: return in.readLong();
            case TAG_FLOAT: return in.readFloat();
            case TAG_DOUBLE: return in.readDouble();
            case TAG_BYTE_ARRAY: {
                int len = in.readInt();
                byte[] arr = new byte[len];
                in.readFully(arr);
                return arr;
            }
            case TAG_STRING: return readString(in);
            case TAG_LIST: {
                int elemType = in.readUnsignedByte();
                int len = in.readInt();
                List<Object> items = new ArrayList<>(Math.max(0, len));
                for (int i = 0; i < len; i++) {
                    items.add(readPayload(in, elemType));
                }
                return new NbtList(elemType, items);
            }
            case TAG_COMPOUND: return readCompound(in);
            case TAG_INT_ARRAY: {
                int len = in.readInt();
                int[] arr = new int[len];
                for (int i = 0; i < len; i++) arr[i] = in.readInt();
                return arr;
            }
            case TAG_LONG_ARRAY: {
                int len = in.readInt();
                long[] arr = new long[len];
                for (int i = 0; i < len; i++) arr[i] = in.readLong();
                return arr;
            }
            default:
                throw new IOException("Unsupported NBT tag type: " + type);
        }
    }

    private static void writeCompound(DataOutputStream out, Map<String, NbtTag> map) throws IOException {
        for (Map.Entry<String, NbtTag> entry : map.entrySet()) {
            NbtTag tag = entry.getValue();
            out.writeByte(tag.type);
            writeString(out, entry.getKey());
            writePayload(out, tag.type, tag.value);
        }
        out.writeByte(TAG_END);
    }

    @SuppressWarnings("unchecked")
    private static void writePayload(DataOutputStream out, int type, Object val) throws IOException {
        switch (type) {
            case TAG_BYTE: out.writeByte((Byte) val); break;
            case TAG_SHORT: out.writeShort((Short) val); break;
            case TAG_INT: out.writeInt((Integer) val); break;
            case TAG_LONG: out.writeLong((Long) val); break;
            case TAG_FLOAT: out.writeFloat((Float) val); break;
            case TAG_DOUBLE: out.writeDouble((Double) val); break;
            case TAG_BYTE_ARRAY: {
                byte[] arr = (byte[]) val;
                out.writeInt(arr.length);
                out.write(arr);
                break;
            }
            case TAG_STRING: writeString(out, (String) val); break;
            case TAG_LIST: {
                NbtList list = (NbtList) val;
                out.writeByte(list.elemType);
                out.writeInt(list.items.size());
                for (Object item : list.items) {
                    writePayload(out, list.elemType, item);
                }
                break;
            }
            case TAG_COMPOUND: writeCompound(out, (Map<String, NbtTag>) val); break;
            case TAG_INT_ARRAY: {
                int[] arr = (int[]) val;
                out.writeInt(arr.length);
                for (int v : arr) out.writeInt(v);
                break;
            }
            case TAG_LONG_ARRAY: {
                long[] arr = (long[]) val;
                out.writeInt(arr.length);
                for (long v : arr) out.writeLong(v);
                break;
            }
            default:
                throw new IOException("Unsupported NBT tag type: " + type);
        }
    }

    private static final class NbtTag {
        final int type;
        final Object value;
        NbtTag(int type, Object value) {
            this.type = type;
            this.value = value;
        }
    }

    private static final class NbtList {
        final int elemType;
        final List<Object> items;
        NbtList(int elemType, List<Object> items) {
            this.elemType = elemType;
            this.items = items;
        }
    }
}
