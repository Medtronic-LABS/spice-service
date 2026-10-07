package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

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
        setClock("2026-09-30T10:15:00Z");
    }

    private void setClock(String instant) {
        ReflectionTestUtils.setField(s3AnalyticsStorageService, "clock",
                Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }

    private String uploadAndCaptureKey() throws IOException {
        File file = Files.createTempFile("analytics-test-", ".json").toFile();
        when(s3Client.getUrl(anyString(), anyString())).thenReturn(URI.create("https://example.com/key").toURL());
        try {
            s3AnalyticsStorageService.upload(file, "events.json");
            ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
            verify(s3Client).putObject(captor.capture());
            return captor.getValue().getKey();
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test
    void uploadPutsObjectAndReturnsUrl() throws IOException {
        File file = Files.createTempFile("analytics-test-", ".json").toFile();
        Files.writeString(file.toPath(), "{}");
        when(s3Client.getUrl(anyString(), anyString()))
                .thenReturn(URI.create("https://analytics-bucket.s3.amazonaws.com/in-app-analytics/2026/09/30/events.json")
                        .toURL());

        try {
            String url = s3AnalyticsStorageService.upload(file, "events.json");

            Assertions.assertEquals(
                    "https://analytics-bucket.s3.amazonaws.com/in-app-analytics/2026/09/30/events.json", url);
            ArgumentCaptor<PutObjectRequest> captor = ArgumentCaptor.forClass(PutObjectRequest.class);
            verify(s3Client).putObject(captor.capture());
            Assertions.assertEquals("analytics-bucket", captor.getValue().getBucketName());
            Assertions.assertEquals("in-app-analytics/2026/09/30/events.json", captor.getValue().getKey());
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test
    void uploadUsesUtcDateFolderAcrossDayBoundary() throws IOException {
        setClock("2026-09-30T23:59:59Z");
        Assertions.assertEquals("in-app-analytics/2026/09/30/events.json", uploadAndCaptureKey());
    }

    @Test
    void uploadZeroPadsMonthAndDay() throws IOException {
        setClock("2027-01-05T00:00:00Z");
        Assertions.assertEquals("in-app-analytics/2027/01/05/events.json", uploadAndCaptureKey());
    }

    @Test
    void uploadUsesConfiguredFolderWithoutTrailingSlash() throws IOException {
        ReflectionTestUtils.setField(s3AnalyticsStorageService, "folder", "configured-prefix");
        setClock("2026-10-01T00:00:00Z");
        Assertions.assertEquals("configured-prefix/2026/10/01/events.json", uploadAndCaptureKey());
    }

    @Test
    void uploadWithEmptyFolderStartsWithDateFolders() throws IOException {
        ReflectionTestUtils.setField(s3AnalyticsStorageService, "folder", "");
        Assertions.assertEquals("2026/09/30/events.json", uploadAndCaptureKey());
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
