package com.mdtlabs.coreplatform.spiceservice.common.config;

import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.AmazonSQSClientBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * <p>
 * Configuration class for setting up Amazon Simple Queue Service (SQS) client.
 * </p>
 *
 * @author Yogeshwaran M created on Nov 17, 2023
 */
@Configuration
public class SQSConfig {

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
        return AmazonSQSClientBuilder.standard()
                .withRegion(awsRegion)
                .build();
    }
}
