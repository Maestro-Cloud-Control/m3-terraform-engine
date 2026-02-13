package team.syndicate.terraform.engine.utils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

public final class FileUtils {

    // Limit the single error to ~2KB (approx 20-30 lines of context).
    // This prevents one massive error description from bloating the DB.
    private static final int MAX_SINGLE_ERROR_SIZE = 2048;

    private FileUtils() {
        throw new UnsupportedOperationException("Class is not designed for an instantiation");
    }

    public static boolean clearDirectory(final Path directoryPath) {
        try (Stream<Path> walk = Files.walk(directoryPath)) {
            return walk.sorted(Comparator.reverseOrder())
                    .allMatch(FileUtils::deleteFile);
        } catch (Exception e) {
            return false;
        }
    }

    private static boolean deleteFile(final Path filePath) {
        try {
            return filePath.toFile().delete();
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean isFileEmpty(final Path filePath) {
        try {
            return filePath == null || !Files.exists(filePath) || Files.size(filePath) == 0;
        } catch (Exception e) {
            throw new RuntimeException("Failed to check if file is empty: " + filePath, e);
        }
    }

    public static boolean isFileNotEmpty(final Path filePath) {
        return !isFileEmpty(filePath);
    }

    public static String extractFirstError(final Path errorFilePath) {
        if (isFileEmpty(errorFilePath)) {
            return "";
        }

        try {
            // Optimization: If file is tiny, just return it.
            if (Files.size(errorFilePath) < 500) {
                return Files.readString(errorFilePath, StandardCharsets.UTF_8);
            }

            final StringBuilder sb = new StringBuilder(MAX_SINGLE_ERROR_SIZE);
            boolean firstErrorFound = false;

            try (final BufferedReader reader = Files.newBufferedReader(errorFilePath, StandardCharsets.UTF_8)) {
                String line;
                while ((line = reader.readLine()) != null) {
                    // Check for the start of an error block
                    if (line.startsWith("Error:")) {
                        if (firstErrorFound) {
                            // We found a SECOND error. Stop here.
                            sb.append(System.lineSeparator())
                                    .append("... [Multiple errors found. Check full logs in storage] ...");
                            return sb.toString();
                        }

                        firstErrorFound = true;
                    }
                    // If we are currently capturing the first error...
                    if (firstErrorFound) {
                        // Safety Check: Don't let the first error get too huge
                        if (sb.length() + line.length() > MAX_SINGLE_ERROR_SIZE) {
                            sb.append(System.lineSeparator())
                                    .append("... [Error description truncated. Check full logs] ...");
                            return sb.toString();
                        }

                        sb.append(line).append(System.lineSeparator());
                    }
                }
            }
            // Fallback: If we scanned the whole file and found NO "Error:" pattern
            // (e.g., Terraform Panic, Segmentation Fault, or non-standard output),
            // we return the tail of the log so the user sees *something*.
            if (sb.isEmpty()) {
                return extractTail(errorFilePath);
            }

            return sb.toString();
        } catch (IOException e) {
            return "Failed to read error log: " + e.getMessage();
        }
    }

    // Helper to get the last 2KB of the file (Fallback mechanism)
    private static String extractTail(final Path path) throws IOException {
        try (final RandomAccessFile randomAccessFile = new RandomAccessFile(path.toFile(), "r")) {
            long length = randomAccessFile.length();
            long start = Math.max(0, length - MAX_SINGLE_ERROR_SIZE);

            randomAccessFile.seek(start);
            final byte[] bytes = new byte[(int) (length - start)];
            randomAccessFile.readFully(bytes);

            return "[No standard 'Error:' pattern found. Showing log tail]:" +
                    System.lineSeparator() +
                    new String(bytes, StandardCharsets.UTF_8);
        }
    }
}
