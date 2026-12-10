package com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.impl;

import java.io.BufferedInputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipException;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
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
 * <p>
 * The uploaded file may be gzip-compressed. Gzip content is detected by its
 * magic bytes (not by filename or content type), inflated, and stored as the
 * plain file, so the bucket contents are the same whether or not the client
 * compressed the upload.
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

    @Value("${application.storage.in-app-analytics.max-decompressed-size:200MB}")
    private DataSize maxDecompressedSize;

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
            TempUpload tempUpload = convertMultipartFileToFile(file);
            fileObj = tempUpload.file();
            String objectName = AnalyticsFileNames.sanitize(file.getOriginalFilename());
            if (tempUpload.gzipped()) {
                objectName = AnalyticsFileNames.stripGzipSuffix(objectName);
            }
            return analyticsStorageService.upload(fileObj, objectName);
        } finally {
            deleteTempFile(fileObj);
        }
    }

    /**
     * Streams the multipart payload to a generated file under a private,
     * owner-only directory (not the publicly writable system temp dir),
     * inflating it first if it is gzip-compressed.
     * The client-supplied original filename is never used as a local path.
     *
     * @param file The MultipartFile to be converted.
     * @return The temp file and whether the upload was gzip-compressed.
     * @throws SpiceValidation If the payload cannot be written, is invalid gzip,
     *                         or inflates beyond the configured limit.
     */
    private TempUpload convertMultipartFileToFile(MultipartFile file) {
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile(privateTempDirectory, Constants.IN_APP_ANALYTICS_TEMP_PREFIX,
                    Constants.JSON_EXTENSION);
            restrictToOwner(tempFile, false);
            boolean gzipped;
            try (BufferedInputStream source = new BufferedInputStream(new SourceStream(file.getInputStream()))) {
                gzipped = isGzip(source);
                if (gzipped) {
                    writeDecompressed(source, tempFile);
                } else {
                    Files.copy(source, tempFile, StandardCopyOption.REPLACE_EXISTING);
                }
            }
            return new TempUpload(tempFile.toFile(), gzipped);
        } catch (SpiceValidation exception) {
            deleteTempFile(tempFile);
            throw exception;
        } catch (SourceReadException exception) {
            // The upload itself could not be read (e.g. client disconnected mid-stream with lazy
            // multipart parsing). Not a gzip format problem, so report it as a read/convert failure.
            deleteTempFile(tempFile);
            Logger.logError("Failed to read in-app analytics upload stream", exception);
            throw new SpiceValidation(Constants.IN_APP_ANALYTICS_ERROR_CONVERT, exception.getMessage());
        } catch (ZipException | EOFException exception) {
            deleteTempFile(tempFile);
            Logger.logError("Invalid gzip content in in-app analytics upload", exception);
            throw new SpiceValidation(Constants.IN_APP_ANALYTICS_ERROR_INVALID_GZIP, exception.getMessage());
        } catch (IOException exception) {
            deleteTempFile(tempFile);
            Logger.logError("Failed to write in-app analytics upload to temp file", exception);
            throw new SpiceValidation(Constants.IN_APP_ANALYTICS_ERROR_CONVERT, exception.getMessage());
        }
    }

    /**
     * Peeks at the first two bytes without consuming them.
     */
    private boolean isGzip(BufferedInputStream source) throws IOException {
        source.mark(2);
        int first = source.read();
        int second = source.read();
        source.reset();
        return first == Constants.GZIP_MAGIC_FIRST_BYTE && second == Constants.GZIP_MAGIC_SECOND_BYTE;
    }

    /**
     * Inflates the gzip stream into the target file, failing once the inflated
     * size exceeds {@code maxDecompressedSize}.
     */
    private void writeDecompressed(InputStream source, Path target) throws IOException {
        long limit = maxDecompressedSize.toBytes();
        long written = 0;
        byte[] buffer = new byte[Constants.IN_APP_ANALYTICS_BUFFER_SIZE];
        try (GZIPInputStream gzip = new GZIPInputStream(source, Constants.IN_APP_ANALYTICS_BUFFER_SIZE);
             OutputStream out = Files.newOutputStream(target)) {
            int read;
            while ((read = gzip.read(buffer)) != -1) {
                written += read;
                if (written > limit) {
                    throw new SpiceValidation(Constants.IN_APP_ANALYTICS_ERROR_TOO_LARGE,
                            "Decompressed analytics file exceeds " + maxDecompressedSize);
                }
                out.write(buffer, 0, read);
            }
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

    private void deleteTempFile(Path path) {
        if (path != null) {
            deleteTempFile(path.toFile());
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

    private record TempUpload(File file, boolean gzipped) {
    }

    /**
     * Marks an {@link IOException} thrown by the uploaded stream itself, so it is not mistaken
     * for a gzip format error raised by {@link GZIPInputStream} (both can surface as
     * {@link EOFException}).
     */
    private static final class SourceReadException extends IOException {
        private static final long serialVersionUID = 1L;

        SourceReadException(IOException cause) {
            super(cause.getMessage(), cause);
        }
    }

    /**
     * Wraps the multipart input stream and tags every read failure as {@link SourceReadException}.
     */
    private static final class SourceStream extends FilterInputStream {

        SourceStream(InputStream in) {
            super(in);
        }

        @Override
        public int read() throws IOException {
            try {
                return super.read();
            } catch (IOException exception) {
                throw new SourceReadException(exception);
            }
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            try {
                return super.read(buffer, offset, length);
            } catch (IOException exception) {
                throw new SourceReadException(exception);
            }
        }

        @Override
        public long skip(long count) throws IOException {
            try {
                return super.skip(count);
            } catch (IOException exception) {
                throw new SourceReadException(exception);
            }
        }

        @Override
        public int available() throws IOException {
            try {
                return super.available();
            } catch (IOException exception) {
                throw new SourceReadException(exception);
            }
        }
    }
}
