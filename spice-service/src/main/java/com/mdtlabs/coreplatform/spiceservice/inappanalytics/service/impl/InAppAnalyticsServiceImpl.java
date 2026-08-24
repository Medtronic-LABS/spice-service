package com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.impl;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.common.Constants;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.InAppAnalyticsService;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage.AnalyticsFileNames;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.storage.AnalyticsStorageService;

/**
 * <p>
 * Implementation of in-app analytics file upload. Converts the incoming
 * multipart file to a sanitized temp file and delegates storage to the
 * environment-selected {@link AnalyticsStorageService} (S3 or GCS).
 * </p>
 *
 * @author Ragul Venkatesan
 * @since May 14, 2024
 */
@Service
public class InAppAnalyticsServiceImpl implements InAppAnalyticsService {

    private final AnalyticsStorageService analyticsStorageService;

    @Value("${application.storage.in-app-analytics.temp-dir}")
    private String tempDirPath;

    private Path privateTempDirectory;

    public InAppAnalyticsServiceImpl(AnalyticsStorageService analyticsStorageService) {
        this.analyticsStorageService = analyticsStorageService;
    }

    /**
     * Resolves the private, owner-only temp directory once at startup and
     * caches it, rather than re-creating and re-locking it on every upload.
     */
    @PostConstruct
    void init() {
        try {
            privateTempDirectory = resolvePrivateTempDirectory();
        } catch (IOException exception) {
            throw new UncheckedIOException(
                    "Failed to initialize in-app analytics temp directory: " + tempDirPath, exception);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String uploadFileInS3(MultipartFile file) {
        File fileObj = null;
        try {
            fileObj = convertMultipartFileToFile(file);
            String objectName = AnalyticsFileNames.sanitize(file.getOriginalFilename());
            return analyticsStorageService.upload(fileObj, objectName);
        } finally {
            deleteTempFile(fileObj);
        }
    }

    /**
     * Writes the multipart payload to a generated file under a private,
     * owner-only directory (not the publicly writable system temp dir).
     * The client-supplied original filename is never used as a local path.
     *
     * @param file The MultipartFile to be converted.
     * @return The converted File object in the private temp directory.
     * @throws SpiceValidation If an IOException occurs during the conversion process.
     */
    private File convertMultipartFileToFile(MultipartFile file) {
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile(privateTempDirectory, Constants.IN_APP_ANALYTICS_TEMP_PREFIX,
                    Constants.JSON_EXTENSION);
            restrictToOwner(tempFile, false);
            Files.write(tempFile, file.getBytes());
            return tempFile.toFile();
        } catch (IOException exception) {
            if (tempFile != null) {
                deleteTempFile(tempFile.toFile());
            }
            Logger.logError("Failed to write in-app analytics upload to temp file", exception);
            throw new SpiceValidation(1513, exception.getMessage());
        }
    }

    private Path resolvePrivateTempDirectory() throws IOException {
        Path tempDir = Path.of(tempDirPath);
        Files.createDirectories(tempDir);
        restrictToOwner(tempDir, true);
        return tempDir;
    }

    private void restrictToOwner(Path path, boolean directory) throws IOException {
        if (path.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            Files.setPosixFilePermissions(path, PosixFilePermissions.fromString(
                    directory ? Constants.POSIX_OWNER_RWX : Constants.POSIX_OWNER_RW));
            return;
        }
        File file = path.toFile();
        if (!file.setReadable(true, true) || !file.setWritable(true, true)
                || !file.setExecutable(directory, true)) {
            throw new IOException("Unable to restrict temp path permissions: " + path);
        }
    }

    private void deleteTempFile(File file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file.toPath());
        } catch (IOException exception) {
            Logger.logError("Failed to delete in-app analytics temp file: " + file.getAbsolutePath(), exception);
        }
    }
}
