package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import java.io.File;

/**
 * Storage provider for in-app analytics file uploads.
 * <p>
 * Implementations write the local file to the configured bucket/folder on S3 or GCS.
 * Scoped to the in-app-analytics path only.
 * </p>
 */
public interface AnalyticsStorageService {

    /**
     * Uploads a local file to the configured analytics bucket, under the configured folder and a
     * {@code YYYY/MM/DD} (UTC upload date) sub-folder.
     *
     * @param file       the local file to upload
     * @param objectName sanitized object name (no path separators)
     * @return a URL or identifier for the stored object
     */
    String upload(File file, String objectName);
}
