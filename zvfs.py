import sys
import struct

def mkfs(fs):
    header= struct.pack(">8sBBHHHHHLLLLH26x", b"ZVFSDSK1", 1,0,0,0,32,64,0,64,2112,2112,0,0)
    file_entry = struct.pack("2048x") 
    with open(fs, "wb") as fsfile: 
        fsfile.write(header)
        fsfile.write(file_entry)
    print(f"File system named {fs} created.")
    return

def getfs(fs, file):
    with open(fs, "rb") as fsfile:
        content = fsfile.read()
        header, entries, data  = content[:64], content[64:2048], content[2048:]
        file_entries = [entries[i:i+64] for i in range(0, 2048, 64)] #you could alo end the loop until the next free entry
        for entry in file_entries: 
            if struct.unpack("<31s", entry[:31])[0] == file: 
                byte_offset = struct.unpack("<L", entry[32:36])
                filesize = struct.unpack("<L", entry[36:40])
                
            elif entry == 31: 
                raise ValueError(f"{file} doesn't exist.")
        filedata = struct.unpack("<L", data[byte_offset:byte_offset + filesize])
        with open(file, "rb") as f:
            f.write(filedata)
        

            
        




if sys.argv[1] == "mkfs":
    mkfs(sys.argv[2])
elif sys.argv[1] == "getfs":
    gifs(sys.argv[2], sys.argv[3])
else: 
    raise NameError("Command not found.")
