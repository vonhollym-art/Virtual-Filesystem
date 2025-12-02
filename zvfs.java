import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class zvfs {
    
    public static void main(String[] args){
        if (args[0].equals("mkfs")) {
            Header header = new Header();
            try (FileOutputStream out = new FileOutputStream(args[1])) {
                out.write(header.toBytes());
                byte[] fileEntryTable = new byte[2048];
                out.write(fileEntryTable); 
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    // Header is now a subclass inside zvfs
    public static class Header extends zvfs {
        public String magic = "ZVFSDSK1";
        public byte version;
        public byte flags;
        public short reserved0;
        public short file_count;
        public short file_capacity;
        public short file_entry_size;
        public short reserved1;
        public int file_table_offset;
        public int data_start_offset;
        public int next_free_offset;
        public int free_entry_offset;
        public short deleted_files;
        public short reserved2;

        public Header() {
            this.magic = "ZVFSDSK1";
            this.version = 1;
            this.flags = 0;
            this.reserved0 = 0;
            this.file_count = 0;
            this.file_capacity = 32;
            this.file_entry_size = 64;
            this.reserved1 = 0;
            this.file_table_offset = 64;
            this.data_start_offset = 2112;
            this.next_free_offset = 2112;
            this.free_entry_offset = 64;
            this.deleted_files = 0;
            this.reserved2 = 0;         
        }

        public byte[] toBytes() {
            ByteBuffer b = ByteBuffer.allocate(8+1+1+2+2+2+2+2+4+4+4+4+2+26);
            b.order(ByteOrder.BIG_ENDIAN);

            b.put(magic.getBytes(StandardCharsets.US_ASCII));
            b.put(version);
            b.put(flags);
            b.putShort(reserved0);
            b.putShort(file_count);
            b.putShort(file_capacity);
            b.putShort(file_entry_size);
            b.putShort(reserved1);
            b.putInt(file_table_offset);
            b.putInt(data_start_offset);
            b.putInt(next_free_offset);
            b.putInt(free_entry_offset);
            b.putShort(deleted_files);
            b.putShort(reserved2);

            return b.array();
        }
    }

    public static class FileEntry extends zvfs {
        public String name;          // up to 31 chars + null terminator
        public int start_offset;     // 4 bytes
        public int length;           // 4 bytes
        public byte type;            // 0 = regular file
        public byte deleted;         // 0 = active, 1 = deleted
        public short reserved0;      // 2 bytes padding
        public long created;         // UNIX timestamp (8 bytes)
        public byte[] reserved1;     // 12 bytes padding

        public FileEntry() {
            this.name = "";
            this.start_offset = 0;
            this.length = 0;
            this.type = 0;
            this.deleted = 0;
            this.reserved0 = 0;
            this.created = 0;
            this.reserved1 = new byte[12];
        }

        public byte[] toBytes() {
            ByteBuffer b = ByteBuffer.allocate(32 + 4 + 4 + 1 + 1 + 2 + 8 + 12);
            b.order(ByteOrder.BIG_ENDIAN);

            byte[] fixArrayName = new byte[32];          
             // needed because it needs to be fixed 32 bytes long
            byte[] nameInBytes = name.getBytes(StandardCharsets.UTF_8);
            int len = Math.min(nameInBytes.length, 31);  
            System.arraycopy(nameInBytes, 0, fixArrayName, 0, len);
             //System.arraycopy copies name into fix array name
            fixArrayName[len] = 0;    
             // so we know where name ends                    
            b.put(fixArrayName);  

            b.putInt(start_offset);
            b.putInt(length);
            b.put(type);
            b.put(deleted);
            b.putShort(reserved0);
            b.putLong(created);
            b.put(reserved1);

            return b.array();
        }
        // Implement fromBytes function in FileEntry!!

    }
}