package com.mdtlabs.coreplatform.spiceservice;

import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;

/**
 * Configuration class that provides a bean for the Google Cloud Storage client.
 * The client is authenticated with the service-account JSON at
 * {@code GOOGLE_APPLICATION_CREDENTIALS}, matching the GKE mount pattern.
 * Loaded only when {@code STORAGE_PROVIDER=gcs}.
 */
@Configuration
@ConditionalOnProperty(name = "application.storage.provider", havingValue = Constants.STORAGE_PROVIDER_GCS)
public class GcsConfig {

    /**
     * Builds a GCS client from the mounted service-account key.
     *
     * @return the Google Cloud Storage client
     */
    @Bean
    public Storage googleCloudStorage() {
        try {
            Storage storage = StorageOptions.getDefaultInstance().getService();

            Logger.logInfo("GCS client initialized using Application Default Credentials");

            return storage;
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Failed to initialize GCS client using Application Default Credentials",
                    exception);
        }
    }
}
