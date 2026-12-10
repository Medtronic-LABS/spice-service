package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import java.io.File;
import java.time.Clock;
import java.time.LocalDate;

import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import org.springframework.beans.factory.annotation.Value;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;

/**
 * Uploads in-app analytics files to Google Cloud Storage using Application
 * Default Credentials ({@code GOOGLE_APPLICATION_CREDENTIALS}).
 */
public class GcsAnalyticsStorageService implements AnalyticsStorageService {

    @Value("${application.bucket.name}")
    private String bucketName;

    @Value("${application.bucket.in-app-analytics-folder}")
    private String folder;

    private final Storage storage;

    private Clock clock = Clock.systemUTC();

    public GcsAnalyticsStorageService(Storage storage) {
        this.storage = storage;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String upload(File file, String objectName) {
        String objectPath = AnalyticsFileNames.objectPath(folder, LocalDate.now(clock), objectName);
        try {
            if (bucketName == null || bucketName.isBlank()) {
                throw new IllegalStateException("Analytics storage bucket is not configured GCS");
            }
            BlobId blobId = BlobId.of(bucketName, objectPath);
            BlobInfo blobInfo = BlobInfo.newBuilder(blobId).build();
            storage.createFrom(blobInfo, file.toPath());
            Logger.logInfo("event=in_app_analytics_upload status=success provider=" + Constants.STORAGE_PROVIDER_GCS
                    + " bucket=" + bucketName
                    + " path=" + objectPath);
            return "https://storage.googleapis.com/" + bucketName + "/" + objectPath;
        } catch (Exception exception) {
            Logger.logError("event=in_app_analytics_upload status=failure provider=" + Constants.STORAGE_PROVIDER_GCS
                    + " bucket=" + bucketName
                    + " path=" + objectPath
                    + " error=" + exception.getMessage(), exception);
            throw new SpiceValidation(Constants.IN_APP_ANALYTICS_ERROR_STORAGE, exception.getMessage());
        }
    }
}
