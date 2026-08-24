package com.mdtlabs.coreplatform.spiceservice.inappanalytics.service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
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
import org.springframework.web.multipart.MultipartFile;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.impl.InAppAnalyticsServiceImpl;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage.AnalyticsStorageService;

/**
 * <p>
 * InAppAnalyticsServiceTest class used to test all possible positive
 * and negative cases for all methods and conditions used in InAppAnalyticsService class.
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
    private AnalyticsStorageService analyticsStorageService;

    @Mock
    private MultipartFile multipartFile;

    private Path tempDir;

    @BeforeEach
    void setUp() throws IOException {
        tempDir = Files.createTempDirectory("in-app-analytics-test-");
        ReflectionTestUtils.setField(inAppAnalyticsService, "tempDirPath", tempDir.toString());
        ReflectionTestUtils.invokeMethod(inAppAnalyticsService, "init");
    }

    @AfterEach
    void tearDown() throws IOException {
        Files.deleteIfExists(tempDir);
    }

    @Test
    void uploadFileInS3() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("test.txt");
        when(multipartFile.getBytes()).thenReturn("Test Content".getBytes());
        AtomicReference<String> tempPath = new AtomicReference<>();
        when(analyticsStorageService.upload(any(File.class), eq("test.txt"))).thenAnswer(invocation -> {
            File localFile = invocation.getArgument(0);
            tempPath.set(localFile.getAbsolutePath());
            Assertions.assertTrue(localFile.exists());
            Assertions.assertTrue(localFile.getAbsolutePath().startsWith(privateTempDir()));
            Assertions.assertTrue(localFile.getName().startsWith("in-app-analytics-"));
            return "https://example-bucket.s3.amazonaws.com/test.txt";
        });

        String response = inAppAnalyticsService.uploadFileInS3(multipartFile);

        Assertions.assertNotNull(response);
        verify(analyticsStorageService).upload(any(File.class), eq("test.txt"));
        Assertions.assertFalse(new File(tempPath.get()).exists());
    }

    @Test
    void uploadFileInS3SanitizesPathTraversalFilename() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("../evil.txt");
        when(multipartFile.getBytes()).thenReturn("payload".getBytes());
        AtomicReference<String> tempPath = new AtomicReference<>();
        when(analyticsStorageService.upload(any(File.class), eq("evil.txt"))).thenAnswer(invocation -> {
            File localFile = invocation.getArgument(0);
            tempPath.set(localFile.getAbsolutePath());
            Assertions.assertTrue(localFile.getAbsolutePath().startsWith(privateTempDir()));
            return "https://example.com/evil.txt";
        });

        String response = inAppAnalyticsService.uploadFileInS3(multipartFile);

        Assertions.assertNotNull(response);
        verify(analyticsStorageService).upload(any(File.class), eq("evil.txt"));
        Assertions.assertFalse(new File(tempPath.get()).exists());
    }

    @Test
    void uploadFileInS3DeletesTempFileWhenUploadFails() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("test.txt");
        when(multipartFile.getBytes()).thenReturn("Test Content".getBytes());
        AtomicReference<String> tempPath = new AtomicReference<>();
        when(analyticsStorageService.upload(any(File.class), anyString())).thenAnswer(invocation -> {
            tempPath.set(invocation.<File>getArgument(0).getAbsolutePath());
            throw new SpiceValidation(1514, "upload failed");
        });

        Assertions.assertThrows(SpiceValidation.class, () -> inAppAnalyticsService.uploadFileInS3(multipartFile));
        Assertions.assertFalse(new File(tempPath.get()).exists());
    }

    @Test
    void uploadFileInS3ThrowsWhenTempWriteFails() throws IOException {
        when(multipartFile.getOriginalFilename()).thenReturn("test.txt");
        when(multipartFile.getBytes()).thenThrow(new IOException("disk full"));

        Assertions.assertThrows(SpiceValidation.class, () -> inAppAnalyticsService.uploadFileInS3(multipartFile));
        verify(analyticsStorageService, never()).upload(any(), anyString());
    }

    private String privateTempDir() {
        return tempDir.toString();
    }
}
