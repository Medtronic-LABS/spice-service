package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.PutObjectRequest;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;

@ExtendWith(MockitoExtension.class)
class S3AnalyticsStorageServiceTest {

    @Mock
    private AmazonS3 s3Client;

    @InjectMocks
    private S3AnalyticsStorageService s3AnalyticsStorageService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(s3AnalyticsStorageService, "bucketName", "analytics-bucket");
        ReflectionTestUtils.setField(s3AnalyticsStorageService, "folder", "in-app-analytics/");
    }

    @Test
    void uploadPutsObjectAndReturnsUrl() throws IOException {
        File file = Files.createTempFile("analytics-test-", ".json").toFile();
        Files.writeString(file.toPath(), "{}");
        when(s3Client.getUrl(anyString(), anyString()))
                .thenReturn(URI.create("https://analytics-bucket.s3.amazonaws.com/in-app-analytics/events.json")
                        .toURL());

        try {
            String url = s3AnalyticsStorageService.upload(file, "events.json");

            Assertions.assertEquals("https://analytics-bucket.s3.amazonaws.com/in-app-analytics/events.json", url);
            ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
            verify(s3Client).putObject(captor.capture());
            Assertions.assertEquals("analytics-bucket", captor.getValue().getBucketName());
            Assertions.assertEquals("in-app-analytics/events.json", captor.getValue().getKey());
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test
    void uploadThrowsWhenBucketMissing() throws IOException {
        ReflectionTestUtils.setField(s3AnalyticsStorageService, "bucketName", "");
        File file = Files.createTempFile("analytics-test-", ".json").toFile();
        try {
            Assertions.assertThrows(SpiceValidation.class,
                    () -> s3AnalyticsStorageService.upload(file, "events.json"));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test
    void uploadWrapsProviderFailure() throws IOException {
        File file = Files.createTempFile("analytics-test-", ".json").toFile();
        when(s3Client.putObject(any(PutObjectRequest.class))).thenThrow(new RuntimeException("access denied"));
        try {
            Assertions.assertThrows(SpiceValidation.class,
                    () -> s3AnalyticsStorageService.upload(file, "events.json"));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }
}
