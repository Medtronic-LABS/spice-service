package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import java.nio.file.Path;
import java.util.UUID;

import com.mdtlabs.coreplatform.spiceservice.common.Constants;

/**
 * Sanitizes client-supplied filenames and builds object-storage paths for
 * in-app analytics uploads.
 */
public final class AnalyticsFileNames {

    private static final String SAFE_FILENAME_PATTERN = "[^a-zA-Z0-9._-]";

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
