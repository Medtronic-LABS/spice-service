package com.mdtlabs.coreplatform.spiceservice.inappanalytics.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * <p>
 * An interface that declares a method to upload a file to Amazon S3.
 * The file to be uploaded is received as a MultipartFile.
 * The URL of the uploaded file in the S3 bucket is returned as a string.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since May 14, 2024
 */
public interface InAppAnalyticsService {

    /**
     * Uploads a file to Amazon S3 and converts the MultipartFile into a File object using the
     * convertMultipartFileToFile method.
     * Returns the URL of the uploaded file in the S3 bucket as a string.
     *
     * @param multipartFile The MultipartFile to be uploaded to Amazon S3.
     * @return The URL of the uploaded file in the S3 bucket.
     */
    String uploadFileInS3(MultipartFile multipartFile);
}
