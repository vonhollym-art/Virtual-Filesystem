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
if sys.argv[1] == "mkfs":
    mkfs(sys.argv[2])
else: 
    raise NameError("Command not found.")

print("test")