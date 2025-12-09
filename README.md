# Zest Virtual File System

## Fundamental Concept
This project implements a simple virtual filesystem (ZVFS) with tools to create, manipulate, and inspect files within a single container file. The system is designed both in Java and Python, providing similar functionality in both languages. The Java code uses RandomAccessFile for direct byte-level manipulation, while the Python version uses struct for packing/unpacking filesystem structures.

The primary goal is to explore filesystem concepts such as fixed-size file entries, alignment, and metadata management, while providing a simple interface for adding, listing, and reading files.

## General Description
### Core Features:

1. Filesystem creation (`mkfs`)
   - Initializes a new filesystem container.
   - Writes a header including magic bytes, version, file count, capacity, and offsets.
   - Reserves space for 32 fixed-size file entries (64 bytes each in Java; 2048 bytes total in Python).

2. Add file (`addfs`)
   - Inserts a file into the filesystem.
   - Updates the next free offset, ensuring 64-byte alignment of data.
   - Stores file metadata in a FileEntry structure:
       - Name (max 31 characters)
       - Start offset
       - Length
       - Type and flags
       - Creation timestamp
   - Handles deleted entries and free space efficiently.

3. List files (`lsfs` / `gifs`)
   - Lists all active (non-deleted) files.
   - Provides a summary of the filesystem:
       - Total size
       - Number of active files
       - Deleted files
       - Remaining free entries

4. Read file contents (`catfs` / `gifs` detail)
   - Reads the contents of a file from the filesystem.
   - Only accessible if the file is not marked deleted.

## Python Implementation

In contrast to Java, Python enables a function based approach to this assignment. We decided to take advantage of that, considering it increases the readability, facilitates finding mistakes and is to us most familiar. 

In the mkfs function we decided to use the big endian when packing and unpacking for the rest of the assignment. We could have also landed on the small endian, but the big endian seemed more intuitive since the numbers stay in the same order. The print statement was added later on just because it gives the user some confirmation.

When the zvfs.py function is called the argument is checked with if statements and the corresponding function is called. It would have been more elegant to check if the argument has a function and than call that function. However, since the assignment is complex enough we wanted to write our code as comprehensive as possible.

The gifs function unpacks all vlues of the header, eventhough not all of them are used. This way not all values need to be unpacked seperately. At first, we weren't aware of the getsize() function and looped through the filesystem to get
it's size. Later on we replaced it with the getsize() function. 

In the addfs function we implemented some defensive programming. The magic check should always be true since magic is never changed on. It is still useful to have it, if we accidently ever change the magic in our code. 
The first for loop in python determines the next_free_entry_offset. Important to note is that this could be at a deleted file entry slot. So our function overwrites file entry of deleted files. Another way that would have worked, would be to skip the deleted file entries for the time being and replace the for loop with this: 
```python
next_free_entry_offset = file_table_offset + file_entry_size * (deleted_files + file_count)
```
However, out implementation is more efficient. 
Seek is usewd repetitively to facilitate reading from the file and writing in it. In java we will see further use of it.
To determine the data offset, a new variable called start_offset is used . 

Header Structure:
- Stored in the first 64 bytes of the filesystem.
- Contains metadata:
    - Magic identifier "ZVFSDSK1"
    - Version
    - Flags
    - File count and capacity
    - File entry size
    - Offsets for the file table and data area
    - Count of deleted files
- Uses Little Endian in Java, Big Endian in Python (struct.pack/unpack).

FileEntry Structure:
- Each file entry is 64 bytes (Java) / 64+ padding bytes (Python).
- Contains:
    - Name (null-terminated, max 31 chars)
    - Start offset in the filesystem
    - Length of the file
    - Type and flag (deleted or active)
    - Creation timestamp
- Java uses ByteBuffer, Python uses struct.

File Alignment:
- Files are aligned to 64-byte boundaries to simplify storage and reduce fragmentation.
- Padding bytes are written automatically when necessary.

Design Choices:
- Consistent structure between Java and Python implementations.
- Separate handling for:
    - Header metadata
    - File entries
    - File data blocks
- Readable and maintainable by keeping all operations modular:
    - mkfs — create filesystem
    - addfs — add file
    - lsfs / gifs — list files
    - catfs — read file
- Java leverages object-oriented design (Header and FileEntry classes) for clarity.
- Python is procedural but mirrors Java’s structures using struct for binary packing/unpacking.

Usage
-----
Java:
    java zvfs mkfs myfs.zvfs
    java zvfs addfs myfs.zvfs somefile.txt
    java zvfs lsfs myfs.zvfs
    java zvfs gifs myfs.zvfs

Python:
    python zvfs.py mkfs myfs.zvfs
    python zvfs.py addfs myfs.zvfs somefile.txt
    python zvfs.py gifs myfs.zvfs
    python zvfs.py catfs myfs.zvfs somefile.txt

Requirements / Recommendations
------------------------------
- Java: JDK 8+ installed.
- Python: Python 3.6+ installed.
- Recommended editors: VSCode or PyCharm for readability and debugging.
- The filesystem files are binary — avoid manual editing to prevent corruption.

Support
-------
- Questions can be sent to: vonholly.m@gmail.com
- For understanding file layout, tools like a hex editor or Python Tutor can help visualize the contents.

Authors & Acknowledgment
------------------------
- Concept inspired by educational examples in filesystem design and low-level binary manipulation.
- Implementation by Manuel Baur, Moritz Davinghausen, and Martha von Holly.

# AI Calls 

The use of ChatGPT helped us to grasp the idea of the assignment and even more so, it helped us to understand JAVA.

Here is a list of our calls 

## Python implementation 

mkfs: 
- Does the number of digits of an integer need to be equal to the number of bytes when packing it in python?
- Does it matter wich endian to use when packing data into binary in python?
- How exactly does the Big endian work?
- How can i write 26 bytes of 0's in python?
- 