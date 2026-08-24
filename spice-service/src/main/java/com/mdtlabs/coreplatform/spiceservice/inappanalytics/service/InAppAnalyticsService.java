package com.mdtlabs.coreplatform.spiceservice.inappanalytics.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Service interface for handling in-app analytics file uploads.
 * <p>
 * Uploads are written to the storage provider selected by
 * {@code application.storage.provider} (Amazon S3 or Google Cloud Storage).
 * </p>
 *
 * @author Ragul Venkatesan
 * @since May 14, 2024
 */
public interface InAppAnalyticsService {

    /**
     * Uploads a file to the configured analytics storage provider.
     * <p>
     * Accepts a file as a {@link MultipartFile}, writes it to a sanitized temp
     * file, and uploads it to the configured bucket/folder. Returns a URL or
     * identifier for the stored object.
     * </p>
     *
     * @param multipartFile The file to be uploaded, encapsulated as a {@link MultipartFile}.
     * @return The URL of the uploaded file, as a {@link String}.
     */
    String uploadFileInS3(MultipartFile multipartFile);
}
