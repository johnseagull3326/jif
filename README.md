# JIF - JohnSeagull Image Format

JIF a pretty basic image codec that is very customizable. I don't expect this to compete with major formsts, but it is entertaining to work on it and watch it spectacularly fail sometimes.

## Features:

### 16 Byte header
- 3 magic bytes for identification - `0x4A 0x55 0x44`
- 1 version byte - currently `0x05`
- Width and Height stored as big-endian shorts
- 8 extra flags for various information for the decoder.

### Chroma Subsampling

Blue Chroma and Read Chroma data is stored at a variable ratio to the value data.

### RLE

Standard run-length encoding using 0xFF as a flag for signalling a run. Any natural 0xFF value is decreased to a 0xFE before compression.

### Close Enough Encoding

Takes pixels with variably similar values and merges them into a RLE run using the first value. Fancy CEE takes the average of the run and uses that instead.

### The app itself

Powered by JavaFX, the app has a user-friendly design with very granular encoding settings and an option to export a bitmap file from a compressed .jif file.


## Building:

To build this app on your own machine, clone the repository and run the build command for your desired package.

For a portable build, run this:
```ps
./gradlew jPackageImage -Pportable=true
```
For an installable build, run this:
```ps
./gradlew jPackage  
```

## Dependancies
> [!NOTE]
> These are only required if you're building the app yourself. Packages from the GitHub Releases will include these.
- GSON 2.11
- [FigManager](https://github.com/johnseagull3326/figmanager) 3.0
- JavaFX 21.0.6
  - `javafx.controls`
  - `javafx.swing`
  - `javafx.fxml`
- Java 21

