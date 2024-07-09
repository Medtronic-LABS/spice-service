package com.mdtlabs.coreplatform.spiceservice.inappanalytics.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.InAppAnalyticsService;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessCode;
import com.mdtlabs.coreplatform.spiceservice.message.SuccessResponse;

/**
 * <p>
 * Provides an endpoint to upload a file to Amazon S3.
 * The file to be uploaded is received as a MultipartFile in the request body.
 * The URL of the uploaded file in the S3 bucket is returned as a string.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since May 14, 2024
 */
@RestController
@RequestMapping("in-app-analytics")
public class InAppAnalyticsController {

    @Autowired
    private InAppAnalyticsService inAppAnalyticsService;

    /**
     * Provides an endpoint to upload a file to Amazon S3.
     * It receives a MultipartFile in the request body and uses the EnapAnalyticsService to upload the file to S3.
     * The URL of the uploaded file in the S3 bucket is returned as a string.
     *
     * @param multipartFile The MultipartFile to be uploaded to Amazon S3.
     * @return The URL of the uploaded file in the S3 bucket.
     */
    @PostMapping("/upload-file")
    public SuccessResponse uploadFileInS3(@RequestParam("file") MultipartFile multipartFile) {
        inAppAnalyticsService.uploadFileInS3(multipartFile);
        return new SuccessResponse(SuccessCode.UPLOAD_FILE, HttpStatus.CREATED);
    }

}
