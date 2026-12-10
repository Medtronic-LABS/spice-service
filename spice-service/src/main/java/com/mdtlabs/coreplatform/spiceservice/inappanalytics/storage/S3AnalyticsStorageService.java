package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import java.io.File;
import java.time.Clock;
import java.time.LocalDate;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.PutObjectRequest;
import org.springframework.beans.factory.annotation.Value;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;

/**
 * Uploads in-app analytics files to Amazon S3.
 */
public class S3AnalyticsStorageService implements AnalyticsStorageService {

    @Value("${application.bucket.name}")
    private String bucketName;

    @Value("${application.bucket.in-app-analytics-folder}")
    private String folder;

    private final AmazonS3 s3Client;

    private Clock clock = Clock.systemUTC();

    public S3AnalyticsStorageService(AmazonS3 s3Client) {
        this.s3Client = s3Client;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String upload(File file, String objectName) {
        String objectPath = AnalyticsFileNames.objectPath(folder, LocalDate.now(clock), objectName);
        try {
            if (bucketName == null || bucketName.isBlank()) {
                throw new IllegalStateException("Analytics storage bucket is not configured for s3");
            }
            s3Client.putObject(new PutObjectRequest(bucketName, objectPath, file));
            Logger.logInfo("event=in_app_analytics_upload status=success provider=" + Constants.STORAGE_PROVIDER_S3
                    + " bucket=" + bucketName
                    + " path=" + objectPath);
            return s3Client.getUrl(bucketName, objectPath).toString();
        } catch (Exception exception) {
            Logger.logError("event=in_app_analytics_upload status=failure provider=" + Constants.STORAGE_PROVIDER_S3
                    + " bucket=" + bucketName
                    + " path=" + objectPath
                    + " error=" + exception.getMessage(), exception);
            throw new SpiceValidation(Constants.IN_APP_ANALYTICS_ERROR_STORAGE, exception.getMessage());
        }
    }
}
