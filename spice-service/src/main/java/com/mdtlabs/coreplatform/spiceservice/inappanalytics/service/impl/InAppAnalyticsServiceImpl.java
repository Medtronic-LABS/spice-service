package com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.impl;

import java.time.Clock;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.commonservice.common.storage.MultipartFileUploader;
import com.mdtlabs.coreplatform.commonservice.common.storage.ObjectStorage;
import com.mdtlabs.coreplatform.commonservice.common.storage.StoredObject;
import com.mdtlabs.coreplatform.commonservice.common.storage.UploadOptions;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.InAppAnalyticsService;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage.AnalyticsFileNames;

/**
 * <p>
 * Implementation of in-app analytics file upload. Uses the shared
 * {@link MultipartFileUploader} (common-service) to stream the upload to a private temp file and
 * write it to the environment-selected {@link ObjectStorage} (S3 or GCS) under
 * {@code <in-app-analytics-folder>/YYYY/MM/DD/<name>}.
 * </p>
 * <p>
 * The uploaded file may be gzip-compressed. Gzip content is detected by its
 * magic bytes (not by filename or content type), inflated, and stored as the
 * plain file, so the bucket contents are the same whether or not the client
 * compressed the upload.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since May 14, 2024
 */
@Service
public class InAppAnalyticsServiceImpl implements InAppAnalyticsService {

    private final ObjectStorage objectStorage;

    @Value("${application.storage.in-app-analytics.temp-dir}")
    private String tempDirPath;

    @Value("${application.storage.in-app-analytics.max-decompressed-size:200MB}")
    private DataSize maxDecompressedSize;

    @Value("${application.bucket.in-app-analytics-folder}")
    private String folder;

    private Clock clock = Clock.systemUTC();

    private MultipartFileUploader uploader;

    public InAppAnalyticsServiceImpl(ObjectStorage objectStorage) {
        this.objectStorage = objectStorage;
    }

    /**
     * Creates the private, owner-only temp directory once at startup.
     */
    @PostConstruct
    void init() {
        uploader = new MultipartFileUploader(objectStorage, tempDirPath, Constants.IN_APP_ANALYTICS_TEMP_PREFIX,
                clock);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String uploadFileInS3(MultipartFile file) {
        UploadOptions options = new UploadOptions(folder, true, true, maxDecompressedSize,
                AnalyticsFileNames::objectName, Constants.IN_APP_ANALYTICS_LOG_EVENT);
        StoredObject stored = uploader.upload(file, options);
        return uploader.url(stored.objectKey());
    }
}
