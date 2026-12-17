package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import java.time.LocalDate;

import com.mdtlabs.coreplatform.commonservice.common.storage.StorageFileNames;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;

/**
 * Object names for in-app analytics uploads: the shared {@link StorageFileNames} rules with the
 * analytics fallback name ({@code analytics-<uuid>.json}) and default {@code .json} extension.
 */
public final class AnalyticsFileNames {

    private AnalyticsFileNames() {
    }

    /**
     * Picks the analytics object name: the sanitized client filename, without {@code .gz} when the
     * upload was gzip and has been inflated.
     *
     * @param originalFilename the multipart original filename, may be null
     * @param gzipped          whether the upload was gzip and has been inflated
     * @return a safe object name that never contains directory separators
     */
    public static String objectName(String originalFilename, boolean gzipped) {
        String name = sanitize(originalFilename);
        return gzipped ? stripGzipSuffix(name) : name;
    }

    /**
     * @see StorageFileNames#sanitize(String, String, String)
     */
    public static String sanitize(String originalFilename) {
        return StorageFileNames.sanitize(originalFilename, Constants.IN_APP_ANALYTICS_FALLBACK_PREFIX,
                Constants.JSON_EXTENSION);
    }

    /**
     * @see StorageFileNames#objectPath(String, String)
     */
    public static String objectPath(String folder, String objectName) {
        return StorageFileNames.objectPath(folder, objectName);
    }

    /**
     * @see StorageFileNames#objectPath(String, LocalDate, String)
     */
    public static String objectPath(String folder, LocalDate date, String objectName) {
        return StorageFileNames.objectPath(folder, date, objectName);
    }

    /**
     * @see StorageFileNames#stripGzipSuffix(String, String, String)
     */
    public static String stripGzipSuffix(String objectName) {
        return StorageFileNames.stripGzipSuffix(objectName, Constants.JSON_EXTENSION,
                Constants.IN_APP_ANALYTICS_FALLBACK_PREFIX);
    }
}
