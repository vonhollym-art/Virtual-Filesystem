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

                short fileEntry = 0;
                ByteBuffer f = ByteBuffer.allocate(2048);
                f.order(ByteOrder.BIG_ENDIAN);
                f.putShort(fileEntry);
                byte[] fileEntryBinary = f.array();
                out.write(fileEntryBinary);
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
            this.file_count = 32;
            this.file_capacity = 32;
            this.file_entry_size = 64;
            this.reserved1 = 0;
            this.file_table_offset = 64;
            this.data_start_offset = 2112;
            this.next_free_offset = 2112;
            this.free_entry_offset = 2112;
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
}


