package net.scenariopla.nbtexporter.util;

import java.io.File;

public class FileSystemNamesakes {
    public static final String addIndex(String filename,
                                        final String extension,
                                        final File[] existingFilesArray) {
        for (File existingFile : existingFilesArray) {
            if (existingFile.getName().equals(filename + extension)) {
                int namesakeFilesCount = 1;
                for (File existingFileNamesake : existingFilesArray) {
                    if (existingFileNamesake.getName().startsWith(filename + "_")) {
                        try {
                            int namesakeFileCountSuffix = Integer.parseInt(existingFileNamesake.getName()
                                                                           .replace(filename + "_", "")
                                                                           .replace(extension, ""));
                            namesakeFilesCount = Math.max(namesakeFilesCount,
                                                          namesakeFileCountSuffix + 1);
                        } catch (Exception e) {
                            e.printStackTrace();
                            continue;
                        }
                    }
                }
                filename += String.format("_%d", namesakeFilesCount);
                break;
            }
        }
        return filename + extension;
    }
}
