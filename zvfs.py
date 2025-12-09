import sys
import time
from struct import unpack, pack
import os
import datetime

def mkfs(fs):
    header= pack(">8sBBHHHHHLLLLH26x", b"ZVFSDSK1", 1,0,0,0,32,64,0,64,2112,2112,0,0)
    file_entry = pack("2048x") 
    with open(fs, "wb") as fsfile: 
        fsfile.write(header)
        fsfile.write(file_entry)
    print(f"File system named {fs} created.")
    return

def gifs(fs):
    if not os.path.exists(fs):
        raise ValueError(f"{fs} doesn't exist yet")
    with open(fs, "rb") as f:
        header = f.read(64)
        magic, version, flags, reserved0, file_count, file_capacity, file_entry_size, reserved1, \
            file_table_offset, data_start_offset, next_free_offset, free_entry_offset, deleted_files = \
            unpack(">8sBBHHHHHLLLLH26x", header)
        print(f"Filesystem: {fs}")
        print(f"Files present: {file_count}")
        print(f"Free entries: {32-(file_count + deleted_files)}")
        print(f"Deleted files: {deleted_files}")
        print(f"Total size: {os.path.getsize(fs)} bytes")


def addfs(fs, filename):
    with open(fs, "rb+") as f:
        header = f.read(64)

        magic, version, flags, reserved0, file_count, file_capacity, file_entry_size, reserved1, \
            file_table_offset, data_start_offset, next_free_offset, free_entry_offset, deleted_files = \
            unpack(">8sBBHHHHHLLLLH26x", header)

        if magic != b"ZVFSDSK1":
            raise ValueError("Invalid filesystem magic.")

        if file_count >= file_capacity:
            raise ValueError("Filesystem is full.")

        f.seek(file_table_offset)
        replace_deleted = 0

        for i in range(file_capacity):
            entry_bytes = f.read(file_entry_size)
            name_bytes, start_offset_unused, length_unused, type_field, deleted_flag_entry, reserved0, created_unused = \
                unpack(">32sLLBBHQ12x", entry_bytes)

            name_str = name_bytes.split(b"\x00", 1)[0].decode("utf-8")

            if name_str == "" or deleted_flag_entry == 1:
                free_entry_offset = file_table_offset + i * file_entry_size
                if deleted_flag_entry == 1:
                    replace_deleted = 1
                break

        with open(filename, "rb") as f_src:
            content = f_src.read()

        length = len(content)

        start_offset = next_free_offset

        if start_offset % 64 != 0:
            start_offset = ((start_offset // 64) + 1) * 64

        padding = (64 - length % 64) % 64
        content += b"\x00" * padding
        name_bytes = filename.encode("utf-8")[:31] + b"\x00"  # truncate to 31 + null byte
        file_type = 0
        deleted_flag_entry = 0
        created = int(time.time())

        file_entry_packed = pack(">32sLLBBHQ12x",name_bytes, start_offset, length, file_type, deleted_flag_entry, reserved0, created)
        f.seek(free_entry_offset)
        f.write(file_entry_packed)

        f.seek(start_offset)
        f.write(content)

        file_count += 1
        next_free_offset = start_offset + len(content)
        if replace_deleted == 0:
            free_entry_offset += 64
        else:
            deleted_files -= 1
        if free_entry_offset == 2112:
            free_entry_offset = 0

        f.seek(0)
        header_updated = pack(">8sBBHHHHHLLLLH26x",magic, version, flags, reserved0, file_count, file_capacity, file_entry_size, reserved1, file_table_offset, data_start_offset, next_free_offset, free_entry_offset, deleted_files)
        f.write(header_updated)

def catfs(fs, filename):
    with open(fs, "rb") as f:
        header = f.read(64)

        magic, version, flags, reserved0, file_count, file_capacity, file_entry_size, reserved1, \
            file_table_offset, data_start_offset, next_free_offset, free_entry_offset, deleted_files = \
            unpack(">8sBBHHHHHLLLLH26x", header)

        if magic != b"ZVFSDSK1":
            raise ValueError("Invalid filesystem magic.")

        f.seek(file_table_offset)


        for i in range(file_capacity):
            entry_bytes = f.read(file_entry_size)
            if len(entry_bytes) < file_entry_size:
                break

            name_bytes, start_offset, length, type_field, deleted_flag, reserved0, created = unpack(">32sLLBBHQ12x", entry_bytes)
            name_str = name_bytes.split(b"\x00", 1)[0].decode("utf-8")
            if name_str == filename and deleted_flag == 0:
                f.seek(start_offset)
                content = f.read(length)
                print(content.decode("utf-8"))
                return

        raise FileNotFoundError(f"File '{filename}' not found in filesystem.")

def getfs(fs, file):
    with open(fs, "rb") as fsfile:
        content = fsfile.read()
        header, entries, data  = content[:64], content[64:2112], content[2112:]
        file_entries = [entries[i:i+64] for i in range(0, 2048, 64)] #you could alo end the loop until the next free entry
        file_found = False
        for entry in file_entries: 
            raw_name = unpack(">32s", entry[:32])[0]
            entry_name = raw_name.split(b"\x00", 1)[0].decode("utf-8")
            if entry_name == file: 
                byte_offset = unpack(">L", entry[32:36])[0]
                filesize = unpack(">L", entry[36:40])[0]  
                file_found = True
                file_deleted = entry[41]

                if file_deleted == 1:
                    raise ValueError(f"File '{file}' was deleted and can't be restored")
                
        if not file_found:
            raise ValueError(f"{file} doesn't exist.")
        filedata = content[byte_offset:byte_offset + filesize]

    with open(file, "wb") as f:
        f.write(filedata)
    print(f"{file} was restored")

def lsfs(fs):
    with open(fs, "rb") as fsfile:
        content = fsfile.read()
    header, entries = content[:64], content[64:2112]
    free_entry_offset = unpack(">L",header[32:36])[0]
    file_entries = [entries[i:i+64] for i in range(0, free_entry_offset, 64)]
    for entry in file_entries: 
        if entry[41] == 1:
            continue
        raw_name = unpack(">32s", entry[:32])[0]
        entry_name = raw_name.split(b"\x00", 1)[0].decode("utf-8")
        filesize = unpack(">L", entry[36:40])[0] 
        t = unpack(">Q", entry[44:52])[0]
        t_datetime = datetime.datetime.fromtimestamp(t)
        t_readable = t_datetime.strftime('%Y-%m-%d %H:%M:%S')
        print(f"filename:{entry_name}, file size: {filesize} bytes, creation: {t_readable}")

def rmfs(fs, filename):
    with open(fs, "rb+") as fsfile:
        content = fsfile.read()

    header = content[:64]
    entries = content[64:2112]
    data = content[2112:]
    
    magic, version, flags, reserved0, file_count, file_capacity, file_entry_size, reserved1, \
        file_table_offset, data_start_offset, next_free_offset, free_entry_offset, deleted_files = \
        unpack(">8sBBHHHHHLLLLH26x", header)

    entries_list = [entries[i:i+64] for i in range(0, 2048, 64)]
    found = False

    for index, entry in enumerate(entries_list):
        name_entry, start_offset, length, type_file, flag, \
            reserved0, created_time = \
                unpack(">32sLLBBHQ12x", entry)
        look_for_file_name = name_entry.split(b"\x00", 1)[0].decode("utf-8")

        if look_for_file_name == filename and flag == 0:
            flag = 1
            entries_list[index] = pack(">32sLLBBHQ12x", name_entry, start_offset, length, type_file, flag, reserved0, created_time)

            found = True
            break

    if not found:
        raise FileNotFoundError(f"File '{filename}' not found or already deleted")
    
    file_count -= 1
    deleted_files += 1
    header_new = pack(">8sBBHHHHHLLLLH26x", magic, version, flags, reserved0, file_count, file_capacity, file_entry_size, reserved1, \
        file_table_offset, data_start_offset, next_free_offset, free_entry_offset, deleted_files)

    with open(fs, "wb") as writer:
        writer.write(header_new)
        writer.write(b"".join(entries_list))
        writer.write(data)

    print(f"File: '{filename}' was deleted")

def dfrgfs(fs):

    with open(fs, "rb+") as fsfile:
        content = fsfile.read()

    header = content[:64]
    entries = content[64:2112]
    data = content[2112:]
    
    magic, version, flags, reserved0, file_count, file_capacity, file_entry_size, reserved1, \
        file_table_offset, data_start_offset, next_free_offset, free_entry_offset, deleted_files = \
        unpack(">8sBBHHHHHLLLLH26x", header)

    # Change Data
    entries_list = [entries[i:i+64] for i in range(0, 2048, 64)]
    active_files = []
    deleted_bytes = 0

    for index, entry in enumerate(entries_list):
        name_entry, start_offset, length, type_file, flag, reserved0, created_time = \
            unpack(">32sLLBBHQ12x", entry)
        
        if flag == 0 and name_entry.split(b"\x00", 1)[0] != b"":
            file_data = content[start_offset : start_offset + length]
            active_files.append((index, name_entry, length, type_file, reserved0, created_time, file_data))
        elif flag == 1:
            deleted_bytes += length
            
            
    new_data = b""
    current_offset = data_start_offset
    new_entries_list = []

    for index, name_entry, length, type_file, reserved0, created_time, file_data in active_files:
        align = (64 - (length % 64)) % 64
        new_data += file_data + b"\x00" * align

        entry = pack(">32sLLBBHQ12x", name_entry, current_offset, length, type_file, 0, reserved0, created_time)
        new_entries_list.append(entry)
        
        current_offset += length + align

    while len(new_entries_list) < 32:
        empty_entry = pack(">32sLLBBHQ12x", b"", 0, 0, 0, 1, 0, 0)
        new_entries_list.append(empty_entry)

    # change Header
    new_file_count = len(active_files)
    new_next_free_offset = current_offset
    new_deleted_files = 0

    if new_file_count == file_capacity:
        new_free_entry_offset = 0
    else:
        new_free_entry_offset = file_table_offset + new_file_count * file_entry_size

    new_header = pack(">8sBBHHHHHLLLLH26x", magic, version, 0, reserved0, new_file_count, file_capacity, file_entry_size, reserved1, \
        file_table_offset, data_start_offset, new_next_free_offset, new_free_entry_offset, new_deleted_files)
    
    with open(fs, "wb") as writer:
        writer.write(new_header)
        writer.write(b"".join(new_entries_list))
        writer.write(new_data)

    print(f"Removed {deleted_files} deleted file(s), freed {deleted_bytes} bytes")

if sys.argv[1] == "mkfs":
    mkfs(sys.argv[2])
elif sys.argv[1] == "gifs":
    gifs(sys.argv[2])
elif sys.argv[1] == "getfs":
    getfs(sys.argv[2], sys.argv[3])
elif sys.argv[1] == "addfs":
    addfs(sys.argv[2], sys.argv[3])
elif sys.argv[1] == "catfs":
    catfs(sys.argv[2], sys.argv[3])
elif sys.argv[1] == "lsfs":
    lsfs(sys.argv[2])
elif sys.argv[1] == "rmfs":
    rmfs(sys.argv[2], sys.argv[3])
elif sys.argv[1] == "dfrgfs":
    dfrgfs(sys.argv[2])
else: 
    raise NameError("Command not found.")

#calls:
    #python zvfs.py mkfs filesystem1.zvfs
    #echo Hello, world! > test_file1.txt
    #echo The weather is nice today > test_file2.txt
    #python zvfs.py addfs filesystem1.zvfs test_file1.txt
    #python zvfs.py addfs filesystem1.zvfs test_file2.txt
    #python zvfs.py lsfs filesystem1.zvfs
    #python zvfs.py catfs filesystem1.zvfs test_file1.txt
    #rm test_file1.txt
    #python zvfs.py getfs filesystem1.zvfs test_file1.txt
    #python zvfs.py gifs filesystem1.zvfs
