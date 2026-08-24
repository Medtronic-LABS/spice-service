package com.mdtlabs.coreplatform.spiceservice;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.auth.oauth2.ServiceAccountCredentials;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import org.springframework.beans.factory.annotation.Value;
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

    private static final String GCS_READ_WRITE_SCOPE = "https://www.googleapis.com/auth/devstorage.read_write";

    @Value("${application.storage.gcs.credentials-path}")
    private String credentialsPath;

    /**
     * Builds a GCS client from the mounted service-account key.
     *
     * @return the Google Cloud Storage client
     */
    @Bean
    public Storage googleCloudStorage() {
        if (credentialsPath == null || credentialsPath.isBlank()) {
            throw new IllegalStateException(
                    "application.storage.gcs.credentials-path (GOOGLE_APPLICATION_CREDENTIALS) is not set; "
                            + "required when STORAGE_PROVIDER=gcs");
        }
        Path path = Path.of(credentialsPath);
        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException("GCS credentials file not found or not readable: " + credentialsPath);
        }
        try (InputStream inputStream = new FileInputStream(path.toFile())) {
            GoogleCredentials credentials = GoogleCredentials.fromStream(inputStream)
                    .createScoped(List.of(GCS_READ_WRITE_SCOPE));
            StorageOptions.Builder builder = StorageOptions.newBuilder().setCredentials(credentials);
            if (credentials instanceof ServiceAccountCredentials serviceAccountCredentials) {
                builder.setProjectId(serviceAccountCredentials.getProjectId());
                Logger.logInfo("GCS client using service account=" + serviceAccountCredentials.getClientEmail()
                        + ", project=" + serviceAccountCredentials.getProjectId()
                        + ", credentialsFile=" + credentialsPath);
            }
            return builder.build().getService();
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load GCS credentials from " + credentialsPath, exception);
        }
    }
}
