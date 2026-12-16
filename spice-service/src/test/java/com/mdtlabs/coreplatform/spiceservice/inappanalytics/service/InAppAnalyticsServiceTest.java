package com.mdtlabs.coreplatform.spiceservice.inappanalytics.service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.InputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.zip.GZIPOutputStream;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.storage.ObjectStorage;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.impl.InAppAnalyticsServiceImpl;

/**
 * <p>
 * InAppAnalyticsServiceTest class used to test all possible positive
 * and negative cases for all methods and conditions used in InAppAnalyticsService class.
 * Since UHIS-3757 the upload runs through the shared common-service uploader; these cases are the
 * in-app-analytics regression run (folder and date path, gzip inflation, naming, error codes).
 * </p>
 *
 * @author Tamilarasi Shanmugasundaram created on july 03 2024
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InAppAnalyticsServiceTest {

    @InjectMocks
    InAppAnalyticsServiceImpl inAppAnalyticsService;

    @Mock
    private ObjectStorage objectStorage;

    @Mock
    private MultipartFile multipartFile;

    private Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        tempDir = Files.createTempDirectory("in-app-analytics-test-");
        ReflectionTestUtils.setField(inAppAnalyticsService, "tempDirPath", tempDir.toString());
        ReflectionTestUtils.setField(inAppAnalyticsService, "maxDecompressedSize", DataSize.ofMegabytes(200));
        ReflectionTestUtils.setField(inAppAnalyticsService, "folder", "in-app-analytics/");
        ReflectionTestUtils.setField(inAppAnalyticsService, "clock",
                Clock.fixed(Instant.parse("2026-09-30T23:59:59Z"), ZoneOffset.UTC));
        ReflectionTestUtils.invokeMethod(inAppAnalyticsService, "init");
        when(objectStorage.url(anyString()))
                .thenAnswer(invocation -> "https://example-bucket.s3.amazonaws.com/" + invocation.getArgument(0));
    }

    @AfterEach
    void tearDown() throws IOException {
        Files.deleteIfExists(tempDir);
    }

    @Test
    void uploadFileInS3() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("test.txt");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream("Test Content".getBytes()));
        AtomicReference<String> tempPath = new AtomicReference<>();
        doAnswer(invocation -> {
            File localFile = invocation.getArgument(0);
            tempPath.set(localFile.getAbsolutePath());
            Assertions.assertTrue(localFile.exists());
            Assertions.assertTrue(localFile.getAbsolutePath().startsWith(tempDir.toString()));
            Assertions.assertTrue(localFile.getName().startsWith("in-app-analytics-"));
            return null;
        }).when(objectStorage).put(any(File.class), eq(key("test.txt")));

        String response = inAppAnalyticsService.uploadFileInS3(multipartFile);

        Assertions.assertEquals("https://example-bucket.s3.amazonaws.com/" + key("test.txt"), response);
        verify(objectStorage).put(any(File.class), eq(key("test.txt")));
        Assertions.assertFalse(new File(tempPath.get()).exists());
    }

    @Test
    void uploadFileInS3UsesConfiguredFolderWithoutTrailingSlashAndBlankFolder() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("events.json");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream("{}".getBytes()));

        ReflectionTestUtils.setField(inAppAnalyticsService, "folder", "configured-prefix");
        inAppAnalyticsService.uploadFileInS3(multipartFile);
        verify(objectStorage).put(any(File.class), eq("configured-prefix/2026/09/30/events.json"));

        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream("{}".getBytes()));
        ReflectionTestUtils.setField(inAppAnalyticsService, "folder", "");
        inAppAnalyticsService.uploadFileInS3(multipartFile);
        verify(objectStorage).put(any(File.class), eq("2026/09/30/events.json"));
    }

    @Test
    void uploadFileInS3SanitizesPathTraversalFilename() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("../evil.txt");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream("payload".getBytes()));
        AtomicReference<String> tempPath = new AtomicReference<>();
        doAnswer(invocation -> {
            File localFile = invocation.getArgument(0);
            tempPath.set(localFile.getAbsolutePath());
            Assertions.assertTrue(localFile.getAbsolutePath().startsWith(tempDir.toString()));
            return null;
        }).when(objectStorage).put(any(File.class), anyString());

        String response = inAppAnalyticsService.uploadFileInS3(multipartFile);

        Assertions.assertNotNull(response);
        verify(objectStorage).put(any(File.class), eq(key("evil.txt")));
        Assertions.assertFalse(new File(tempPath.get()).exists());
    }

    @Test
    void uploadFileInS3DeletesTempFileWhenUploadFails() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("test.txt");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream("Test Content".getBytes()));
        AtomicReference<String> tempPath = new AtomicReference<>();
        doAnswer(invocation -> {
            tempPath.set(invocation.<File>getArgument(0).getAbsolutePath());
            throw new RuntimeException("access denied");
        }).when(objectStorage).put(any(File.class), anyString());

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> inAppAnalyticsService.uploadFileInS3(multipartFile));

        Assertions.assertEquals(1514, exception.getCode());
        Assertions.assertFalse(new File(tempPath.get()).exists());
    }

    @Test
    void uploadFileInS3ThrowsWhenBucketMissing() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("test.txt");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream("x".getBytes()));
        doThrow(new IllegalStateException("bucket not configured")).when(objectStorage)
                .put(any(File.class), anyString());

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> inAppAnalyticsService.uploadFileInS3(multipartFile));

        Assertions.assertEquals(1514, exception.getCode());
        assertTempDirEmpty();
    }

    @Test
    void uploadFileInS3ThrowsWhenTempWriteFails() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("test.txt");
        when(multipartFile.getInputStream()).thenThrow(new IOException("disk full"));

        Assertions.assertThrows(SpiceValidation.class, () -> inAppAnalyticsService.uploadFileInS3(multipartFile));
        verify(objectStorage, never()).put(any(), anyString());
    }

    @Test
    void uploadFileInS3InflatesGzipAndStripsSuffix() throws IOException {
        String json = "{\"events\":[{\"name\":\"open\"}]}";
        when(multipartFile.getOriginalFilename()).thenReturn("events.json.gz");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream(gzip(json)));
        AtomicReference<String> stored = new AtomicReference<>();
        AtomicReference<String> tempPath = new AtomicReference<>();
        doAnswer(invocation -> {
            File localFile = invocation.getArgument(0);
            tempPath.set(localFile.getAbsolutePath());
            stored.set(Files.readString(localFile.toPath(), StandardCharsets.UTF_8));
            return null;
        }).when(objectStorage).put(any(File.class), anyString());

        inAppAnalyticsService.uploadFileInS3(multipartFile);

        verify(objectStorage).put(any(File.class), eq(key("events.json")));
        Assertions.assertEquals(json, stored.get());
        Assertions.assertFalse(new File(tempPath.get()).exists());
    }

    @Test
    void uploadFileInS3InflatesGzipWithoutGzSuffixKeepsName() throws IOException {
        String json = "{\"a\":1}";
        when(multipartFile.getOriginalFilename()).thenReturn("events.json");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream(gzip(json)));
        AtomicReference<String> stored = new AtomicReference<>();
        doAnswer(invocation -> {
            stored.set(Files.readString(invocation.<File>getArgument(0).toPath(), StandardCharsets.UTF_8));
            return null;
        }).when(objectStorage).put(any(File.class), anyString());

        inAppAnalyticsService.uploadFileInS3(multipartFile);

        verify(objectStorage).put(any(File.class), eq(key("events.json")));
        Assertions.assertEquals(json, stored.get());
    }

    @Test
    void uploadFileInS3PlainGzNameWithoutGzipContentKeepsName() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("events.json.gz");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream("plain".getBytes()));

        inAppAnalyticsService.uploadFileInS3(multipartFile);

        verify(objectStorage).put(any(File.class), eq(key("events.json.gz")));
    }

    @Test
    void uploadFileInS3RejectsCorruptGzip() throws IOException {
        byte[] corrupt = {(byte) 0x1f, (byte) 0x8b, 1, 2, 3, 4, 5};
        when(multipartFile.getOriginalFilename()).thenReturn("events.json.gz");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream(corrupt));

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> inAppAnalyticsService.uploadFileInS3(multipartFile));

        Assertions.assertEquals(1516, exception.getCode());
        verify(objectStorage, never()).put(any(), anyString());
        assertTempDirEmpty();
    }

    @Test
    void uploadFileInS3RejectsGzipOverDecompressedLimit() throws IOException {
        ReflectionTestUtils.setField(inAppAnalyticsService, "maxDecompressedSize", DataSize.ofBytes(10));
        when(multipartFile.getOriginalFilename()).thenReturn("events.json.gz");
        when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream(gzip("x".repeat(1000))));

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> inAppAnalyticsService.uploadFileInS3(multipartFile));

        Assertions.assertEquals(1517, exception.getCode());
        verify(objectStorage, never()).put(any(), anyString());
        assertTempDirEmpty();
    }

    @Test
    void uploadFileInS3HandlesTinyPlainFiles() throws IOException {
        for (byte[] content : new byte[][] {new byte[0], {(byte) 0x1f}}) {
            when(multipartFile.getOriginalFilename()).thenReturn("tiny.json");
            when(multipartFile.getInputStream()).thenReturn(new ByteArrayInputStream(content));
            AtomicReference<Long> size = new AtomicReference<>();
            doAnswer(invocation -> {
                size.set(invocation.<File>getArgument(0).length());
                return null;
            }).when(objectStorage).put(any(File.class), anyString());

            inAppAnalyticsService.uploadFileInS3(multipartFile);

            Assertions.assertEquals(content.length, size.get());
        }
    }

    @Test
    void uploadFileInS3ReportsMidStreamDisconnectAsReadFailureNotInvalidGzip() throws IOException {
        byte[] valid = gzip("{\"events\":[" + "{\"name\":\"open\"},".repeat(2000) + "{}]}");
        when(multipartFile.getOriginalFilename()).thenReturn("events.json.gz");
        when(multipartFile.getInputStream()).thenReturn(disconnectingAfter(valid, valid.length / 2));

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> inAppAnalyticsService.uploadFileInS3(multipartFile));

        Assertions.assertEquals(1513, exception.getCode());
        verify(objectStorage, never()).put(any(), anyString());
        assertTempDirEmpty();
    }

    @Test
    void uploadFileInS3ReportsMidStreamDisconnectOnPlainUploadAsReadFailure() throws IOException {
        byte[] plain = "{\"events\":[]}".repeat(1000).getBytes(StandardCharsets.UTF_8);
        when(multipartFile.getOriginalFilename()).thenReturn("events.json");
        when(multipartFile.getInputStream()).thenReturn(disconnectingAfter(plain, plain.length / 2));

        SpiceValidation exception = Assertions.assertThrows(SpiceValidation.class,
                () -> inAppAnalyticsService.uploadFileInS3(multipartFile));

        Assertions.assertEquals(1513, exception.getCode());
        verify(objectStorage, never()).put(any(), anyString());
        assertTempDirEmpty();
    }

    /**
     * Serves the first {@code limit} bytes, then fails the way a dropped client connection does.
     */
    private static InputStream disconnectingAfter(byte[] content, int limit) {
        return new InputStream() {
            private int position;

            @Override
            public int read() throws IOException {
                if (position >= limit) {
                    throw new EOFException("client disconnected");
                }
                return content[position++] & 0xff;
            }
        };
    }

    private void assertTempDirEmpty() throws IOException {
        try (var files = Files.list(tempDir)) {
            Assertions.assertEquals(0, files.count());
        }
    }

    private static byte[] gzip(String content) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (GZIPOutputStream gzipOut = new GZIPOutputStream(out)) {
            gzipOut.write(content.getBytes(StandardCharsets.UTF_8));
        }
        return out.toByteArray();
    }

    private static String key(String objectName) {
        return "in-app-analytics/2026/09/30/" + objectName;
    }
}
