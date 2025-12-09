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
- Questions can be sent to: marthaannerose.vonholly@gmail.com
- For understanding file layout, tools like a hex editor or Python Tutor can help visualize the contents.

Authors & Acknowledgment
------------------------
- Concept inspired by educational examples in filesystem design and low-level binary manipulation.
- Implementation by Manuel Baur, Moritz Davinghausen, and Martha von Holly.
