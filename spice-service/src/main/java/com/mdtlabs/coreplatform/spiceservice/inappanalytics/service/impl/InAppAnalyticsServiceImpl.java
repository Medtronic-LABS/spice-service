package com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.impl;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Objects;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.model.PutObjectRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.mdtlabs.coreplatform.commonservice.common.exception.SpiceValidation;
import com.mdtlabs.coreplatform.commonservice.common.logger.Logger;
import com.mdtlabs.coreplatform.spiceservice.inappanalytics.service.InAppAnalyticsService;

/**
 * <p>
 * Class provides the implementation for the EnapAnalyticsService.
 * It contains methods to upload a file to Amazon S3 and convert a MultipartFile into a File object.
 * It uses the AmazonS3 client to interact with the S3 service.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since May 14, 2024
 */
@Service
public class InAppAnalyticsServiceImpl implements InAppAnalyticsService {

    @Value("${application.bucket.name}")
    private String bucketName;

    @Value("${application.bucket.in-app-analytics-folder}")
    private String inAppAnalyticsBucket;

    private final AmazonS3 s3Client;

    public InAppAnalyticsServiceImpl(AmazonS3 s3Client) {
        this.s3Client = s3Client;
    }

    /**
     * {@inheritDoc}
     */
    public String uploadFileInS3(MultipartFile file) {
        File fileObj = convertMultipartFileToFile(file);
        s3Client.putObject(new PutObjectRequest(bucketName, inAppAnalyticsBucket.concat(fileObj.getName()), fileObj));
        return s3Client.getUrl(bucketName, file.getName()).toString();
    }

    /**
     * Converts a MultipartFile into a File object.
     *
     * @param file The MultipartFile to be converted.
     * @return The converted File object.
     * @throws SpiceValidation If an IOException occurs during the conversion process.
     */
    private File convertMultipartFileToFile(MultipartFile file) {
        File convertedFile = new File(Objects.requireNonNull(file.getOriginalFilename()));
        try (FileOutputStream fos = new FileOutputStream(convertedFile)) {
            fos.write(file.getBytes());
        } catch (IOException e) {
            Logger.logError(e);
            throw new SpiceValidation(1514, e.getMessage());
        }
        return convertedFile;
    }
}
