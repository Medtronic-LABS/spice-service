package com.mdtlabs.coreplatform.spiceservice.inappanalytics.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.InAppAnalyticsService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * Controller for in-app analytics related operations.
 * <p>
 * This controller provides functionality for uploading analytics files to the
 * configured object storage (Amazon S3 or Google Cloud Storage).
 * It leverages the {@link InAppAnalyticsService} for the actual upload process.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since May 14, 2024
 */
@RestController
@RequestMapping("in-app-analytics")
public class InAppAnalyticsController {

    private final InAppAnalyticsService inAppAnalyticsService;

    public InAppAnalyticsController(InAppAnalyticsService inAppAnalyticsService) {
        this.inAppAnalyticsService = inAppAnalyticsService;
    }

    /**
     * Endpoint for uploading an in-app analytics file.
     * <p>
     * This method accepts a file as a {@link MultipartFile} via a POST request and
     * uploads it to the configured storage provider. It delegates the upload
     * process to {@link InAppAnalyticsService}. Upon successful upload, it returns
     * a {@link SuccessResponse}.
     * </p>
     * <p>
     * The file part may be gzip-compressed (e.g. {@code events.json.gz}, part type
     * {@code application/gzip}). Gzip content is detected by its magic bytes, inflated,
     * and stored uncompressed under the name without the {@code .gz} suffix.
     * Uncompressed uploads are stored as-is.
     * </p>
     *
     * @param multipartFile The file to be uploaded, plain or gzip-compressed.
     * @return A {@link SuccessResponse} indicating the file was uploaded.
     */
    @PostMapping("/upload-file")
    public SuccessResponse uploadFileInS3(@RequestParam("file") MultipartFile multipartFile) {
        inAppAnalyticsService.uploadFileInS3(multipartFile);
        return new SuccessResponse(SuccessCode.UPLOAD_FILE, HttpStatus.CREATED);
    }

}
