package com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.cloud.storage.Blob;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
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
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;

@ExtendWith(MockitoExtension.class)
class GcsAnalyticsStorageServiceTest {

    @Mock
    private Storage storage;

    @InjectMocks
    private GcsAnalyticsStorageService gcsAnalyticsStorageService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(gcsAnalyticsStorageService, "bucketName", "analytics-gcs-bucket");
        ReflectionTestUtils.setField(gcsAnalyticsStorageService, "folder", "in-app-analytics/");
    }

    @Test
    void uploadCreatesBlobAndReturnsUrl() throws IOException {
        File file = Files.createTempFile("analytics-test-", ".json").toFile();
        Files.writeString(file.toPath(), "{}");
        doReturn(mock(Blob.class)).when(storage).createFrom(any(BlobInfo.class), any(Path.class));

        try {
            String url = gcsAnalyticsStorageService.upload(file, "events.json");

            Assertions.assertEquals(
                    "https://storage.googleapis.com/analytics-gcs-bucket/in-app-analytics/events.json", url);
            ArgumentCaptor<BlobInfo> captor = ArgumentCaptor.forClass(BlobInfo.class);
            verify(storage).createFrom(captor.capture(), any(Path.class));
            Assertions.assertEquals("analytics-gcs-bucket", captor.getValue().getBucket());
            Assertions.assertEquals("in-app-analytics/events.json", captor.getValue().getName());
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test
    void uploadThrowsWhenBucketMissing() throws IOException {
        ReflectionTestUtils.setField(gcsAnalyticsStorageService, "bucketName", " ");
        File file = Files.createTempFile("analytics-test-", ".json").toFile();
        try {
            Assertions.assertThrows(SpiceValidation.class,
                    () -> gcsAnalyticsStorageService.upload(file, "events.json"));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }

    @Test
    void uploadWrapsProviderFailure() throws IOException {
        File file = Files.createTempFile("analytics-test-", ".json").toFile();
        doThrow(new IOException("permission denied")).when(storage)
                .createFrom(any(BlobInfo.class), any(Path.class));
        try {
            Assertions.assertThrows(SpiceValidation.class,
                    () -> gcsAnalyticsStorageService.upload(file, "events.json"));
        } finally {
            Files.deleteIfExists(file.toPath());
        }
    }
}
