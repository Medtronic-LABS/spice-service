package com.mdtlabs.coreplatform.spiceservice;

import com.amazonaws.services.s3.AmazonS3;
import com.google.cloud.storage.Storage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage.AnalyticsStorageService;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage.GcsAnalyticsStorageService;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage.S3AnalyticsStorageService;

/**
 * Selects the in-app analytics storage provider from {@code STORAGE_PROVIDER}
 * ({@code s3} or {@code gcs}).
 * <p>
 * Clients are provided by {@link AwsConfig} and {@link GcsConfig}.
 * </p>
 */
@Configuration
public class AnalyticsStorageConfig {

    /**
     * S3-backed analytics uploads. Active when {@code STORAGE_PROVIDER} is unset
     * or {@code s3}, so existing AWS environments keep working with no config change.
     *
     * @param amazonS3 the shared S3 client from {@link AwsConfig}
     * @return S3 analytics storage
     */
    @Bean
    @ConditionalOnProperty(name = "application.storage.provider", havingValue = Constants.STORAGE_PROVIDER_S3,
            matchIfMissing = true)
    public AnalyticsStorageService s3AnalyticsStorageService(AmazonS3 amazonS3) {
        Logger.logInfo("In-app analytics storage provider=" + Constants.STORAGE_PROVIDER_S3);
        return new S3AnalyticsStorageService(amazonS3);
    }

    /**
     * GCS-backed analytics uploads for GCP-hosted environments.
     *
     * @param storage the GCS client from {@link GcsConfig}
     * @return GCS analytics storage
     */
    @Bean
    @ConditionalOnProperty(name = "application.storage.provider", havingValue = Constants.STORAGE_PROVIDER_GCS)
    public AnalyticsStorageService gcsAnalyticsStorageService(Storage storage) {
        Logger.logInfo("In-app analytics storage provider=" + Constants.STORAGE_PROVIDER_GCS);
        return new GcsAnalyticsStorageService(storage);
    }
}
