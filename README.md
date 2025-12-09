ZVFS — Custom Virtual Filesystem
=================================

Fundamental Concept
-------------------
This project implements a simple virtual filesystem (ZVFS) with tools to create, manipulate, and inspect files within a single container file. The system is designed both in Java and Python, providing similar functionality in both languages. The Java code uses RandomAccessFile for direct byte-level manipulation, while the Python version uses struct for packing/unpacking filesystem structures.

The primary goal is to explore filesystem concepts such as fixed-size file entries, alignment, and metadata management, while providing a simple interface for adding, listing, and reading files.

General Description
-------------------
Core Features:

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

5. Remove Files and defragment filesystem (`rmfs` / `dfrgfs`)
    - delete a file from the filesystem with given Name (mark as deleted)
    -> marks Files as deleted and changes the number of deleted files in the header (does not delete file directly from filesystem)
    - files marked as deleted are going to be removed from fylesystem using defragment method. Entire data space as well as file Entry space is going to be deleted. the remaining files are pushed together to save space.

Implementation Details
----------------------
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
- Uses Big Endian in Java, Big Endian in Python (struct.pack/unpack).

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

## Python Implementation

In contrast to Java, Python enables a function based approach to this assignment. We decided to take advantage of that, considering it increases the readability, facilitates finding mistakes and is to us most familiar. 

In the mkfs function we decided to use the big endian when packing and unpacking for the rest of the assignment. We could have also landed on the small endian, but the big endian seemed more intuitive since the numbers stay in the same order. The print statement was added later on just because it gives the user some confirmation.

When the zvfs.py function is called, the argument is checked with if statements and the corresponding function is called. It would have been more elegant to check if the argument has a function and than call that function. However, since the assignment is complex enough we wanted to write our code as comprehensive as possible.

The gifs function unpacks all values of the header, eventhough not all of them are used. This way not all values need to be unpacked seperately. At first, we weren't aware of the getsize() function and looped through the filesystem to get
it's size. Later on we replaced it with the getsize() function. 

In the addfs function we implemented some defensive programming. The magic check should always be true since magic is never changed on. It is still useful to have it, if we accidently ever change the magic in our code.
The addfs function replaces the file entry of deleted files. This increases efficiency. An implementation that only appends the file entry would have also been possible.
Seek is used repetitively in this function to facilitate reading from the file and writing in it.
Another conscious design choice was to repack the entire header instead of changing specifically the variables that need changing.
The function allows adding two files with the same name to the filesystem, which can cause problems. If your are abitious we encourage you to change this.

To print the content of the file the byte offset of the binary data needs to be found. We did this by looping through each file entry and comparing its name to the one given to the funciton. 

Getfs follows the same structure as catfs, but this time we unpack only the used value. This does hurt the consistency of the code, but encourages readability.

## JAVA Implementation

In the java mkfs function we decided not to create 32 to empty file entry objects. Instead we pack the filesystem with 32*64 0's. 
Again, the print statement encourages usability.

Addfs follows the same structure as the python addfs function, meaning, we are overwriting the file entries of deleted files. 

In the getfs and catfs function an empty File Entry object is created. This is not very elegant, but overwritting it in every loop iteration is easier than creating a new one in every iteration. If runtime opttimization is important to you, we encourage you to iterate the for loop up to the end of the last fileentry instead of iterating it through all 32 file entries.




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
- Questions can be sent to: marthaannerose.vonholly@gmail.com
- For understanding file layout, tools like a hex editor or Python Tutor can help visualize the contents.

Authors & Acknowledgment
------------------------
- Concept inspired by educational examples in filesystem design and low-level binary manipulation.
- Implementation by Manuel Baur, Moritz Davinghausen, and Martha von Holly.


## Showcase solution for python filesystem
------------------------
In some cases on macOS you need to run the `python3` command instead of the `python`command used in this explanation here.


1. Create a new filesystem called filesystem1.zvfs:
```bash
$ python zvfs.py mkfs filesystem1.zvfs
```
```bash
File system named filesystem1.zvfs created.
```

2. Create two test text files:
```bash
$ echo Hello, world! > test_file1.txt
$ echo The weather is nice today > test_file2.txt
```
no output in Command line -> Files were created

3. Add both files to the filesystem:
```bash
$ python zvfs.py addfs filesystem1.zvfs test_file1.txt
$ python zvfs.py addfs filesystem1.zvfs test_file2.txt
```
no output in Command line -> Files were added to filesystem

4. List all filesystem files:
```bash
$ python zvfs.py lsfs filesystem1.zvfs
```
```bash
filename:test_file1.txt, file size: 14 bytes, creation: 2025-12-09 15:53:28
filename:test_file2.txt, file size: 26 bytes, creation: 2025-12-09 15:53:34
```

5. Print contents of test file1.txt from the filesystem:
```bash
$ python zvfs.py catfs filesystem1.zvfs test_file1.txt
```
```bash
Hello, world!

```

6. Delete file test file1.txt from your disk, and restore it from the filesystem:
```bash
$ rm test_file1.txt
$ python zvfs.py getfs filesystem1.zvfs test_file1.txt
```
```bash
test_file1.txt was restored
```

7. Get the information of the filesystem:
```bash
$ python zvfs.py gifs filesystem1.zvfs
```
```bash
Filesystem: filesystem1.zvfs
Files present: 2
Deleted files: 0
Free entries: 30
Total size: 2240 bytes
```

8. Delete test file1.txt from the filesystem, and then get the information of the filesystem and list all
filesystem files:
```bash
$ python zvfs.py rmfs filesystem1.zvfs test_file1.txt
$ python zvfs.py gifs filesystem1.zvfs
$ python zvfs.py lsfs filesystem1.zvfs
```
```bash
File: 'test_file1.txt' was deleted

Filesystem: filesystem1.zvfs
Files present: 1
Deleted files: 1
Free entries: 30
Total size: 2240 bytes

filename:test_file2.txt, file size: 26 bytes, creation: 2025-12-09 15:53:34
```

9. Defragment the filesystem, and then get the information of the filesystem and list all filesystem files:
```bash
$ python zvfs.py dfrgfs filesystem1.zvfs
$ python zvfs.py gifs filesystem1.zvfs
$ python zvfs.py lsfs filesystem1.zvfs
```
```bash
Removed 1 deleted file(s), freed 14 bytes

Filesystem: filesystem1.zvfs
Files present: 1
Deleted files: 0
Free entries: 31
Total size: 2176 bytes

filename:test_file2.txt, file size: 26 bytes, creation: 2025-12-09 15:53:34
```


## Showcase solution for java filesystem
------------------------
start with compiling the java file

0. compile java file:

```bash
$ javac zvfs.java
```
no output to command line
FileEntry.class File was created
Header.class File was created

1. Create a new filesystem called filesystem1.zvfs:
```bash
$ java zvfs mkfs filesystem2.zvfs

Created Filesystem: filesystem2.zvfs
```

2. Test Files already created. Do nothing

3. Add both files to the filesystem:
```bash
$ java zvfs addfs filesystem2.zvfs test_file1.txt
$ java zvfs addfs filesystem2.zvfs test_file2.txt

Added file: test_file1.txt
Added file: test_file2.txt
```
no output in Command line -> Files were added to filesystem

4. List all filesystem files:
```bash
$ java zvfs lsfs filesystem2.zvfs

filename:test_file1.txt, file size: 14 bytes, creation: 2025-12-09 16:11:40
filename:test_file2.txt, file size: 26 bytes, creation: 2025-12-09 16:11:52
```

5. Print contents of test file1.txt from the filesystem:
```bash
$ java zvfs catfs filesystem2.zvfs test_file1.txt
```
```bash
Hello, world!

```

6. Delete file test file1.txt from your disk, and restore it from the filesystem:
```bash
$ rm test_file1.txt
$ java zvfs getfs filesystem2.zvfs test_file1.txt
```
```bash
Restored file: test_file1.txt
```

7. Get the information of the filesystem:
```bash
$ java zvfs gifs filesystem2.zvfs

Filesystem: filesystem2.zvfs
Files present: 2
Deleted files: 0
Free entries: 30
Total size: 2240 bytes
```

8. Delete test file1.txt from the filesystem, and then get the information of the filesystem and list all
filesystem files:
```bash
$ java zvfs rmfs filesystem2.zvfs test_file1.txt
$ java zvfs gifs filesystem2.zvfs
$ java zvfs lsfs filesystem2.zvfs


File 'test_file1.txt' was deleted

Filesystem: filesystem2.zvfs
Files present: 1
Deleted files: 1
Free entries: 30
Total size: 2240 bytes

filename:test_file2.txt, file size: 26 bytes, creation: 2025-12-09 16:11:52
```

9. Defragment the filesystem, and then get the information of the filesystem and list all filesystem files:
```bash
$ java zvfs dfrgfs filesystem2.zvfs
$ java zvfs gifs filesystem2.zvfs
$ java zvfs lsfs filesystem2.zvfs

Removed 1 deleted file(s), freed 14 bytes

Filesystem: filesystem2.zvfs
Files present: 1
Deleted files: 0
Free entries: 31
Total size: 2176 bytes

filename:test_file2.txt, file size: 26 bytes, creation: 2025-12-09 16:11:52
```


# AI Calls 

The use of ChatGPT helped us to grasp the idea of the assignment and even more so, it helped us to understand JAVA.

Here is a list of our calls 
 

- Does the number of digits of an integer need to be equal to the number of bytes when packing it in python?
- Does it matter wich endian to use when packing data into binary in python?
- How exactly does the Big endian work?
- How can i write 26 bytes of 0's in python?
- why doesn't "==" work in Java to compare strings?
- how can i unpack multiple variables in one line?
- how do i open a file in java?
- show me how to pack/unpack integers of different digits, booleans, strings and binary in java?

- Understanding boolean logic in if-statements (`&&` and `||`)
- Difference between `List` vs `ArrayList` (interface vs implementation)
- How to use `try-catch` blocks and what `e.printStackTrace()` does
- Understanding `setLength()` method for file truncation after defragmentation
- Calculating 64-byte alignment and padding: `(64 - length % 64) % 64`
- Fixing byte order incompatibility between Python (BIG_ENDIAN) and Java (LITTLE_ENDIAN)
- Adding creation timestamp display in `lsfs` function with DateTimeFormatter
- Understanding `next_free_offset` vs actual filesystem file size
- Best practices for formatting command-line output in Markdown documentation

- why is there a timestamp error in lsfs? (code inserted)
- what is wrong with this line? line 80, in getfs raw_name = struct.unpack("<32s", entry[:32])[0] ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^ struct.error: unpack requires a buffer of 32 bytes
- how can i check most ellegantly if the file wasnt found
- do i need to unpack the filedata for this assignment?
- numbers do not need to be decoded in utf 8, right?
- why does it tell me for the fileEntry class that i need a new file and why doesnt it do that for the header class and how can i leave the fileentry class in the same zvfs file?
- does the comparison work now or is it incorrect? if struct.unpack("<32s", entry[:32])[0] == file:
- what is System.arraycopy()
- why do i even need to copy the binary of the name into a new array?
- how do i convert this in binary in java ASCII b"ZVFSDSK1"
- what does this mean? The declared package "hs25_soco" does not match the expected package ""
- what is the equivilant of s, B, H, L, x from packing in Python, in JAVA?

Thanks for reading this file and using our filesystem.