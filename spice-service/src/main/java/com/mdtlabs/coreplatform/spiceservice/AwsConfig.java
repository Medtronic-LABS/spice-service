package com.mdtlabs.coreplatform.spiceservice;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p>
 * A configuration class that provides a bean for the Amazon S3 client.
 * The region for the Amazon S3 client is set using the value from the application.properties file.
 * </p>
 *
 * @author Ragul Venkatesan
 * @since May 14, 2024
 */
@Configuration
public class AwsConfig {

    @Value("${cloud.aws.region.static}")
    private String region;

    /**
     * Generates an Amazon S3 client using the region specified in the application.properties file.
     *
     * @return The Amazon S3 client.
     */
    @Bean
    public AmazonS3 generateS3client() {
        return AmazonS3ClientBuilder.standard().withRegion(region).build();
    }

}