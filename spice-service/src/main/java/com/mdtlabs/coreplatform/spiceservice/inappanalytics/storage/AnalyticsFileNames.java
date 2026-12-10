package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;

/**
 * Sanitizes client-supplied filenames and builds object-storage paths for
 * in-app analytics uploads.
 */
public final class AnalyticsFileNames {

    private static final String SAFE_FILENAME_PATTERN = "[^a-zA-Z0-9._-]";

    private static final DateTimeFormatter DATE_FOLDER_FORMATTER = DateTimeFormatter
            .ofPattern(Constants.IN_APP_ANALYTICS_DATE_FOLDER_FORMAT, Locale.ROOT);

    private AnalyticsFileNames() {
    }

    /**
     * Returns a basename-only, character-safe object name. Path components such as
     * {@code ../} are stripped. If the result is empty or unsafe, a generated name
     * is used instead of the client-supplied value.
     *
     * @param originalFilename the multipart original filename, may be null
     * @return a safe object name that never contains directory separators
     */
    public static String sanitize(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            return generatedName();
        }
        Path path = Path.of(originalFilename);
        Path fileName = path.getFileName();
        if (fileName == null) {
            return generatedName();
        }
        String base = fileName.toString();
        if (base.isBlank() || ".".equals(base) || "..".equals(base)) {
            return generatedName();
        }
        String sanitized = base.replaceAll(SAFE_FILENAME_PATTERN, "_");
        if (sanitized.isBlank() || isDotsAndUnderscoresOnly(sanitized)) {
            return generatedName();
        }
        return sanitized;
    }

    /**
     * Joins a folder prefix with an object name, inserting a slash when needed.
     *
     * @param folder     configured folder, may be null or empty
     * @param objectName sanitized object name
     * @return the full object path
     */
    public static String objectPath(String folder, String objectName) {
        if (folder == null || folder.isBlank()) {
            return objectName;
        }
        return folder.endsWith("/") ? folder.concat(objectName) : folder.concat("/").concat(objectName);
    }

    /**
     * Builds the object path {@code <folder>/YYYY/MM/DD/<objectName>} for the given date. A null or
     * blank folder yields {@code YYYY/MM/DD/<objectName>}.
     *
     * @param folder     configured folder, may be null or empty
     * @param date       the date used for the year/month/day sub-folders
     * @param objectName sanitized object name
     * @return the full object path including the date folders
     */
    public static String objectPath(String folder, LocalDate date, String objectName) {
        return objectPath(objectPath(folder, date.format(DATE_FOLDER_FORMATTER)), objectName);
    }

    /**
     * Removes a trailing {@code .gz} (case-insensitive) from an already sanitized object name, so a
     * gzip upload such as {@code events.json.gz} is stored under its decompressed name {@code events.json}.
     * If no extension is left (e.g. {@code events.gz}), {@code .json} is added, giving {@code events.json}.
     * Falls back to a generated name if nothing meaningful remains.
     *
     * @param objectName sanitized object name
     * @return the name without the gzip suffix
     */
    public static String stripGzipSuffix(String objectName) {
        String suffix = Constants.GZIP_EXTENSION;
        if (objectName == null || objectName.length() < suffix.length()
                || !objectName.regionMatches(true, objectName.length() - suffix.length(), suffix, 0, suffix.length())) {
            return objectName;
        }
        String stripped = objectName.substring(0, objectName.length() - suffix.length());
        if (stripped.isBlank() || isDotsAndUnderscoresOnly(stripped)) {
            return generatedName();
        }
        return stripped.lastIndexOf('.') > 0 ? stripped : stripped + Constants.JSON_EXTENSION;
    }

    private static String generatedName() {
        return Constants.IN_APP_ANALYTICS_FALLBACK_PREFIX + UUID.randomUUID() + Constants.JSON_EXTENSION;
    }

    private static boolean isDotsAndUnderscoresOnly(String value) {
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (character != '.' && character != '_') {
                return false;
            }
        }
        return true;
    }
}
