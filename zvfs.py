import sys
import time
from struct import unpack, pack


def mkfs(fs):
    header= pack(">8sBBHHHHHLLLLH26x", b"ZVFSDSK1", 1,0,0,0,32,64,0,64,2112,2112,0,0)
    file_entry = pack("2048x")
    with open(fs, "wb") as fsfile: 
        fsfile.write(header)
        fsfile.write(file_entry)
    print(f"File system named {fs} created.")
    return



def gifs(fs):
    with open(fs, "rb") as f:
        header = f.read(64)

        magic, version, flags, reserved0, file_count, file_capacity, file_entry_size, reserved1, \
            file_table_offset, data_start_offset, next_free_offset, free_entry_offset, deleted_files = \
            unpack(">8sBBHHHHHLLLLH26x", header)

        if magic != b"ZVFSDSK1":
            raise ValueError("Invalid filesystem magic.")

        f.seek(0, 2)
        total_size = f.tell()
        print(f"Filesystem: {fs}")
        print(f"Total size: {total_size} bytes")
        print()

        f.seek(file_table_offset)

        active_files = 0
        free_entries = 0
        deleted_count = deleted_files

        print("Files present (non-deleted):")

        for i in range(file_capacity):
            entry_bytes = f.read(file_entry_size)
            if len(entry_bytes) < file_entry_size:
                break

            name_bytes, start_offset, length, type_field, deleted_flag, reserved0, created = \
                unpack(">32sLLBBHQ12x", entry_bytes)

            name = name_bytes.split(b"\x00", 1)[0].decode("utf-8")

            if name == "":
                free_entries += 1
                continue

            if deleted_flag == 0:
                active_files += 1
                print(f"  {name}")

        remaining_free_entries = free_entries

        print()
        print("Summary:")
        print(f"  Active files: {active_files}")
        print(f"  Deleted files: {deleted_count}")
        print(f"  Remaining free entries: {remaining_free_entries}")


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

        for i in range(file_capacity):
            entry_bytes = f.read(file_entry_size)
            name_bytes, start_offset_unused, length_unused, type_field, deleted_flag_entry, reserved0, created_unused = \
                unpack(">32sLLBBHQ12x", entry_bytes)

            name_str = name_bytes.split(b"\x00", 1)[0].decode("utf-8")

            if name_str == "" or deleted_flag_entry == 1:
                free_entry_offset = file_table_offset + i * file_entry_size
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


if sys.argv[1] == "mkfs":
    mkfs(sys.argv[2])
elif sys.argv[1] == "gifs":
    gifs(sys.argv[2])
elif sys.argv[1] == "addfs":
    addfs(sys.argv[2], sys.argv[3])
elif sys.argv[1] == "catfs":
    catfs(sys.argv[2], sys.argv[3])
else:
    raise NameError("Command not found.")
