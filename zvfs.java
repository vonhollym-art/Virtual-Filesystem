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
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}

// file entry class and data class

