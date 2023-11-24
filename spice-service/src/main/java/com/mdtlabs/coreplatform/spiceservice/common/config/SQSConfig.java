package com.mdtlabs.coreplatform.spiceservice.common.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.AmazonSQSClientBuilder;

/**
 * <p>
 *   Configuration class for setting up Amazon Simple Queue Service (SQS) client.
 * </p>
 *
 * @author Yogeshwaran M created on Nov 17, 2023
 */
@Configuration
public class SQSConfig {

    @Value("${aws.accessKeyId}")
    private String awsAccessKey;

    @Value("${aws.secretAccessKey}")
    private String awsSecretKey;

    @Value("${aws.region}")
    private String awsRegion;

    /**
     * Creates and configures an AmazonSQS client bean.
     *
     * @return An AmazonSQS client configured with the provided AWS credentials and region.
     * @author Yogeshwaran M created on Nov 17, 2023
     */
    @Bean
    public AmazonSQS amazonSQSClient() {
        BasicAWSCredentials credentials = new BasicAWSCredentials(awsAccessKey, awsSecretKey);

        return AmazonSQSClientBuilder.standard()
                .withCredentials(new AWSStaticCredentialsProvider(credentials))
                .withRegion(awsRegion)
                .build();
    }
}
