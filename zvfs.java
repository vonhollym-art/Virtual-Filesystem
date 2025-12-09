import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.ArrayList;
import java.io.*;

public class zvfs {

    public static void main(String[] args) {

        if (args.length == 0) {
            System.out.println("No command given.");
            return;
        }

        String cmd = args[0];

        switch (cmd) {
            case "mkfs": mkfs(args[1]); break;
            case "addfs": addfs(args[1], args[2]); break;
            case "lsfs": lsfs(args[1]); break;
            case "gifs": gifs(args[1]); break;
            case "getfs": getfs(args[1], args[2]); break;
            case "rmfs": rmfs(args[1], args[2]); break;
            case "dfrgfs": dfrgfs(args[1]); break;
            case "catfs": catfs(args[1], args[2]);break;
            default: System.out.println("Unknown command: " + cmd);
        }
    }
    static void mkfs(String fsName) {

            Header header = new Header();
            try (FileOutputStream out = new FileOutputStream(fsName)) {
                out.write(header.pack());
                byte[] fileEntryTable = new byte[2048];
                out.write(fileEntryTable); 
                System.out.println("Created Filesystem: " + fsName);
            } catch (IOException e) {
                System.out.println("Error: " + e.getMessage());  // "No such file or directory"
            }
    }

    static void addfs(String fsName, String fileToAdd) {
        try (RandomAccessFile raf = new RandomAccessFile(fsName, "rw")) {

            raf.seek(0);
            byte[] headerBytes = new byte[64];
            raf.readFully(headerBytes);
            Header h = Header.unpack(headerBytes);

            if (h.fileCount >= h.fileCapacity) {
                System.out.println("No free file entry available.");
                return;
            }

            File file = new File(fileToAdd);
            if (!file.exists()) {
                System.out.println("File not found: " + fileToAdd);
                return;
            }

            long fileSize = file.length();

            int entryIndex = -1;
            for (int i = 0; i < 32; i++) {
                raf.seek(64 + i * 64);
                byte[] entryBytes = new byte[64];
                raf.read(entryBytes);

                FileEntry fe = FileEntry.unpack(entryBytes);
                if (fe.name.equals("") || fe.isDeleted()) {
                    entryIndex = i;
                    break;
                }
            }

            if (entryIndex == -1) {
                System.out.println("No free entry.");
                return;
            }

            long alignedStart = h.nextFreeOffset;
            long alignedLength = ((fileSize + 63) / 64) * 64;

            FileEntry newEntry = new FileEntry();
            newEntry.name = file.getName();
            newEntry.start = (int) alignedStart;
            newEntry.length = (int) fileSize;
            newEntry.type = 0;
            newEntry.flag = 0;
            newEntry.created = System.currentTimeMillis() / 1000L;

            raf.seek(64 + entryIndex * 64);
            raf.write(newEntry.pack());

            byte[] fileData = new byte[(int) fileSize];
            try (FileInputStream fis = new FileInputStream(file)) {
                fis.read(fileData);
            }

            raf.seek(alignedStart);
            raf.write(fileData);

            long padding = alignedLength - fileSize;
            if (padding > 0) {
                raf.write(new byte[(int) padding]);
            }

            h.fileCount += 1;
            h.flags = (h.fileCount == h.fileCapacity) ? 1 : 0;
            h.nextFreeOffset = (int) (alignedStart + alignedLength);

            raf.seek(0);
            raf.write(h.pack());

            System.out.println("Added file: " + newEntry.name);

        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
    static void lsfs(String fsName) {
        try (RandomAccessFile raf = new RandomAccessFile(fsName, "r")) {

            raf.seek(0);
            byte[] headerBytes = new byte[64];
            raf.readFully(headerBytes);
            Header.unpack(headerBytes);

            for (int i = 0; i < 32; i++) {
                raf.seek(64 + i * 64);
                byte[] entryBytes = new byte[64];
                raf.read(entryBytes);
                FileEntry fe = FileEntry.unpack(entryBytes);

                if (!fe.name.equals("") && !fe.isDeleted()) {
                    java.time.Instant instant = java.time.Instant.ofEpochSecond(fe.created);
                    java.time.LocalDateTime dateTime = java.time.LocalDateTime.ofInstant(instant, java.time.ZoneId.systemDefault());
                    java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
                    String formattedTime = dateTime.format(formatter);
                    
                    System.out.println("filename:" + fe.name + ", file size: " + fe.length + " bytes, creation: " + formattedTime);
                }
            }

        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
    static void gifs(String fsName) {
        try (RandomAccessFile raf = new RandomAccessFile(fsName, "r")) {

            raf.seek(0);
            byte[] headerBytes = new byte[64];
            raf.readFully(headerBytes);
            Header h = Header.unpack(headerBytes);

            File f = new File(fsName);
            long totalSize = f.length();

            System.out.println("Filesystem: " + fsName);
            System.out.println("Files present: " + h.fileCount);
            System.out.println("Deleted files: " + h.deletedFiles);
            System.out.println("Free entries: " + (h.fileCapacity - h.fileCount - h.deletedFiles));
            System.out.println("Total size: " + totalSize + " bytes");

        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    static void getfs(String fsName, String file) {
        try (RandomAccessFile fs = new RandomAccessFile(fsName, "r")) {

            FileEntry fe = null; // a bit unelegant but for me the easiest
            boolean fileFound = false;
            byte[] fileEntryBytes = new byte[64];
            for (int i=64; i <= 2112; i += 64) { //runtime optimization: till end of fileEntry
                fs.seek(i);
                fs.read(fileEntryBytes);
                fe = FileEntry.unpack(fileEntryBytes);
                if (fe.name.equals(file)) { //to compare actual value not address
                    fileFound = true;
                    if (fe.flag ==1){
                        throw new FileNotFoundException("File is deleted");
                    }
                    break;
                }
            }
            if (!fileFound || fe == null) {
                throw new FileNotFoundException("File doesn't exist in Filesystem");
            }
            byte[] fileData = new byte[fe.length];
            fs.seek(fe.start);
            fs.read(fileData);
            try (FileOutputStream f = new FileOutputStream(file)) {
                f.write(fileData);
                System.out.println("Restored file: " + file);
            } catch (IOException e) {
                System.out.println("Error: " + e.getMessage());
            }

        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
    static void catfs(String fsName, String file) {
        try (RandomAccessFile fs = new RandomAccessFile(fsName, "r")) {
            FileEntry fe = null; // a bit unelegant but for me the easiest
            boolean fileFound = false;
            byte[] fileEntryBytes = new byte[64];
            for (int i=64; i <= 2112; i += 64) { //runtime optimization: till end of fileEntry
                fs.seek(i);
                fs.read(fileEntryBytes);
                fe = FileEntry.unpack(fileEntryBytes);
                if (fe.name.equals(file)) { //to compare actual value not address
                    fileFound = true;
                    if (fe.flag ==1){
                        throw new FileNotFoundException("File is deleted");
                    }
                    break;
                }
            }
            if (!fileFound) {
                throw new FileNotFoundException("File doesn't exist in Filesystem");
            }
            byte[] fileData = new byte[fe.length];
            fs.seek(fe.start);
            fs.read(fileData);
            String fileContent = new String(fileData, StandardCharsets.UTF_8);
            System.out.println(fileContent);
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
    static void rmfs(String fsName, String filename){
        try (RandomAccessFile fs = new RandomAccessFile(fsName, "rw")) {
            
            fs.seek(0);
            byte[] headerBytes = new byte[64];
            fs.readFully(headerBytes);
            Header h = Header.unpack(headerBytes);

            boolean found = false;
            for (int i = 0; i < 32; i++) {
                fs.seek(64 + i * 62);
                byte[] entryBytes = new byte[64];
                fs.read(entryBytes);
                
                FileEntry fe = FileEntry.unpack(entryBytes);

                if (fe.name.equals(filename) && !fe.isDeleted()) {
                    fe.flag = 1;
                    fs.seek(64 + i * 64);
                    fs.write(fe.pack());
                    found = true;
                    break;
                }
            }
            if (!found) {
                throw new FileNotFoundException("File '" + filename + "' not found or already deleted");
            }
            h.fileCount -= 1;
            h.deletedFiles += 1;

            fs.seek(0);
            fs.write(h.pack());

            System.out.println("File '" + filename + "' was deleted");

        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
    static void dfrgfs(String fsName) {
        try (RandomAccessFile fs = new RandomAccessFile(fsName, "rw")) {

            fs.seek(0);
            byte[] headerBytes = new byte[64];
            fs.readFully(headerBytes);
            Header h = Header.unpack(headerBytes);

            List<FileEntry> activeFiles = new ArrayList<>();
            int numberDeleted = 0;
            int bytesDeleted = 0;


            for (int i = 0; i < 32; i++) {
                fs.seek(64 + i * 64);
                byte[] entryBytes = new byte[64];
                fs.read(entryBytes);
                FileEntry fe = FileEntry.unpack(entryBytes);

                if (!fe.name.equals("") && !fe.isDeleted()) {
                    activeFiles.add(fe);
                }
                if (!fe.name.equals("") && fe.isDeleted()) {
                    numberDeleted += 1;
                    bytesDeleted += fe.length;
                }
            }
            int currentOffset = 2112;
            for (FileEntry activeFile : activeFiles) {
                byte[] data = new byte[activeFile.length];
                fs.seek(activeFile.start);
                fs.read(data);

                activeFile.start = currentOffset;

                fs.seek(currentOffset);
                fs.write(data);

                int padding = (64 - activeFile.length % 64 ) % 64;
                if (padding > 0) {
                    fs.write(new byte[padding]);
                }
                currentOffset += activeFile.length + padding;
            }
            fs.seek(64);
            fs.write(new byte[32 * 64]);

            for (int i = 0; i < activeFiles.size(); i++) {
                fs.seek(64 + i * 64);
                fs.write(activeFiles.get(i).pack());
            }

            h.fileCount = activeFiles.size();
            h.nextFreeOffset = currentOffset;
            h.freeEntryOffset = (64 + 64 * activeFiles.size());
            h.deletedFiles = 0;
            // write and pack header
            fs.seek(0);
            fs.write(h.pack());
            fs.setLength(currentOffset);

            System.out.println("Removed " + numberDeleted + " deleted file(s), freed " + bytesDeleted + " bytes");
        
        } catch (IOException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }
}

class Header {

    private static final String MAGIC = "ZVFSDSK1";

    public int version = 1;
    public int flags = 0;
    public int fileCount = 0;
    public int fileCapacity = 32;
    public int fileEntrySize = 64;
    public int fileTableOffset = 64;
    public int dataStartOffset = 2112;
    public int nextFreeOffset = 2112;
    public int freeEntryOffset = 64;
    public int deletedFiles = 0;

    public Header() {}

    public byte[] pack() {
        ByteBuffer buf = ByteBuffer.allocate(64);
        buf.order(ByteOrder.BIG_ENDIAN);

        buf.put(MAGIC.getBytes(StandardCharsets.US_ASCII));
        buf.put((byte) version);
        buf.put((byte) flags);
        buf.putShort((short) 0);
        buf.putShort((short) fileCount);
        buf.putShort((short) fileCapacity);
        buf.putShort((short) fileEntrySize);
        buf.putShort((short) 0);
        buf.putInt(fileTableOffset);
        buf.putInt(dataStartOffset);
        buf.putInt(nextFreeOffset);
        buf.putInt(freeEntryOffset);
        buf.putShort((short) deletedFiles);
        buf.put(new byte[26]);

        return buf.array();
    }

    public static Header unpack(byte[] bytes) {
        ByteBuffer buf = ByteBuffer.wrap(bytes);
        buf.order(ByteOrder.BIG_ENDIAN);

        Header h = new Header();

        byte[] magicBytes = new byte[8];
        buf.get(magicBytes);
        String magic = new String(magicBytes, StandardCharsets.US_ASCII);
        if (!magic.equals(MAGIC)) {
            throw new IllegalArgumentException("Invalid filesystem magic header.");
        }

        h.version = buf.get() & 0xFF;
        h.flags = buf.get() & 0xFF;
        buf.getShort();
        h.fileCount = buf.getShort() & 0xFFFF;
        h.fileCapacity = buf.getShort() & 0xFFFF;
        h.fileEntrySize = buf.getShort() & 0xFFFF;
        buf.getShort();
        h.fileTableOffset = buf.getInt();
        h.dataStartOffset = buf.getInt();
        h.nextFreeOffset = buf.getInt();
        h.freeEntryOffset = buf.getInt();
        h.deletedFiles = buf.getShort() & 0xFFFF;

        return h;
    }
}

class FileEntry {

    public String name = "";
    public int start = 0;
    public int length = 0;
    public int type = 0;
    public int flag = 0;
    public long created = 0;

    public FileEntry() {}

    public boolean isDeleted() {
        return flag == 1;
    }

    public byte[] pack() {
        ByteBuffer buf = ByteBuffer.allocate(64);
        buf.order(ByteOrder.BIG_ENDIAN);

        byte[] nameBytes = name.getBytes(StandardCharsets.UTF_8);
        if (nameBytes.length > 31) {
            throw new IllegalArgumentException("File name too long (max 31 chars).");
        }

        buf.put(nameBytes);
        buf.put((byte) 0);
        for (int i = nameBytes.length + 1; i < 32; i++) buf.put((byte) 0);

        buf.putInt(start);
        buf.putInt(length);
        buf.put((byte) type);
        buf.put((byte) flag);
        buf.putShort((short) 0);
        buf.putLong(created);
        buf.put(new byte[12]);

        return buf.array();
    }

    public static FileEntry unpack(byte[] bytes) {
        ByteBuffer buf = ByteBuffer.wrap(bytes);
        buf.order(ByteOrder.BIG_ENDIAN);

        FileEntry e = new FileEntry();

        byte[] nameBytes = new byte[32];
        buf.get(nameBytes);

        int end = 0;
        while (end < 32 && nameBytes[end] != 0) end++;
        e.name = new String(Arrays.copyOf(nameBytes, end), StandardCharsets.UTF_8);

        e.start = buf.getInt();
        e.length = buf.getInt();
        e.type = buf.get() & 0xFF;
        e.flag = buf.get() & 0xFF;

        buf.getShort();
        e.created = buf.getLong();

        return e;
    }
}
//final line added